package dev.learning.expenses
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse

class ExpenseTest {
    @Test fun `constructor Valid expense of ₹250`() {
        // Arrange
        val expectedAmount = 250L

        // Act
        val expense = Expense("Lunch", expectedAmount)

        // Assert
        assertEquals(expectedAmount, expense.amount)
    }

    @Test
    fun `constructor blank title throws exception`() {
        assertThrows(IllegalArgumentException::class.java) {
            Expense("   ", 250L)
        }
    }

    @Test
    fun `constructor zero amount throws exception`() {
        assertThrows(IllegalArgumentException::class.java) {
            Expense("ABC ", 0L)
        }
    }

    @Test
    fun `constructor negative amount throws exception`() {
        assertThrows(IllegalArgumentException::class.java) {
            Expense("ABC", -200L)
        }
    }

    @Test fun `factory valid title and amount`() {
        val expense = Expense.create("Lunch", "250")
        assertNotNull(expense)
    }

    @Test fun `factory null title`() {
        assertNull(Expense.create(title = null, amount = "350"))
    }

    @Test fun `factory invalid amount`() {
        assertNull(Expense.create(title = "Coffee", amount = "abc"))
    }

    @Test fun `factory title with space`() {
        val expense = Expense.create(title = " Coffee ", amount = "150")
        assertEquals("Coffee",expense?.title)
    }

    @Test fun `factory category check`() {
        val expense = Expense.create(title = "Coffee", amount = "150", category = " food ")
        assertEquals("FOOD", expense?.category)
    }

    @Test fun `factory missing category check`() {
        val expense = Expense.create(title = "Coffee", amount = "150")
        assertEquals("OTHER", expense?.category)
    }

    @Test fun `factory expensive check false`() {
        val expense = requireNotNull( Expense.create(title = "Coffee", amount = "1000"))
        assertFalse(expense.isExpensive)
    }

    @Test fun `factory expensive check true`() {
        val expense = requireNotNull(Expense.create(title = "Coffee", amount = "1001"))
        assertTrue(expense.isExpensive)
    }

    @Test fun `factory non recurring yearly expense`() {
        val expense = Expense.create(title = "Coffee", amount = "1001")
        assertEquals(1001L, expense?.yearlyExpense())
    }

    @Test fun `factory  recurring yearly expense`() {
        val expense = Expense.create(title = "Coffee", amount = "649", isRecurring = true)
        assertEquals(7788L, expense?.yearlyExpense())
    }

    @Test fun `constructor  recurring yearly expense`() {
        val expense = Expense(title = "Coffee", amount = 649, isRecurring = true)
        assertEquals(7788, expense.yearlyExpense())
    }
}