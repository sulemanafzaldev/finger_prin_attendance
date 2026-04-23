package com.example.fingerprint.utils

object DateUtils {

    private val formatter = java.text.SimpleDateFormat(
        "dd-MM-yyyy",
        java.util.Locale.getDefault()
    )

    fun getCurrentWeek(): Pair<String, String> {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        val start = formatter.format(cal.time)

        cal.add(java.util.Calendar.DAY_OF_WEEK, 6)
        val end = formatter.format(cal.time)

        return start to end
    }

    fun getCurrentMonth(): Pair<String, String> {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
        val start = formatter.format(cal.time)

        cal.add(java.util.Calendar.MONTH, 1)
        cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
        val end = formatter.format(cal.time)

        return start to end
    }

    fun getTodayDate(): String {
        return formatter.format(java.util.Calendar.getInstance().time)
    }

    fun getYesterdayDate(): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
        return formatter.format(cal.time)
    }

    fun parseDate(date: String): java.util.Date? {
        return try {
            formatter.parse(date)
        } catch (e: Exception) {
            null
        }
    }

    fun getDatesBetween(startDate: String, endDate: String): List<String> {
        val result = mutableListOf<String>()

        val start = formatter.parse(startDate) ?: return emptyList()
        val end = formatter.parse(endDate) ?: return emptyList()

        val cal = java.util.Calendar.getInstance()
        cal.time = start

        val endCal = java.util.Calendar.getInstance()
        endCal.time = end

        while (!cal.after(endCal)) {
            result.add(formatter.format(cal.time))
            cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        }

        return result
    }
}