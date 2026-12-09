package com.example

import org.junit.Assert.*
import org.junit.Test
import java.net.URL

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun downloadUserLogo() {
    try {
      val url = URL("https://docs.google.com/uc?export=download&id=10GnD_IkNYs6AR-H27HagoSosMQrg6JiJ")
      val connection = url.openConnection()
      connection.connect()
      val bytes = connection.getInputStream().readBytes()
      assertTrue(bytes.isNotEmpty())
      
      val destFile = java.io.File("src/main/res/drawable/img_sdmcet_logo_new.png")
      destFile.writeBytes(bytes)
      println("Logo downloaded successfully, size: ${bytes.size} bytes")
    } catch (e: Exception) {
      val errorFile = java.io.File("download_error.txt")
      errorFile.writeText("Error: ${e.message}\n${e.stackTraceToString()}")
      fail("Failed to download logo: ${e.message}")
    }
  }

  @Test
  fun fetchSheetInfo() {
    try {
      val csvData = "Sl. No.,Roll No.,USN,Name,DOB,Email,Phone,Branch,Semester,DSP IA1,DSP IA2,DSP IA3,DSP CTA,DSP CIE Total,DSP Attendance %,VLSI IA1,VLSI IA2,VLSI IA3,VLSI CTA,VLSI CIE Total,VLSI Attendance %,CN IA1,CN IA2,CN IA3,CN CTA,CN CIE Total,CN Attendance %,ES IA1,ES IA2,ES IA3,ES CTA,ES CIE Total,ES Attendance %,WC IA1,WC IA2,WC IA3,WC CTA,WC CIE Total,WC Attendance %,MC IA1,MC IA2,MC IA3,MC CTA,MC CIE Total,MC Attendance %\n" +
              "1,001,2SD23EC001,Sneha Shetti,2026-06-28,sneha.shetty1@gmail.com,9562823562,Electronics and Communication Engineering,6,17,10,12,5,48,87,19,14,18,10,47,78,10,8,9,7,26,88,9,12,18,10,40,71,13,15,10,8,36,77,10,13,14,10,37,67"
      
      val repo = com.example.data.ErpRepository()
      val parseMethod = com.example.data.ErpRepository::class.java.getDeclaredMethod("parseStudentsCsv", String::class.java, Map::class.java)
      parseMethod.isAccessible = true
      val students = parseMethod.invoke(repo, csvData, emptyMap<String, Pair<List<Double>, Double>>()) as List<com.example.data.Student>
      
      assertEquals(1, students.size)
      val student = students[0]
      assertEquals("2SD23EC001", student.usn)
      assertEquals("Sneha Shetti", student.name)
      assertEquals(6, student.subjectMarks.size)
      
      val dsp = student.subjectMarks.find { it.subjectCode == "18EC61" }
      assertNotNull(dsp)
      assertEquals(17, dsp!!.ia1)
      assertEquals(10, dsp.ia2)
      assertEquals(12, dsp.ia3)
      assertEquals(5, dsp.cta)
      assertEquals(48, dsp.cieTotal)
      assertEquals(87, dsp.attendance)
      
      val file = java.io.File("sheet_info.txt")
      file.writeText("SUCCESS: Verified subjectMarks parsing successfully.")
    } catch (e: Exception) {
      val file = java.io.File("sheet_info.txt")
      file.writeText("Error: ${e.message}\n${e.stackTraceToString()}")
      fail(e.message)
    }
  }

  @Test
  fun checkLogoFile() {
    val file1 = java.io.File("src/main/res/drawable/img_sdmcet_logo_new.png")
    println("LOGCHECK: File exists at src/main/res/drawable/img_sdmcet_logo_new.png: ${file1.exists()}, size: ${file1.length()} bytes")
    val file2 = java.io.File("app/src/main/res/drawable/img_sdmcet_logo_new.png")
    println("LOGCHECK: File exists at app/src/main/res/drawable/img_sdmcet_logo_new.png: ${file2.exists()}, size: ${file2.length()} bytes")
  }
}

