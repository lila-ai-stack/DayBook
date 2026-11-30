package com.lilarai.daybook

import com.lilarai.daybook.util.AmountFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class AmountFormatterTest {

    @Test
    fun format_under1000_formatsAsWholeNumber() {
        assertEquals("0", AmountFormatter.format(0.0))
        assertEquals("750", AmountFormatter.format(750.0))
        assertEquals("-500", AmountFormatter.format(-500.0))
        assertEquals("999", AmountFormatter.format(999.0))
    }

    @Test
    fun format_nearZero_doesNotProduceNegativeZero() {
        assertEquals("0", AmountFormatter.format(-0.0))
        assertEquals("0", AmountFormatter.format(-0.001))
        assertEquals("0", AmountFormatter.format(0.001))
        assertEquals("0", AmountFormatter.format(Double.NaN))
    }

    @Test
    fun format_1000to99999_formatsWithK() {
        assertEquals("1K", AmountFormatter.format(1000.0))
        assertEquals("1.5K", AmountFormatter.format(1500.0))
        assertEquals("78.56K", AmountFormatter.format(78560.0))
        assertEquals("-78.56K", AmountFormatter.format(-78560.0))
        assertEquals("99.99K", AmountFormatter.format(99990.0))
    }

    @Test
    fun format_100000AndAbove_formatsWithL() {
        assertEquals("1L", AmountFormatter.format(100000.0))
        assertEquals("78.23L", AmountFormatter.format(7823000.0))
        assertEquals("-78.23L", AmountFormatter.format(-7823000.0))
        assertEquals("10L", AmountFormatter.format(1000000.0))
    }
}
