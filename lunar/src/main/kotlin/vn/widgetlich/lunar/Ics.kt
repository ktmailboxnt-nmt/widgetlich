package vn.widgetlich.lunar

/** Một sự kiện cả ngày để xuất ra file .ics (Google Calendar, Apple Calendar...). */
data class IcsEvent(val uid: String, val title: String, val date: SolarDate, val description: String = "")

object Ics {
    private fun escape(text: String): String = text
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")

    private fun fmt(d: SolarDate) = "%04d%02d%02d".format(d.year, d.month, d.day)

    fun build(events: List<IcsEvent>, calendarName: String = "Lịch Việt"): String {
        val sb = StringBuilder()
        fun line(s: String) = sb.append(s).append("\r\n")
        line("BEGIN:VCALENDAR")
        line("VERSION:2.0")
        line("PRODID:-//WidgetLich//Lich Viet//VI")
        line("CALSCALE:GREGORIAN")
        line("X-WR-CALNAME:${escape(calendarName)}")
        for (e in events) {
            val next = LunarCalendar.jdToDate(LunarCalendar.jdFromDate(e.date.day, e.date.month, e.date.year) + 1)
            line("BEGIN:VEVENT")
            line("UID:${e.uid}")
            line("DTSTAMP:${fmt(e.date)}T000000Z")
            line("DTSTART;VALUE=DATE:${fmt(e.date)}")
            line("DTEND;VALUE=DATE:${fmt(next)}")
            line("SUMMARY:${escape(e.title)}")
            if (e.description.isNotEmpty()) line("DESCRIPTION:${escape(e.description)}")
            line("END:VEVENT")
        }
        line("END:VCALENDAR")
        return sb.toString()
    }
}
