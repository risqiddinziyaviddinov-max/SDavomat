package uz.unidavomat.app.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import uz.unidavomat.app.data.AttendanceRecord
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GoogleSheetsSync {

    suspend fun syncRecords(
        webAppUrl: String,
        records: List<AttendanceRecord>
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (webAppUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Google Sheet URL kiritilmagan"))
        }
        if (records.isEmpty()) {
            return@withContext Result.success(0)
        }

        try {
            val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val jsonArray = JSONArray()
            for (r in records) {
                val obj = JSONObject().apply {
                    put("id", r.id)
                    put("date", r.dateKey)
                    put("time", timeFormat.format(Date(r.timestamp)))
                    put("subject", r.subjectName)
                    put("teacher", r.teacherName)
                    put("faculty", r.faculty)
                    put("direction", r.direction)
                    put("group", r.groupName)
                    put("studentCode", r.studentCode)
                    put("fullName", r.fullName)
                    put("status", r.status)
                    put("confidence", "${(r.confidence * 100).toInt()}%")
                }
                jsonArray.put(obj)
            }

            val payload = JSONObject().apply {
                put("records", jsonArray)
            }

            val url = URL(webAppUrl.trim())
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
                connectTimeout = 15000
                readTimeout = 15000
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val responseCode = conn.responseCode
            conn.disconnect()

            if (responseCode in 200..302) {
                Result.success(records.size)
            } else {
                Result.failure(RuntimeException("Server xatosi: HTTP $responseCode"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
