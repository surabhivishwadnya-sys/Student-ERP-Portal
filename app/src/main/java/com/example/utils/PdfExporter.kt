package com.example.utils

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.util.Log
import com.example.R
import com.example.data.Student
import com.example.data.TimetableEntry
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import android.content.Intent
import androidx.core.content.FileProvider

object PdfExporter {

    private fun drawTable(
        canvas: Canvas,
        paint: Paint,
        startX: Float,
        startY: Float,
        headers: List<String>,
        columnWidths: List<Float>,
        rows: List<List<String>>,
        rowHeight: Float = 24f
    ): Float {
        var currentY = startY

        // Draw header background
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#8B1E2D") // SdmPrimary
        canvas.drawRect(startX, currentY, startX + columnWidths.sum(), currentY + rowHeight, paint)

        // Draw header text with auto-scaling to prevent overlap
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        var currentX = startX
        for (i in headers.indices) {
            val header = headers[i]
            val cellWidth = columnWidths[i]
            
            var textSize = 8.5f
            paint.textSize = textSize
            var textWidth = paint.measureText(header)
            while (textWidth > cellWidth - 6f && textSize > 5.5f) {
                textSize -= 0.5f
                paint.textSize = textSize
                textWidth = paint.measureText(header)
            }
            
            val xOffset = (cellWidth - textWidth) / 2
            canvas.drawText(header, currentX + xOffset, currentY + rowHeight - 8f, paint)
            currentX += cellWidth
        }

        currentY += rowHeight

        // Draw rows
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        for (rowIndex in rows.indices) {
            val row = rows[rowIndex]
            paint.style = Paint.Style.FILL
            paint.color = if (rowIndex % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            canvas.drawRect(startX, currentY, startX + columnWidths.sum(), currentY + rowHeight, paint)

            currentX = startX
            for (colIndex in row.indices) {
                val cellText = row[colIndex]
                val cellWidth = columnWidths[colIndex]
                
                var textSize = 8f
                paint.textSize = textSize
                var textWidth = paint.measureText(cellText)
                while (textWidth > cellWidth - 6f && textSize > 5.5f) {
                    textSize -= 0.5f
                    paint.textSize = textSize
                    textWidth = paint.measureText(cellText)
                }
                
                var finalCellText = cellText
                if (textWidth > cellWidth - 4f) {
                    var tempText = cellText
                    while (tempText.isNotEmpty() && paint.measureText("$tempText...") > cellWidth - 4f) {
                        tempText = tempText.dropLast(1)
                    }
                    finalCellText = if (tempText.isNotEmpty()) "$tempText..." else ""
                    textWidth = paint.measureText(finalCellText)
                }

                paint.color = Color.parseColor("#0F172A")
                val xOffset = (cellWidth - textWidth) / 2
                canvas.drawText(finalCellText, currentX + xOffset, currentY + rowHeight - 8f, paint)
                currentX += cellWidth
            }

            // Horizontal lines
            paint.color = Color.parseColor("#E2E8F0")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.5f
            canvas.drawLine(startX, currentY, startX + columnWidths.sum(), currentY, paint)

            currentY += rowHeight
        }

        // Draw outer borders
        paint.color = Color.parseColor("#94A3B8")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRect(startX, startY, startX + columnWidths.sum(), currentY, paint)

        // Vertical lines
        var vX = startX
        for (i in 0 until columnWidths.size - 1) {
            vX += columnWidths[i]
            canvas.drawLine(vX, startY, vX, currentY, paint)
        }

        return currentY
    }

    private fun drawPageHeaderAndFooter(
        context: Context,
        canvas: Canvas,
        paint: Paint,
        pageWidth: Int,
        pageHeight: Int,
        pageNumber: Int,
        totalPages: Int,
        title: String
    ) {
        val margin = 40f
        
        // Top line decoration
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#8B1E2D")
        canvas.drawRect(margin, margin, pageWidth - margin, margin + 4f, paint)

        // Load SDMCET logo
        try {
            val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_sdmcet_logo)
            val scaled = Bitmap.createScaledBitmap(bitmap, 45, 45, true)
            canvas.drawBitmap(scaled, margin, margin + 12f, paint)
        } catch (e: Exception) {
            Log.e("PdfExporter", "Error loading logo", e)
        }

        // College Name & Details - Display only college name beside the logo, vertically centered
        paint.color = Color.parseColor("#8B1E2D")
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("SDM College of Engineering & Technology, Dharwad", margin + 55f, margin + 38f, paint)

        // Header Divider
        paint.color = Color.parseColor("#CBD5E1")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawLine(margin, margin + 58f, pageWidth - margin, margin + 58f, paint)

        // Report Title - Drawn once, centered, below/after the divider line
        paint.color = Color.parseColor("#0F172A")
        paint.style = Paint.Style.FILL
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val titleWidth = paint.measureText(title)
        canvas.drawText(title, (pageWidth - titleWidth) / 2, margin + 74f, paint)

        // Footer Divider
        canvas.drawLine(margin, pageHeight - margin - 15f, pageWidth - margin, pageHeight - margin - 15f, paint)

        // Footer Info
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#64748B")
        paint.textSize = 7.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val dateStr = SimpleDateFormat("dd-MMM-yyyy hh:mm a", Locale.getDefault()).format(Date())
        canvas.drawText("Generated on: $dateStr", margin, pageHeight - margin - 4f, paint)

        val pageStr = "Page $pageNumber of $totalPages"
        val pageStrWidth = paint.measureText(pageStr)
        canvas.drawText(pageStr, pageWidth - margin - pageStrWidth, pageHeight - margin - 4f, paint)
    }

