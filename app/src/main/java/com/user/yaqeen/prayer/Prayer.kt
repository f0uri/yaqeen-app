package com.user.yaqeen.prayer

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.*

/** Local solar prayer-time calculation (no network). Standard PrayTimes math. */
enum class CalcMethod(val label: String, val fajrAngle: Double, val ishaAngle: Double,
                      val dhuhrOffsetMin: Int = 0, val maghribOffsetMin: Int = 0) {
    MOROCCO("المغرب", 19.0, 17.0, dhuhrOffsetMin = 5, maghribOffsetMin = 5),
    MAKKAH("أم القرى", 18.5, 0.0),
    MWL("رابطة العالم الإسلامي", 18.0, 17.0),
    EGYPT("مصر", 19.5, 17.5),
    ISNA("أمريكا الشمالية", 15.0, 15.0),
    KARACHI("كراتشي", 18.0, 18.0)
}

data class PrayerDay(
    val date: LocalDate,
    val fajr: LocalTime, val sunrise: LocalTime, val dhuhr: LocalTime,
    val asr: LocalTime, val maghrib: LocalTime, val isha: LocalTime
) {
    fun list(): List<Pair<String, LocalTime>> = listOf(
        "الفجر" to fajr, "الشروق" to sunrise, "الظهر" to dhuhr,
        "العصر" to asr, "المغرب" to maghrib, "العشاء" to isha
    )
}

object PrayerCalc {
    fun compute(date: LocalDate, lat: Double, lng: Double, zone: ZoneId,
                method: CalcMethod, hanafiAsr: Boolean): PrayerDay {
        val tzHours = zone.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - lng / (15.0 * 24.0)
        fun sunAngleTime(angle: Double, morning: Boolean): Double {
            val decl = sunDeclination(jd)
            val noon = midDay(jd)
            val cosH = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) /
                (cos(rad(decl)) * cos(rad(lat)))
            val h = deg(acos(cosH.coerceIn(-1.0, 1.0))) / 15.0
            return if (morning) noon - h else noon + h
        }
        fun asrTime(): Double {
            val decl = sunDeclination(jd)
            val factor = if (hanafiAsr) 2.0 else 1.0
            val angle = -deg(atan(1.0 / (factor + tan(rad(abs(lat - decl))))))
            return sunAngleTime(angle, morning = false)
        }
        fun adjust(hours: Double, offsetMin: Int = 0): LocalTime {
            val local = hours + tzHours - lng / 15.0 + offsetMin / 60.0
            val wrapped = ((local % 24.0) + 24.0) % 24.0
            val totalMin = (wrapped * 60.0).roundToInt()
            return LocalTime.of((totalMin / 60) % 24, totalMin % 60)
        }
        val maghribH = sunAngleTime(0.833, morning = false)
        val ishaH = if (method == CalcMethod.MAKKAH) maghribH + 1.5
                    else sunAngleTime(method.ishaAngle, morning = false)
        return PrayerDay(
            date = date,
            fajr = adjust(sunAngleTime(method.fajrAngle, morning = true)),
            sunrise = adjust(sunAngleTime(0.833, morning = true)),
            dhuhr = adjust(midDay(jd), method.dhuhrOffsetMin),
            asr = adjust(asrTime()),
            maghrib = adjust(maghribH, method.maghribOffsetMin),
            isha = adjust(ishaH, if (method == CalcMethod.MAKKAH) method.maghribOffsetMin else 0)
        )
    }

    /** Next prayer name + datetime from now (skips sunrise), rolling to tomorrow Fajr. */
    fun next(now: LocalDateTime, lat: Double, lng: Double, zone: ZoneId,
             method: CalcMethod, hanafiAsr: Boolean): Pair<String, LocalDateTime> {
        val today = compute(now.toLocalDate(), lat, lng, zone, method, hanafiAsr)
        val candidates = listOf(
            "الفجر" to today.fajr, "الظهر" to today.dhuhr, "العصر" to today.asr,
            "المغرب" to today.maghrib, "العشاء" to today.isha
        )
        for ((name, time) in candidates) {
            val dt = LocalDateTime.of(now.toLocalDate(), time)
            if (dt.isAfter(now)) return name to dt
        }
        val tomorrow = compute(now.toLocalDate().plusDays(1), lat, lng, zone, method, hanafiAsr)
        return "الفجر" to LocalDateTime.of(now.toLocalDate().plusDays(1), tomorrow.fajr)
    }

    private fun julian(y: Int, m: Int, d: Int): Double {
        var year = y; var month = m
        if (month <= 2) { year -= 1; month += 12 }
        val a = floor(year / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (year + 4716)) + floor(30.6001 * (month + 1)) + d + b - 1524.5
    }
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        val eqt = q / 15.0 - ra
        return decl to eqt
    }
    private fun sunDeclination(jd: Double) = sunPosition(jd).first
    private fun midDay(jd: Double) = fixHour(12.0 - sunPosition(jd).second)
    private fun rad(deg: Double) = Math.toRadians(deg)
    private fun deg(rad: Double) = Math.toDegrees(rad)
    private fun fixAngle(a: Double) = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(a: Double) = ((a % 24.0) + 24.0) % 24.0
}
