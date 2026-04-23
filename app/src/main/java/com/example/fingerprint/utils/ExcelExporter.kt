package com.example.fingerprint.utils

import android.content.Context
import android.os.Environment
import android.widget.Toast
import com.example.fingerprint.data.local.db.attandece.AttendanceEntity
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream

object ExcelExporter {

    fun exportAttendanceToExcel(context: Context, attendanceList: List<AttendanceEntity>) {
        if (attendanceList.isEmpty()) {
            Toast.makeText(context, "No data to export", Toast.LENGTH_SHORT).show()
            return
        }

        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("Attendance Report")

        // 1. Header Row
        val headerRow = sheet.createRow(0)
        val headers = arrayOf("ID", "Emp ID", "Name", "Date", "Status", "Time In", "Time Out")
        for (i in headers.indices) {
            headerRow.createCell(i).setCellValue(headers[i])
        }

        // 2. Data Rows
        for (i in attendanceList.indices) {
            val row = sheet.createRow(i + 1)
            val record = attendanceList[i]

            row.createCell(0).setCellValue(record.id.toDouble())
            row.createCell(1).setCellValue(record.empId)
            row.createCell(2).setCellValue(record.fullName)
            row.createCell(3).setCellValue(record.date)
            row.createCell(4).setCellValue(record.status)
            row.createCell(5).setCellValue(record.timeIn)
            row.createCell(6).setCellValue(record.timeOut)
        }

        // 3. Save to File
        try {
            val fileName = "Attendance_Report_${System.currentTimeMillis()}.xlsx"
            val filePath = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)

            val outputStream = FileOutputStream(filePath)
            workbook.write(outputStream)
            outputStream.close()
            workbook.close()

            Toast.makeText(context, "Excel saved: ${filePath.absolutePath}", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}