    private fun drawStudentProfile(
        canvas: Canvas,
        paint: Paint,
        startX: Float,
        startY: Float,
        student: Student
    ): Float {
        var currentY = startY

        // Section Title
        paint.color = Color.parseColor("#1E293B")
        paint.style = Paint.Style.FILL
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("STUDENT PERSONAL PROFILE", startX, currentY, paint)
        currentY += 6f

        paint.color = Color.parseColor("#8B1E2D")
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, currentY, startX + 150f, currentY + 2f, paint)
        currentY += 16f

        // Single-column contents
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 8.5f

        val fields = listOf(
            Pair("Full Name:", student.name),
            Pair("Branch / Dept:", student.branch),
            Pair("Date of Birth:", student.dob),
            Pair("Phone Number:", student.phone),
            Pair("USN:", student.usn),
            Pair("Roll No:", student.rollNo),
            Pair("Semester:", "Semester ${student.semester}"),
            Pair("Email Address:", student.email)
        )

        paint.style = Paint.Style.FILL
        for (i in fields.indices) {
            val field = fields[i]
            val textY = currentY + i * 16f

            paint.color = Color.parseColor("#64748B")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(field.first, startX, textY, paint)

            paint.color = Color.parseColor("#0F172A")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(field.second, startX + 90f, textY, paint)
        }

