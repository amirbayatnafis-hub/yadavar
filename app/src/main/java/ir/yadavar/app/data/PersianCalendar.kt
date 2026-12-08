package ir.yadavar.app.data

/**
 * تبدیل تاریخ شمسی، میلادی و قمری (جدولی/کویتی).
 * الگوریتم شمسی بر اساس jalaali-js (Borkowski) — تست‌شده بدون خطا برای ۱۳۰۰ تا ۱۵۰۰.
 * روز هفته: (jdn + 2) % 7  →  0=شنبه … 6=جمعه
 */
object PersianCalendar {

    private val BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
        1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    private fun div(a: Int, b: Int): Int = a / b          // truncate toward zero
    private fun mod(a: Int, b: Int): Int = a - div(a, b) * b

    /** گرگorian year و روز اول فروردین در ماه مارس */
    private fun jalCalCore(jy: Int): Triple<Int, Int, Pair<Int, Int>> {
        val gy = jy + 621
        var leapJ = -14
        var jp = BREAKS[0]
        var jump = 0
        for (i in 1 until BREAKS.size) {
            val jm = BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
            jp = jm
        }
        val n = jy - jp
        leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)
        if (mod(jump, 33) == 4 && jump - n == 4) leapJ += 1
        val leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150
        val march = 20 + leapJ - leapG
        return Triple(gy, march, Pair(jump, n))
    }

    private fun leapFromCycle(jump: Int, n: Int): Int {
        var adjusted = n
        if (jump - n < 6) adjusted = n - jump + div(jump + 4, 33) * 33
        var leap = mod(mod(adjusted + 1, 33) - 1, 4)
        if (leap == -1) leap = 4
        return leap
    }

    fun isJalaliLeap(jy: Int): Boolean {
        val (_, _, cycle) = jalCalCore(jy)
        return leapFromCycle(cycle.first, cycle.second) == 0
    }

    private fun g2d(gy: Int, gm: Int, gd: Int): Int {
        var d = div((gy + div(gm - 8, 6) + 100100) * 1461, 4) +
                div(153 * mod(gm + 9, 12) + 2, 5) + gd - 34840408
        d = d - div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) + 752
        return d
    }

    fun d2g(jdn: Int): Triple<Int, Int, Int> {
        var j = 4 * jdn + 139361631
        j += div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908
        val i = div(mod(j, 1461), 4) * 5 + 308
        val gd = div(mod(i, 153), 5) + 1
        val gm = mod(div(i, 153), 12) + 1
        val gy = div(j, 1461) - 100100 + div(8 - gm, 6)
        return Triple(gy, gm, gd)
    }

    fun j2d(jy: Int, jm: Int, jd: Int): Int {
        val (gy, march, _) = jalCalCore(jy)
        return g2d(gy, 3, march) + (jm - 1) * 31 - div(jm, 7) * (jm - 7) + jd - 1
    }

    fun d2j(jdn: Int): Triple<Int, Int, Int> {
        val gy = d2g(jdn).first
        var jy = gy - 621
        val (gy2, march, cycle) = jalCalCore(jy)
        val jdn1f = g2d(gy2, 3, march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) return Triple(jy, 1 + div(k, 31), mod(k, 31) + 1)
            k -= 186
        } else {
            jy -= 1
            k += 179
            if (leapFromCycle(cycle.first, cycle.second) == 1) k += 1
        }
        return Triple(jy, 7 + div(k, 30), mod(k, 30) + 1)
    }

    fun jalaliMonthLength(jy: Int, jm: Int): Int =
        if (jm <= 6) 31 else if (jm <= 11) 30 else if (isJalaliLeap(jy)) 30 else 29

    fun dayOfWeek(jdn: Int): Int = (jdn + 2) % 7   // 0=شنبه … 6=جمعه

    // ---- قمری (جدولی) ----
    fun hijriToJdn(hy: Int, hm: Int, hd: Int): Int =
        hd + 29 * (hm - 1) + div(hm, 2) + 354 * (hy - 1) + div(3 + 11 * hy, 30) + 1948439 - 1

    fun jdnToHijri(jdn: Int): Triple<Int, Int, Int> {
        var l = jdn - 1948440 + 10632
        val n = div(l - 1, 10631)
        l = l - 10631 * n + 354
        val j = div(10985 - l, 5316) * div(50 * l, 17719) + div(l, 5670) * div(43 * l, 15238)
        l = l - div(30 - j, 15) * div(17719 * j, 50) - div(j, 16) * div(15238 * j, 43) + 29
        val m = div(24 * l, 709)
        val d = l - div(709 * m, 24)
        val y = 30 * n + j - 30
        return Triple(y, m, d)
    }

    // ---- کمکی‌ها ----
    fun todayJdn(): Int {
        val now = java.time.LocalDate.now()
        return g2d(now.year, now.monthValue, now.dayOfMonth)
    }

    fun jdnFromLocalDate(year: Int, month: Int, day: Int): Int = g2d(year, month, day)

    fun toLocalDate(jdn: Int): java.time.LocalDate {
        val (y, m, d) = d2g(jdn)
        return java.time.LocalDate.of(y, m, d)
    }

    val jalaliMonthNames = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )
    val hijriMonthNames = arrayOf(
        "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی",
        "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه"
    )
    val gregorianMonthNames = arrayOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )
    val weekDayNames = arrayOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
}
