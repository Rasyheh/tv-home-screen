package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class CountdownTest {
    private fun fmt(minutes: Long, seconds: Long = 0) =
        Countdown.format(Duration.ofMinutes(minutes).plusSeconds(seconds))

    @Test fun minutesOnly() = assertEquals("بعد ٤٢ د", fmt(42))
    @Test fun hoursAndMinutes() = assertEquals("بعد ١ س ٢٠ د", fmt(80))
    @Test fun exactlyOneHour() = assertEquals("بعد ١ س", fmt(60))
    @Test fun roundsUpPartialMinutes() = assertEquals("بعد ٤٣ د", fmt(42, 10))
    @Test fun roundsUpIntoTheHour() = assertEquals("بعد ١ س", fmt(59, 1))
    @Test fun underOneMinuteShowsOne() = assertEquals("بعد ١ د", fmt(0, 20))
    @Test fun zeroOrNegativeShowsOne() = assertEquals("بعد ١ د", fmt(0, -5))
    @Test fun longWaitAfterIsha() = assertEquals("بعد ١٠ س ٥ د", fmt(605))

    @Test fun arabicIndicDigits() = assertEquals("٠١٢٣٤٥٦٧٨٩", Countdown.toArabicIndic("0123456789"))
}