        currentY += fields.size * 16f + 12f
        return currentY
    }

    private fun drawTimetable(
        canvas: Canvas,
        paint: Paint,
        startX: Float,
        startY: Float,
        timetableList: List<TimetableEntry>
    ): Float {
        var currentY = startY

        paint.color = Color.parseColor("#1E293B")
        paint.style = Paint.Style.FILL
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("WEEKLY CLASS TIMETABLE", startX, currentY, paint)
        currentY += 6f

        paint.color = Color.parseColor("#8B1E2D")
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, currentY, startX + 150f, currentY + 2f, paint)
        currentY += 16f

        // Sort time slots chronologically if possible
        val timeSlots = timetableList.map { it.time }.distinct().filter { it.isNotBlank() }.sortedWith(Comparator { t1, t2 ->
            try {
                val start1 = t1.split("-").first().trim().uppercase()
                val start2 = t2.split("-").first().trim().uppercase()
                
                val formatPattern = "hh:mm a"
                val sdf = java.text.SimpleDateFormat(formatPattern, java.util.Locale.US)
                val d1 = sdf.parse(start1)
                val d2 = sdf.parse(start2)
                d1.compareTo(d2)
            } catch (e: Exception) {
                t1.compareTo(t2)
            }
        })

        if (timetableList.isEmpty() || timeSlots.isEmpty()) {
            paint.color = Color.GRAY
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            canvas.drawText("No timetable entries available.", startX, currentY, paint)
            currentY += 15f
        } else {
            val tableStartY = currentY
            val dayColWidth = 65f
            val remainingWidth = 515f - dayColWidth
            val slotColWidth = remainingWidth / timeSlots.size

            // Draw header row background
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#8B1E2D") // SdmPrimary
            canvas.drawRect(startX, currentY, startX + 515f, currentY + 28f, paint)

            // Header text
            paint.color = Color.WHITE
            paint.textSize = 7.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

            // Draw "Day"
            canvas.drawText("Day", startX + 12f, currentY + 17f, paint)

            // Draw times on two lines to prevent overlap with dynamic auto-scaling
            var curX = startX + dayColWidth
            for (slot in timeSlots) {
                val parts = slot.split("-").map { it.trim() }
                if (parts.size >= 2) {
                    val p1 = parts[0]
                    val p2 = parts[1]
                    
                    var tSize = 7.5f
                    paint.textSize = tSize
                    var w1 = paint.measureText(p1)
                    var w2 = paint.measureText(p2)
                    
                    while ((w1 > slotColWidth - 4f || w2 > slotColWidth - 4f) && tSize > 5f) {
                        tSize -= 0.5f
                        paint.textSize = tSize
                        w1 = paint.measureText(p1)
                        w2 = paint.measureText(p2)
                    }
                    
                    canvas.drawText(p1, curX + (slotColWidth - w1) / 2, currentY + 11f, paint)
                    canvas.drawText(p2, curX + (slotColWidth - w2) / 2, currentY + 22f, paint)
                } else {
                    var tSize = 7.5f
                    paint.textSize = tSize
                    var w = paint.measureText(slot)
                    
                    while (w > slotColWidth - 4f && tSize > 5f) {
                        tSize -= 0.5f
                        paint.textSize = tSize
                        w = paint.measureText(slot)
                    }
                    canvas.drawText(slot, curX + (slotColWidth - w) / 2, currentY + 17f, paint)
                }
                curX += slotColWidth
            }

            // Draw rows
            val rowHeight = 24f
            currentY += 28f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            val daysOrder = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
            for (rowIndex in daysOrder.indices) {
                val day = daysOrder[rowIndex]
                
                // Alternate row background colors
                paint.style = Paint.Style.FILL
                paint.color = if (rowIndex % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
                canvas.drawRect(startX, currentY, startX + 515f, currentY + rowHeight, paint)

                // Draw day label
                paint.color = Color.parseColor("#0F172A")
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 7.5f
                canvas.drawText(day, startX + 8f, currentY + 15f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.textSize = 7.5f
                curX = startX + dayColWidth
                for (slot in timeSlots) {
                    val entry = timetableList.find { it.day.equals(day, ignoreCase = true) && it.time.equals(slot, ignoreCase = true) }
                    val cellText = if (entry != null) {
                        val subject = entry.subject
                        val shortName = when {
                            subject.contains("Digital Signal", ignoreCase = true) || subject.contains("DSP", ignoreCase = true) -> "DSP"
                            subject.contains("VLSI", ignoreCase = true) -> "VLSI"
                            subject.contains("Computer Network", ignoreCase = true) || subject.contains("CN", ignoreCase = true) -> "CN"
                            subject.contains("Embedded", ignoreCase = true) || subject.contains("ES", ignoreCase = true) -> "ES"
                            subject.contains("Wireless", ignoreCase = true) || subject.contains("WC", ignoreCase = true) -> "WC"
                            subject.contains("Microcontroller", ignoreCase = true) || subject.contains("MC", ignoreCase = true) -> "MC"
                            else -> {
                                val words = subject.split(" ").filter { it.isNotBlank() }
                                if (words.size > 1) {
                                    words.map { it.first().uppercase() }.joinToString("")
                                } else {
                                    subject.take(5).uppercase()
                                }
                            }
                        }
                        "$shortName (${entry.room})"
                    } else {
                        "-"
                    }

                    val textWidth = paint.measureText(cellText)
                    canvas.drawText(cellText, curX + (slotColWidth - textWidth) / 2, currentY + 15f, paint)
                    curX += slotColWidth
                }

                currentY += rowHeight
            }

            // Draw Outer Table Border & Grid Lines
            paint.color = Color.parseColor("#94A3B8")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            canvas.drawRect(startX, tableStartY, startX + 515f, currentY, paint)

            // Horizontal row lines
            var tempY = tableStartY + 28f
            for (i in 0 until daysOrder.size) {
                canvas.drawLine(startX, tempY, startX + 515f, tempY, paint)
                tempY += rowHeight
            }

            // Vertical column dividers
            var lineX = startX + dayColWidth
            canvas.drawLine(lineX, tableStartY, lineX, currentY, paint)
            for (i in 0 until timeSlots.size - 1) {
                lineX += slotColWidth
                canvas.drawLine(lineX, tableStartY, lineX, currentY, paint)
            }
        }

        return currentY + 15f
    }

    private fun drawCieReport(
        canvas: Canvas,
        paint: Paint,
        startX: Float,
        startY: Float,
        student: Student
    ): Float {
        var currentY = startY

        paint.color = Color.parseColor("#1E293B")
        paint.style = Paint.Style.FILL
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("SUBJECT-WISE CONTINUOUS INTERNAL EVALUATION (CIE) REPORT", startX, currentY, paint)
        currentY += 6f

        paint.color = Color.parseColor("#8B1E2D")
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, currentY, startX + 150f, currentY + 2f, paint)
        currentY += 16f

        val headers = listOf("Subject Name / Code", "IA-1 (20)", "IA-2 (20)", "IA-3 (20)", "CTA (10)", "CIE Total (50)")
        val columnWidths = listOf(215f, 60f, 60f, 60f, 60f, 60f)

        val rows = student.subjectMarks.map { sm ->
            listOf(
                "${sm.subjectName} (${sm.subjectCode})",
                if (sm.ia1 < 0) "AB" else sm.ia1.toString(),
                if (sm.ia2 < 0) "AB" else sm.ia2.toString(),
                if (sm.ia3 < 0) "AB" else sm.ia3.toString(),
                sm.cta.toString(),
                sm.cieTotal.toString()
            )
        }

        if (rows.isEmpty()) {
            paint.color = Color.GRAY
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            canvas.drawText("No CIE records available.", startX, currentY, paint)
            currentY += 15f
        } else {
            currentY = drawTable(canvas, paint, startX, currentY, headers, columnWidths, rows, rowHeight = 20f)
        }

        return currentY + 15f
    }

    private fun drawAttendanceReport(
        canvas: Canvas,
        paint: Paint,
        startX: Float,
        startY: Float,
        student: Student
    ): Float {
        var currentY = startY

        paint.color = Color.parseColor("#1E293B")
        paint.style = Paint.Style.FILL
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("SUBJECT-WISE ATTENDANCE PERFORMANCE", startX, currentY, paint)
        currentY += 6f

        paint.color = Color.parseColor("#8B1E2D")
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, currentY, startX + 150f, currentY + 2f, paint)
        currentY += 16f

        val headers = listOf("Subject Name / Code", "Attendance Percentage")
        val columnWidths = listOf(215f, 300f)

        val rows = student.subjectMarks.map { sm ->
            listOf(
                "${sm.subjectName} (${sm.subjectCode})",
                "${sm.attendance}%"
            )
        }

        if (rows.isEmpty()) {
            paint.color = Color.GRAY
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            canvas.drawText("No attendance records available.", startX, currentY, paint)
            currentY += 15f
        } else {
            currentY = drawTable(canvas, paint, startX, currentY, headers, columnWidths, rows, rowHeight = 20f)
            
            currentY += 8f
            paint.color = Color.parseColor("#F1F5F9")
            paint.style = Paint.Style.FILL
            canvas.drawRect(startX, currentY, startX + 515f, currentY + 24f, paint)

            paint.color = Color.parseColor("#8B1E2D")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 9f
            canvas.drawText("OVERALL ACADEMIC ATTENDANCE PERCENTAGE:", startX + 12f, currentY + 15f, paint)

            paint.color = Color.parseColor("#0F172A")
            canvas.drawText(student.attendance, startX + 215f + 130f, currentY + 15f, paint)

            currentY += 24f
        }

        return currentY + 15f
    }

    private fun drawSemesterResults(
        canvas: Canvas,
        paint: Paint,
        startX: Float,
        startY: Float,
        student: Student
    ): Float {
        var currentY = startY

        paint.color = Color.parseColor("#1E293B")
        paint.style = Paint.Style.FILL
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("SEMESTER ACADEMIC RESULTS SUMMARY", startX, currentY, paint)
        currentY += 6f

        paint.color = Color.parseColor("#8B1E2D")
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, currentY, startX + 150f, currentY + 2f, paint)
        currentY += 16f

        val headers = listOf("Subject Name / Code", "Credits", "CIE", "SEE", "Total", "Grade", "Grade Point")
        val columnWidths = listOf(185f, 50f, 50f, 50f, 55f, 55f, 70f)

        val rows = student.subjectMarks.map { sm ->
            listOf(
                "${sm.subjectName} (${sm.subjectCode})",
                sm.credits.toString(),
                sm.cieTotal.toString(),
                sm.see.toString(),
                sm.total.toString(),
                sm.grade,
                sm.gp.toString()
            )
        }

        if (rows.isEmpty()) {
            paint.color = Color.GRAY
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            canvas.drawText("No semester results available.", startX, currentY, paint)
            currentY += 15f
        } else {
            currentY = drawTable(canvas, paint, startX, currentY, headers, columnWidths, rows, rowHeight = 20f)
            
            currentY += 12f
            val cardWidth = 245f
            val cardHeight = 36f

            // SGPA Card
            paint.color = Color.parseColor("#EFF6FF")
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(startX, currentY, startX + cardWidth, currentY + cardHeight, 6f, 6f, paint)
            paint.color = Color.parseColor("#1D4ED8")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            canvas.drawRoundRect(startX, currentY, startX + cardWidth, currentY + cardHeight, 6f, 6f, paint)

            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#1E3A8A")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 8.5f
            canvas.drawText("SEMESTER GRADE POINT AVERAGE (SGPA)", startX + 10f, currentY + 14f, paint)
            
            val sgpaVal = student.sgpaList.lastOrNull() ?: 0.0
            paint.color = Color.parseColor("#1D4ED8")
            paint.textSize = 11f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(String.format(Locale.US, "%.2f", sgpaVal), startX + 10f, currentY + 28f, paint)

            // CGPA Card
            val secondCardX = startX + 270f
            paint.color = Color.parseColor("#F0FDF4")
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(secondCardX, currentY, secondCardX + cardWidth, currentY + cardHeight, 6f, 6f, paint)
            paint.color = Color.parseColor("#15803D")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            canvas.drawRoundRect(secondCardX, currentY, secondCardX + cardWidth, currentY + cardHeight, 6f, 6f, paint)

            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#064E3B")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 8.5f
            canvas.drawText("CUMULATIVE GRADE POINT AVERAGE (CGPA)", secondCardX + 10f, currentY + 14f, paint)

            paint.color = Color.parseColor("#15803D")
            paint.textSize = 11f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(String.format(Locale.US, "%.2f", student.cgpa), secondCardX + 10f, currentY + 28f, paint)

            currentY += cardHeight + 10f

            // Add Semester-wise SGPA progression
            if (student.sgpaList.isNotEmpty()) {
                currentY += 15f
                
                paint.color = Color.parseColor("#1E293B")
                paint.style = Paint.Style.FILL
                paint.textSize = 10f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("SEMESTER-WISE SGPA PROGRESSION", startX, currentY, paint)
                currentY += 6f

                paint.color = Color.parseColor("#8B1E2D")
                paint.style = Paint.Style.FILL
                canvas.drawRect(startX, currentY, startX + 150f, currentY + 2f, paint)
                currentY += 16f

                val sgpaCount = student.sgpaList.size
                val colWidth = 515f / sgpaCount.coerceAtLeast(1)
                
                // Header row for semesters
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#8B1E2D") // SdmPrimary
                canvas.drawRect(startX, currentY, startX + 515f, currentY + 20f, paint)

                paint.color = Color.WHITE
                paint.textSize = 8f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                for (i in 0 until sgpaCount) {
                    val semHeader = "Semester ${i + 1}"
                    val txtW = paint.measureText(semHeader)
                    val cellX = startX + i * colWidth
                    canvas.drawText(semHeader, cellX + (colWidth - txtW) / 2, currentY + 13f, paint)
                }
                currentY += 20f

                // Values row
                paint.color = Color.parseColor("#F8FAFC")
                paint.style = Paint.Style.FILL
                canvas.drawRect(startX, currentY, startX + 515f, currentY + 22f, paint)

                paint.color = Color.parseColor("#0F172A")
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.textSize = 8.5f
                for (i in 0 until sgpaCount) {
                    val valStr = String.format(Locale.US, "%.2f", student.sgpaList[i])
                    val txtW = paint.measureText(valStr)
                    val cellX = startX + i * colWidth
                    canvas.drawText(valStr, cellX + (colWidth - txtW) / 2, currentY + 14f, paint)
                }
                currentY += 22f

                // Outer border and grid lines
                paint.color = Color.parseColor("#CBD5E1")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1f
                canvas.drawRect(startX, currentY - 42f, startX + 515f, currentY, paint)

                // Vertical dividers
                for (i in 1 until sgpaCount) {
                    val lineX = startX + i * colWidth
                    canvas.drawLine(lineX, currentY - 42f, lineX, currentY, paint)
                }
                // Horizontal divider between header and data
                canvas.drawLine(startX, currentY - 22f, startX + 515f, currentY - 22f, paint)
            }
        }

        return currentY + 15f
    }

    fun generatePdf(
        context: Context,
        student: Student,
        timetableList: List<TimetableEntry>,
        reportType: String
    ): File? {
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f

        val totalPages = if (reportType == "complete") 3 else 1

        try {
            if (reportType == "complete") {
                // Page 1: Profile & Timetable
                var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                var page = pdfDocument.startPage(pageInfo)
                var canvas = page.canvas
                drawPageHeaderAndFooter(context, canvas, paint, pageWidth, pageHeight, 1, totalPages, "COMPLETE ACADEMIC REPORT")
                var currentY = margin + 92f
                currentY = drawStudentProfile(canvas, paint, margin, currentY, student)
                currentY += 25f // Added space between student profile and timetable
                drawTimetable(canvas, paint, margin, currentY, timetableList)
                pdfDocument.finishPage(page)

                // Page 2: CIE Marks Report & Attendance Report
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawPageHeaderAndFooter(context, canvas, paint, pageWidth, pageHeight, 2, totalPages, "CIE & ATTENDANCE PERFORMANCE")
                currentY = margin + 92f
                currentY = drawCieReport(canvas, paint, margin, currentY, student)
                currentY += 25f // Added space between CIE and attendance report
                drawAttendanceReport(canvas, paint, margin, currentY, student)
                pdfDocument.finishPage(page)

                // Page 3: Semester Results & SGPA/CGPA Summary
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 3).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                drawPageHeaderAndFooter(context, canvas, paint, pageWidth, pageHeight, 3, totalPages, "SEMESTER RESULTS SUMMARY")
                currentY = margin + 92f
                drawSemesterResults(canvas, paint, margin, currentY, student)
                pdfDocument.finishPage(page)
            } else {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                val title = when (reportType) {
                    "profile" -> "STUDENT PROFILE REPORT"
                    "timetable" -> "CLASS WEEKLY TIMETABLE"
                    "cie" -> "CONTINUOUS INTERNAL EVALUATION (CIE)"
                    "attendance" -> "STUDENT ATTENDANCE REPORT"
                    "results" -> "SEMESTER RESULTS REPORT"
                    else -> "ACADEMIC REPORT"
                }

                drawPageHeaderAndFooter(context, canvas, paint, pageWidth, pageHeight, 1, 1, title)

                var currentY = margin + 92f
                when (reportType) {
                    "profile" -> drawStudentProfile(canvas, paint, margin, currentY, student)
                    "timetable" -> drawTimetable(canvas, paint, margin, currentY, timetableList)
                    "cie" -> drawCieReport(canvas, paint, margin, currentY, student)
                    "attendance" -> drawAttendanceReport(canvas, paint, margin, currentY, student)
                    "results" -> drawSemesterResults(canvas, paint, margin, currentY, student)
                }
                pdfDocument.finishPage(page)
            }

            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }

            val sanitizedStudentName = student.name.replace("\\s+".toRegex(), "_")
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "SDMCET_${reportType.uppercase()}_${sanitizedStudentName}_${timestamp}.pdf"
            val file = File(downloadsDir, fileName)

            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            outputStream.close()
            pdfDocument.close()

            return file
        } catch (e: Exception) {
            Log.e("PdfExporter", "Error generating PDF", e)
            pdfDocument.close()
            return null
        }
    }

    fun openPdf(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open PDF"))
        } catch (e: Exception) {
            Log.e("PdfExporter", "Error opening PDF", e)
        }
    }

    fun sharePdf(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Academic Report"))
        } catch (e: Exception) {
            Log.e("PdfExporter", "Error sharing PDF", e)
        }
    }
}
