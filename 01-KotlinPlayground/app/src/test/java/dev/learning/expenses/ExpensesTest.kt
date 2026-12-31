package dev.learning.expenses

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpensesTest {
    @Test fun totalsWholeRupees() = assertEquals(450L, totalRupees(listOf(120L, 80L, 250L)))
    @Test fun emptyTotal() = assertEquals(0L, totalRupees(emptyList()))
    @Test fun missingName() = assertEquals("Guest", displayName(null))
    @Test fun blankName() = assertEquals("Guest", displayName("  "))

    @Test fun parseExpenseAmountValidAmount() {
        assertEquals(250L, parseExpenseAmount("250"))
    }
    @Test fun parseExpenseAmountSurroundingWhitespace() {
        assertEquals(250L, parseExpenseAmount(" 250 "))
    }
    @Test fun parseExpenseAmountNullInput() {
        assertNull(parseExpenseAmount(input = null))
    }
    @Test fun parseExpenseAmountEmptyInput() {
        assertNull(parseExpenseAmount(input = ""))
    }
    @Test fun parseExpenseAmountWhitespaceOnlyInput() {
        assertNull(parseExpenseAmount(input = " "))
    }
    @Test fun parseExpenseAmountZeroInput() {
        assertNull(parseExpenseAmount(input = "0"))
    }
    //@Test fun parseExpenseAmountNegativeInput()
    @Test fun `parseExpenseAmount returns null for negative input`() {
        assertNull(parseExpenseAmount(input = "-123"))
    }

    @Test fun parseExpenseAmountInvalidSuffix() {
        assertNull(parseExpenseAmount(input = "100L"))
    }
    @Test fun parseExpenseAmountDecimalInput() {
        assertNull(parseExpenseAmount(input = "50.05"))
    }
    @Test fun parseExpenseAmountOverflow() {
        assertNull(parseExpenseAmount(input = "9223372036854775808"))
    }

    @Test fun calcRemainingBudgetNormalSpending() {
        assertEquals(600L, calcRemainingBudget(budget = "1000", amounts = listOf(250, 150)))
    }

    @Test fun `calcRemainingBudget Exact budget consumed`() {
        assertEquals(0L, calcRemainingBudget(budget = "1000", amounts = listOf(600, 400)))
    }

    @Test fun `calcRemainingBudget Overspending`() {
        assertEquals(-100L, calcRemainingBudget(budget = "1000", amounts = listOf(600, 500)))
    }

    @Test fun `calcRemainingBudget Empty expenses`() {
        assertEquals(1000L, calcRemainingBudget(budget = "1000", amounts = emptyList()))
    }

    @Test fun `calcRemainingBudget Null budget`() {
        assertNull(calcRemainingBudget(budget = null, amounts = listOf(600, 500)))
    }

    @Test fun `calcRemainingBudget Invalid budget`() {
        assertNull(calcRemainingBudget(budget = "ABC", amounts = listOf(600, 500)))
    }

    @Test fun `calcRemainingBudget zero budget`() {
        assertNull(calcRemainingBudget(budget = "0", amounts = listOf(600, 500)))
    }
}
