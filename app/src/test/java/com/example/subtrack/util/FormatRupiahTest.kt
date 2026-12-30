package com.example.subtrack.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Format angka Rupiah dan pembacaan input nominal dari pengguna
class FormatRupiahTest {

    @Test
    fun formatThousands_usesDotSeparator() {
        assertEquals("186.000", formatThousands(186_000))
        assertEquals("1.250.500", formatThousands(1_250_500))
    }

    @Test
    fun formatThousands_smallNumbersHaveNoSeparator() {
        assertEquals("0", formatThousands(0))
        assertEquals("999", formatThousands(999))
    }

    @Test
    fun numberFromText_acceptsFormattedAndPlainInput() {
        assertEquals(186_000L, numberFromText("186.000"))
        assertEquals(186_000L, numberFromText("186000"))
        assertEquals(186_000L, numberFromText("Rp186.000"))
    }

    @Test
    fun numberFromText_returnsNullWithoutDigits() {
        assertNull(numberFromText(""))
        assertNull(numberFromText("abc"))
    }
}
