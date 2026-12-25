package dev.learning.expenses

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpensesTest {
    @Test fun totalsWholeRupees() = assertEquals(450L, totalRupees(listOf(120L, 80L, 250L)))
    @Test fun emptyTotal() = assertEquals(0L, totalRupees(emptyList()))
    @Test fun missingName() = assertEquals("Guest", displayName(null))
    @Test fun blankName() = assertEquals("Guest", displayName("  "))
}
