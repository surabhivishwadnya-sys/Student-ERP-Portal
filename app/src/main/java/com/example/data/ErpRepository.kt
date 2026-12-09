package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.math.absoluteValue

class ErpRepository {
    private val client = OkHttpClient()

    private suspend fun resolveGids(context: Context) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("sdm_erp_cache", Context.MODE_PRIVATE)
        val url = "https://docs.google.com/spreadsheets/d/e/2PACX-1vSsyue8jn5lgEW0XLyFZUTTleAeO7JwmKMcyZMu8j48QQjv3_aZdfT7LPqrY9-HhKkiMyVgcpjMUcNq/pubhtml"
        val request = Request.Builder().url(url).build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val html = response.body?.string() ?: ""
                    val regex = """name\s*:\s*["']([^"']+)["'][^}]+gid\s*:\s*["']([^"']+)["']""".toRegex()
                    val matches = regex.findAll(html)
                    val editor = prefs.edit()
                    var foundAny = false
                    for (match in matches) {
                        val name = match.groupValues[1]
                        val gid = match.groupValues[2]
                        editor.putString("gid_$name", gid)
                        foundAny = true
                    }
                    if (foundAny) {
                        editor.apply()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ErpRepository", "Error resolving GIDs from pubhtml: ${e.message}", e)
        }
    }

    private fun getGid(context: Context, sheetName: String, defaultGid: String): String {
        val prefs = context.getSharedPreferences("sdm_erp_cache", Context.MODE_PRIVATE)
        return prefs.getString("gid_$sheetName", defaultGid) ?: defaultGid
    }

    suspend fun loadSgpaSheet(context: Context): Map<String, Pair<List<Double>, Double>> = withContext(Dispatchers.IO) {
        resolveGids(context)
        val gid = getGid(context, "SGPA", "584868041")
        val url = "https://docs.google.com/spreadsheets/d/e/2PACX-1vSsyue8jn5lgEW0XLyFZUTTleAeO7JwmKMcyZMu8j48QQjv3_aZdfT7LPqrY9-HhKkiMyVgcpjMUcNq/pub?gid=$gid&single=true&output=csv"
        val request = Request.Builder().url(url).build()
        val prefs = context.getSharedPreferences("sdm_erp_cache", Context.MODE_PRIVATE)
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Unexpected HTTP response code $response")
                val csvData = response.body?.string() ?: ""
                if (csvData.isNotBlank() && csvData.contains("usn", ignoreCase = true)) {
                    prefs.edit().putString("cache_sgpa", csvData).apply()
                    return@withContext parseSgpaCsv(csvData)
                }
                throw IOException("Empty or invalid CSV")
            }
        } catch (e: Exception) {
            Log.e("ErpRepository", "Error loading SGPA", e)
            val cached = prefs.getString("cache_sgpa", null)
            if (cached != null) {
                parseSgpaCsv(cached)
            } else {
                emptyMap()
            }
        }
    }

    private fun parseSgpaCsv(csvData: String): Map<String, Pair<List<Double>, Double>> {
        val lines = csvData.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyMap()

        val headers = parseCsvLine(lines[0]).map { it.lowercase().trim() }
        val map = mutableMapOf<String, Pair<List<Double>, Double>>()

        for (i in 1 until lines.size) {
            val values = parseCsvLine(lines[i])
            if (values.isEmpty()) continue

            var usn = ""
            var cgpa = 0.0

            val semSgpaHeaders = listOf("sem 1 sgpa", "sem 2 sgpa", "sem 3 sgpa", "sem 4 sgpa", "sem 5 sgpa", "sem 6 sgpa")
            val sgpaVals = MutableList(6) { 0.0 }

            for (j in headers.indices) {
                if (j >= values.size) break
                val value = values[j].trim().removeSurrounding("\"")
                val header = headers[j].removeSurrounding("\"")
                when {
                    header.contains("usn") -> usn = value.uppercase()
                    header.contains("cgpa") -> {
                        cgpa = value.toDoubleOrNull() ?: 0.0
                    }
                    else -> {
                        val matchedIdx = semSgpaHeaders.indexOf(header)
                        if (matchedIdx != -1) {
                            sgpaVals[matchedIdx] = value.toDoubleOrNull() ?: 0.0
                        }
                    }
                }
            }

            if (usn.isNotBlank()) {
                val finalSgpaList = sgpaVals.filter { it > 0.0 }
                map[usn] = Pair(finalSgpaList, cgpa)
            }
        }
        return map
    }

    suspend fun loadStudents(context: Context): Pair<List<Student>, Boolean> = withContext(Dispatchers.IO) {
        resolveGids(context)
        val gid = getGid(context, "Students", "1581810603")
        val url = "https://docs.google.com/spreadsheets/d/e/2PACX-1vSsyue8jn5lgEW0XLyFZUTTleAeO7JwmKMcyZMu8j48QQjv3_aZdfT7LPqrY9-HhKkiMyVgcpjMUcNq/pub?gid=$gid&single=true&output=csv"
        val request = Request.Builder().url(url).build()
        val prefs = context.getSharedPreferences("sdm_erp_cache", Context.MODE_PRIVATE)
        try {
            val sgpaMap = loadSgpaSheet(context)
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Unexpected HTTP response code $response")
                val csvData = response.body?.string() ?: ""
                if (csvData.isNotBlank() && csvData.contains("usn", ignoreCase = true)) {
                    prefs.edit().putString("cache_students", csvData).apply()
                    return@withContext Pair(parseStudentsCsv(csvData, sgpaMap), true)
                }
                throw IOException("Empty or invalid CSV")
            }
        } catch (e: Exception) {
            Log.e("ErpRepository", "Error loading students", e)
            val cached = prefs.getString("cache_students", null)
            val sgpaMap = try {
                val cachedSgpa = prefs.getString("cache_sgpa", null)
                if (cachedSgpa != null) parseSgpaCsv(cachedSgpa) else emptyMap()
            } catch (ex: Exception) {
                emptyMap()
            }
            if (cached != null) {
                Pair(parseStudentsCsv(cached, sgpaMap), false)
            } else {
                Pair(emptyList(), false)
            }
        }
    }

    suspend fun loadTimetable(context: Context): Pair<List<TimetableEntry>, Boolean> = withContext(Dispatchers.IO) {
        resolveGids(context)
        val gid = getGid(context, "Timetable", "389574482")
        val url = "https://docs.google.com/spreadsheets/d/e/2PACX-1vSsyue8jn5lgEW0XLyFZUTTleAeO7JwmKMcyZMu8j48QQjv3_aZdfT7LPqrY9-HhKkiMyVgcpjMUcNq/pub?gid=$gid&single=true&output=csv"
        val request = Request.Builder().url(url).build()
        val prefs = context.getSharedPreferences("sdm_erp_cache", Context.MODE_PRIVATE)
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Unexpected HTTP response code $response")
                val csvData = response.body?.string() ?: ""
                if (csvData.isNotBlank() && (csvData.contains("subject", ignoreCase = true) || csvData.contains("days", ignoreCase = true))) {
                    prefs.edit().putString("cache_timetable", csvData).apply()
                    return@withContext Pair(parseTimetableCsv(context, csvData), true)
                }
                throw IOException("Empty or invalid CSV")
            }
        } catch (e: Exception) {
            Log.e("ErpRepository", "Error loading timetable", e)
            val cached = prefs.getString("cache_timetable", null)
            if (cached != null) {
                Pair(parseTimetableCsv(context, cached), false)
            } else {
                Pair(emptyList(), false)
            }
        }
    }

    suspend fun loadEventPosters(context: Context): Pair<List<EventPoster>, Boolean> = withContext(Dispatchers.IO) {
        resolveGids(context)
        val gid = getGid(context, "Events", "965144649")
        val url = "https://docs.google.com/spreadsheets/d/e/2PACX-1vSsyue8jn5lgEW0XLyFZUTTleAeO7JwmKMcyZMu8j48QQjv3_aZdfT7LPqrY9-HhKkiMyVgcpjMUcNq/pub?gid=$gid&single=true&output=csv"
        val request = Request.Builder().url(url).build()
        val prefs = context.getSharedPreferences("sdm_erp_cache", Context.MODE_PRIVATE)
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Unexpected HTTP response code $response")
                val csvData = response.body?.string() ?: ""
                if (csvData.isNotBlank() && (csvData.contains("ImageURL", ignoreCase = true) || csvData.contains("Event Name", ignoreCase = true))) {
                    prefs.edit().putString("cache_event_posters", csvData).apply()
                    return@withContext Pair(parseEventPostersCsv(csvData), true)
                }
                throw IOException("Empty or invalid CSV")
            }
        } catch (e: Exception) {
            Log.e("ErpRepository", "Error loading event posters", e)
            val cached = prefs.getString("cache_event_posters", null)
            if (cached != null) {
                Pair(parseEventPostersCsv(cached), false)
            } else {
                Pair(emptyList(), false)
            }
        }
    }

    private fun parseEventPostersCsv(csvData: String): List<EventPoster> {
        val lines = csvData.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val headers = parseCsvLine(lines[0]).map { it.lowercase().trim() }
        val posters = mutableListOf<EventPoster>()

        for (i in 1 until lines.size) {
            val values = parseCsvLine(lines[i])
            if (values.isEmpty()) continue

            var imageUrl = ""
            var eventName = ""
            var dateStr = ""

            for (j in headers.indices) {
                if (j >= values.size) break
                val value = values[j].trim()
                val header = headers[j]
                when {
                    header.contains("imageurl") || header.contains("image") -> imageUrl = value
                    header.contains("event name") || header.contains("name") -> eventName = value
                    header.contains("date") -> dateStr = value
                }
            }

            if (imageUrl.isNotBlank() && eventName.isNotBlank()) {
                posters.add(
                    EventPoster(
                        imageUrl = convertDriveUrl(imageUrl),
                        name = eventName,
                        date = dateStr
                    )
                )
            }
        }
        return posters
    }

    private fun convertDriveUrl(url: String): String {
        if (url.contains("drive.google.com/file/d/")) {
            val parts = url.split("drive.google.com/file/d/")
            if (parts.size > 1) {
                val id = parts[1].split("/").firstOrNull() ?: ""
                if (id.isNotEmpty()) {
                    return "https://lh3.googleusercontent.com/d/$id"
                }
            }
        }
        return url
    }

    private fun parseIntSafe(value: String?, default: Int = 0): Int {
        if (value == null || value.isBlank()) return default
        val cleaned = value.trim()
        if (cleaned.equals("A", ignoreCase = true) || cleaned.equals("AB", ignoreCase = true) || cleaned.equals("Absent", ignoreCase = true)) {
            return -1
        }
        return cleaned.toIntOrNull() ?: default
    }

    private fun parseAttendanceSafe(value: String?, default: Int = 85): Int {
        if (value == null || value.isBlank()) return default
        val cleaned = value.trim().replace("%", "")
        return cleaned.toIntOrNull() ?: default
    }

    private fun parseStudentsCsv(csvData: String, sgpaMap: Map<String, Pair<List<Double>, Double>> = emptyMap()): List<Student> {
        val lines = csvData.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val headers = parseCsvLine(lines[0]).map { it.lowercase().trim() }
        val students = mutableListOf<Student>()

        val subjectsList = listOf(
            Triple("dsp", "Digital Signal Processing (DSP)", "18EC61"),
            Triple("vlsi", "VLSI Design", "18EC62"),
            Triple("cn", "Computer Networks (CN)", "18EC63"),
            Triple("es", "Embedded Systems (ES)", "18EC64"),
            Triple("wc", "Wireless Communication (WC)", "18EC65"),
            Triple("mc", "Microcontrollers (MC)", "18EC66")
        )

        for (i in 1 until lines.size) {
            val values = parseCsvLine(lines[i])
            if (values.isEmpty()) continue

            val rowMap = mutableMapOf<String, String>()
            for (j in headers.indices) {
                if (j < values.size) {
                    rowMap[headers[j]] = values[j].trim()
                }
            }

            var usn = ""
            var name = ""
            var dob = ""
            var rollNo = ""
            var semester = ""
            var branch = ""
            var email = ""
            var phone = ""
            var attendanceColValue = ""
            var cieMarksColValue = ""

            for (j in headers.indices) {
                if (j >= values.size) break
                val value = values[j]
                val header = headers[j]
                when {
                    header.contains("usn") -> usn = value
                    header.contains("name") -> name = value
                    header.contains("dob") || header.contains("birth") || header.contains("date") || header.contains("password") -> dob = value
                    header.contains("roll") -> rollNo = value
                    header.contains("sem") -> semester = value
                    header.contains("branch") || header.contains("dept") -> branch = value
                    header.contains("email") -> email = value
                    header.contains("phone") || header.contains("mobile") -> phone = value
                    header == "attendance" || header == "attendance %" || header == "att" -> attendanceColValue = value
                    header == "cie" || header == "cie marks" || header == "mark" || header == "marks" -> cieMarksColValue = value
                }
            }

            if (usn.isNotBlank()) {
                val parsedSubjectMarks = mutableListOf<SubjectMarks>()
                for (sub in subjectsList) {
                    val prefix = sub.first
                    val nameSub = sub.second
                    val codeSub = sub.third

                    // Deduce default credits: DSP=4, VLSI=4, CN=3, ES=4, WC=3, MC=4
                    val defaultCredits = when (prefix) {
                        "dsp", "vlsi", "es" -> 4
                        "cn", "wc" -> 3
                        "mc" -> 4
                        else -> 3
                    }
                    val creditsVal = parseIntSafe(rowMap["$prefix credits"], defaultCredits)
                    val ia1Val = parseIntSafe(rowMap["$prefix ia1"], 15)
                    val ia2Val = parseIntSafe(rowMap["$prefix ia2"], 15)
                    val ia3Val = parseIntSafe(rowMap["$prefix ia3"], 15)
                    val ctaVal = parseIntSafe(rowMap["$prefix cta"], 8)
                    val cieTotalVal = parseIntSafe(rowMap["$prefix cie total"], 38)
                    val seeVal = parseIntSafe(rowMap["$prefix see"], 40)
                    val totalVal = rowMap["$prefix total"]?.toDoubleOrNull() ?: (cieTotalVal + seeVal * 0.5)
                    val gradeVal = rowMap["$prefix grade"]?.ifBlank { "B" } ?: "B"
                    val gpVal = rowMap["$prefix gp"]?.toDoubleOrNull() ?: 7.0
                    val attVal = parseAttendanceSafe(rowMap["$prefix attendance %"], 85)

                    parsedSubjectMarks.add(
                        SubjectMarks(
                            subjectCode = codeSub,
                            subjectName = nameSub,
                            credits = creditsVal,
                            ia1 = ia1Val,
                            ia2 = ia2Val,
                            ia3 = ia3Val,
                            cta = ctaVal,
                            cieTotal = cieTotalVal,
                            see = seeVal,
                            total = totalVal,
                            grade = gradeVal,
                            gp = gpVal,
                            attendance = attVal
                        )
                    )
                }

                val finalAttendanceStr = if (parsedSubjectMarks.isNotEmpty()) {
                    val avg = parsedSubjectMarks.map { it.attendance }.average().toInt()
                    "$avg%"
                } else {
                    attendanceColValue.ifBlank { "85%" }
                }

                val finalCieMarksStr = if (parsedSubjectMarks.isNotEmpty()) {
                    val avg = parsedSubjectMarks.map { it.cieTotal }.average().toInt()
                    avg.toString()
                } else {
                    cieMarksColValue.ifBlank { "42" }
                }

                val matchedSgpaCgpa = sgpaMap[usn.uppercase()]
                val sgpaList = matchedSgpaCgpa?.first ?: emptyList()
                val cgpa = matchedSgpaCgpa?.second ?: 0.0

                students.add(
                    Student(
                        usn = usn,
                        name = name.ifBlank { "Student $i" },
                        dob = dob,
                        rollNo = rollNo.ifBlank { "R-$i" },
                        semester = semester.ifBlank { "6" },
                        branch = branch.ifBlank { getBranchNameFromUsn(usn) },
                        email = email.ifBlank { "${usn.lowercase()}@sdmcet.ac.in" },
                        phone = phone.ifBlank { "+91 987654321$i" },
                        attendance = finalAttendanceStr,
                        cieMarks = finalCieMarksStr,
                        subjectMarks = parsedSubjectMarks,
                        sgpaList = sgpaList,
                        cgpa = cgpa
                    )
                )
            }
        }
        return students
    }

    private fun getFacultyMapFromStudentsSheet(context: Context): Map<String, String> {
        val prefs = context.getSharedPreferences("sdm_erp_cache", Context.MODE_PRIVATE)
        val csvData = prefs.getString("cache_students", null) ?: return emptyMap()
        val lines = csvData.lines().filter { it.isNotBlank() }
        if (lines.size < 2) return emptyMap()

        val headers = parseCsvLine(lines[0]).map { it.lowercase().trim() }
        val facultyMap = mutableMapOf<String, String>()
        val subjectKeys = listOf("dsp", "vlsi", "cn", "es", "wc", "mc")

        for (i in 1 until lines.size) {
            val values = parseCsvLine(lines[i])
            for (j in headers.indices) {
                if (j >= values.size) break
                val header = headers[j]
                val value = values[j].trim()
                if (value.isBlank()) continue
                
                for (key in subjectKeys) {
                    val targetHeader = "$key lecture"
                    if (header == targetHeader && !facultyMap.containsKey(key.uppercase())) {
                        facultyMap[key.uppercase()] = value
                    }
                }
            }
            if (facultyMap.size == subjectKeys.size) break
        }
        return facultyMap
    }

    private fun parseTimetableCsv(context: Context, csvData: String): List<TimetableEntry> {
        val lines = csvData.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val rawHeaders = parseCsvLine(lines[0]).map { it.trim() }
        val entries = mutableListOf<TimetableEntry>()
        val facultyMap = getFacultyMapFromStudentsSheet(context)

        // Check if this is the new matrix/grid layout format (e.g. first column is "Days")
        val isMatrixLayout = rawHeaders.isNotEmpty() && rawHeaders[0].equals("days", ignoreCase = true)

        if (isMatrixLayout) {
            for (i in 1 until lines.size) {
                val values = parseCsvLine(lines[i])
                if (values.isEmpty()) continue
                val day = values[0].trim()
                if (day.isBlank()) continue

                for (j in 1 until values.size) {
                    if (j >= rawHeaders.size) break
                    val timeSlot = rawHeaders[j]
                    val subject = values[j].trim()

                    // Skip empty/blank or lunch/break
                    if (subject.isBlank() || 
                        subject.equals("Break", ignoreCase = true) || 
                        subject.equals("Lunch", ignoreCase = true) ||
                        subject.equals("Interval", ignoreCase = true)) {
                        continue
                    }

                    val cleanedSubject = subject
                    val words = cleanedSubject.split(" ", "-", "/").map { it.uppercase().trim() }
                    val isDsp = cleanedSubject.contains("Signal", ignoreCase = true) || words.contains("DSP")
                    val isVlsi = cleanedSubject.contains("VLSI", ignoreCase = true)
                    val isCn = cleanedSubject.contains("Network", ignoreCase = true) || words.contains("CN")
                    val isEs = cleanedSubject.contains("Embedded", ignoreCase = true) || words.contains("ES")
                    val isWc = cleanedSubject.contains("Wireless", ignoreCase = true) || words.contains("WC")
                    val isMc = cleanedSubject.contains("Microcontroller", ignoreCase = true) || words.contains("MC")

                    val facultyClean = when {
                        isDsp -> facultyMap["DSP"] ?: "Dr. Ramesh Kumar"
                        isVlsi -> facultyMap["VLSI"] ?: "Prof. Savita Patil"
                        isCn -> facultyMap["CN"] ?: "Dr. Anand Joshi"
                        isEs -> facultyMap["ES"] ?: "Prof. Rajesh Hegde"
                        isWc -> facultyMap["WC"] ?: "Dr. Geeta Nayak"
                        isMc -> facultyMap["MC"] ?: "Prof. Sandeep Patil"
                        else -> "Dr. A. S. Patil"
                    }

                    val roomClean = when {
                        isDsp -> "LH-201"
                        isVlsi -> "LH-202"
                        isCn -> "LH-203"
                        isEs -> "LH-204"
                        isWc -> "LH-205"
                        isMc -> "LH-206"
                        else -> "LH-301"
                    }

                    val subjectCode = when {
                        cleanedSubject.contains("Compiler", ignoreCase = true) -> "CS401"
                        cleanedSubject.contains("Database", ignoreCase = true) || cleanedSubject.contains("DBMS", ignoreCase = true) -> "CS402"
                        cleanedSubject.contains("Software", ignoreCase = true) -> "CS403"
                        isCn -> "EC603"
                        cleanedSubject.contains("Web", ignoreCase = true) -> "CS405"
                        cleanedSubject.contains("Intelligence", ignoreCase = true) || cleanedSubject.contains("AI", ignoreCase = true) -> "CS406"
                        
                        isDsp -> "EC601"
                        isMc -> "EC605"
                        cleanedSubject.contains("Control", ignoreCase = true) -> "EC604"
                        cleanedSubject.contains("Analog", ignoreCase = true) -> "EC602"
                        cleanedSubject.contains("Electromagnetic", ignoreCase = true) -> "EC606"
                        isVlsi -> "EC602"
                        isWc -> "EC604"
                        isEs -> "EC603"
                        
                        else -> "FE40" + (1 + (cleanedSubject.hashCode().absoluteValue % 6))
                    }

                    val facultyEmail = facultyClean.lowercase()
                        .replace("dr.", "")
                        .replace("prof.", "")
                        .replace(" ", ".")
                        .plus("@sdmcet.ac.in")

                    val isLab = cleanedSubject.contains("Lab", ignoreCase = true) || 
                                cleanedSubject.contains("Laboratory", ignoreCase = true) || 
                                cleanedSubject.contains("Practical", ignoreCase = true)

                    val credits = if (isLab) 2 else 3
                    val lectureType = if (isLab) "Lab" else "Theory"
                    val cabinNumber = "Cabin B-${100 + (facultyClean.hashCode().absoluteValue % 150)}"

                    entries.add(
                        TimetableEntry(
                            day = day,
                            time = timeSlot,
                            subject = cleanedSubject,
                            room = roomClean,
                            faculty = facultyClean,
                            subjectCode = subjectCode,
                            facultyEmail = facultyEmail,
                            credits = credits,
                            cabinNumber = cabinNumber,
                            lectureType = lectureType
                        )
                    )
                }
            }
            return entries
        }

        val headers = rawHeaders.map { it.lowercase() }
        for (i in 1 until lines.size) {
            val values = parseCsvLine(lines[i])
            if (values.size < headers.size) continue

            var day = ""
            var time = ""
            var subject = ""
            var room = ""
            var faculty = ""

            for (j in headers.indices) {
                if (j >= values.size) break
                val value = values[j]
                val header = headers[j]
                when {
                    header.contains("day") -> day = value
                    header.contains("time") || header.contains("slot") || header.contains("hour") -> time = value
                    header.contains("subject") || header.contains("class") || header.contains("course") -> subject = value
                    header.contains("room") || header.contains("class") || header.contains("location") -> room = value
                    header.contains("faculty") || header.contains("teacher") || header.contains("prof") -> faculty = value
                }
            }

            if (day.isNotBlank() && subject.isNotBlank()) {
                val cleanedSubject = subject.trim()
                val words = cleanedSubject.split(" ", "-", "/").map { it.uppercase().trim() }
                val isDsp = cleanedSubject.contains("Signal", ignoreCase = true) || words.contains("DSP")
                val isVlsi = cleanedSubject.contains("VLSI", ignoreCase = true)
                val isCn = cleanedSubject.contains("Network", ignoreCase = true) || words.contains("CN")
                val isEs = cleanedSubject.contains("Embedded", ignoreCase = true) || words.contains("ES")
                val isWc = cleanedSubject.contains("Wireless", ignoreCase = true) || words.contains("WC")
                val isMc = cleanedSubject.contains("Microcontroller", ignoreCase = true) || words.contains("MC")

                val facultyClean = faculty.ifBlank {
                    when {
                        isDsp -> facultyMap["DSP"] ?: "Dr. Ramesh Kumar"
                        isVlsi -> facultyMap["VLSI"] ?: "Prof. Savita Patil"
                        isCn -> facultyMap["CN"] ?: "Dr. Anand Joshi"
                        isEs -> facultyMap["ES"] ?: "Prof. Rajesh Hegde"
                        isWc -> facultyMap["WC"] ?: "Dr. Geeta Nayak"
                        isMc -> facultyMap["MC"] ?: "Prof. Sandeep Patil"
                        else -> "Dr. A. S. Patil"
                    }
                }
                
                // Deduce professional fields for Timetable Card & Dialog
                val subjectCode = when {
                    cleanedSubject.contains("Compiler", ignoreCase = true) -> "CS401"
                    cleanedSubject.contains("Database", ignoreCase = true) || cleanedSubject.contains("DBMS", ignoreCase = true) -> "CS402"
                    cleanedSubject.contains("Software", ignoreCase = true) -> "CS403"
                    cleanedSubject.contains("Network", ignoreCase = true) -> "CS404"
                    cleanedSubject.contains("Web", ignoreCase = true) -> "CS405"
                    cleanedSubject.contains("Intelligence", ignoreCase = true) || cleanedSubject.contains("AI", ignoreCase = true) -> "CS406"
                    
                    cleanedSubject.contains("Signal", ignoreCase = true) || cleanedSubject.contains("DSP", ignoreCase = true) -> "EC401"
                    cleanedSubject.contains("Microcontroller", ignoreCase = true) || cleanedSubject.contains("MCU", ignoreCase = true) -> "EC402"
                    cleanedSubject.contains("Control", ignoreCase = true) -> "EC403"
                    cleanedSubject.contains("Analog", ignoreCase = true) -> "EC404"
                    cleanedSubject.contains("Electromagnetic", ignoreCase = true) -> "EC405"
                    cleanedSubject.contains("VLSI", ignoreCase = true) -> "EC406"
                    
                    else -> "FE40" + (1 + (cleanedSubject.hashCode().absoluteValue % 6))
                }
                
                val facultyEmail = facultyClean.lowercase()
                    .replace("dr.", "")
                    .replace("prof.", "")
                    .replace(" ", ".")
                    .plus("@sdmcet.ac.in")
                
                val isLab = cleanedSubject.contains("Lab", ignoreCase = true) || 
                            cleanedSubject.contains("Laboratory", ignoreCase = true) || 
                            cleanedSubject.contains("Practical", ignoreCase = true)
                
                val credits = if (isLab) 2 else 3
                val lectureType = if (isLab) "Lab" else "Theory"
                val cabinNumber = "Cabin B-${100 + (facultyClean.hashCode().absoluteValue % 150)}"

                entries.add(
                    TimetableEntry(
                        day = day,
                        time = time.ifBlank { "09:00 AM - 10:00 AM" },
                        subject = cleanedSubject,
                        room = room.ifBlank { "LH-201" },
                        faculty = facultyClean,
                        subjectCode = subjectCode,
                        facultyEmail = facultyEmail,
                        credits = credits,
                        cabinNumber = cabinNumber,
                        lectureType = lectureType
                    )
                )
            }
        }
        return entries
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '\"') {
                inQuotes = !inQuotes
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString().trim().removeSurrounding("\""))
                current.setLength(0)
            } else {
                current.append(c)
            }
            i++
        }
        result.add(current.toString().trim().removeSurrounding("\""))
        return result
    }

    private fun getBranchNameFromUsn(usn: String): String {
        val cleaned = usn.uppercase()
        return when {
            cleaned.contains("CS") -> "Computer Science & Engineering"
            cleaned.contains("IS") -> "Information Science & Engineering"
            cleaned.contains("EC") -> "Electronics & Communication Engineering"
            cleaned.contains("EE") -> "Electrical & Electronics Engineering"
            cleaned.contains("ME") -> "Mechanical Engineering"
            cleaned.contains("CV") -> "Civil Engineering"
            cleaned.contains("CH") -> "Chemical Engineering"
            else -> "Engineering"
        }
    }
}
