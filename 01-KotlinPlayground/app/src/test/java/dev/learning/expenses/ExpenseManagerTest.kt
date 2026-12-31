package dev.learning.expenses
import org.junit.Before
import org.junit.After
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame



class ExpenseManagerTest {
    @Before
    fun setUp() {
        ExpenseManager.clear()
    }

    @After
    fun tearDown() {
        ExpenseManager.clear()
    }

    private fun addSampleExpenses(): Expense {
        // Create and add the three expenses
        val lunch = Expense("Lunch", 250L)

        val netflix = Expense(
            "Netflix", 649L, isRecurring = true
        )

        val rent = Expense(
            "Rent", 25000L, isRecurring = true
        )

        ExpenseManager.addExpense(lunch)
        ExpenseManager.addExpense(netflix)
        ExpenseManager.addExpense(rent)
        return rent
    }

    @Test fun `Initially empty manager`() {
        assertEquals(0, ExpenseManager.getExpenses().size)
    }

    @Test fun `Adding three expenses`(){
        addSampleExpenses()
        assertEquals(3, ExpenseManager.getExpenses().size)
    }

    @Test fun `Total expenses`(){
        addSampleExpenses()
        assertEquals(25899L, ExpenseManager.totalExpenses())
    }

    @Test fun `Total yearly expenses`(){
        addSampleExpenses()
        assertEquals(308038L, ExpenseManager.totalYearlyExpenses())
    }

    @Test fun `Expensive expenses`(){
        val rent = addSampleExpenses()
        assertEquals(1, ExpenseManager.expensiveExpenses().size)
        assertSame(
            rent,
            ExpenseManager.expensiveExpenses().single()
        )
    }

    @Test fun `Clearing manager`(){
        addSampleExpenses()
        ExpenseManager.clear()
        assertEquals(0, ExpenseManager.getExpenses().size)
    }

    @Test fun `Snapshot after clearing manager`(){
        addSampleExpenses()

        val snap = ExpenseManager.getExpenses()
        ExpenseManager.clear()
        assertEquals(3, snap.size)
    }

    @Test fun `Modifying original expense notes`(){
        val lunch = Expense("Lunch", 250L)
        lunch.notes = "lunch notes"

        val netflix = Expense(
            "Netflix", 649L, isRecurring = true
        )

        val rent = Expense(
            "Rent", 25000L, isRecurring = true
        )

        ExpenseManager.addExpense(lunch)
        ExpenseManager.addExpense(netflix)
        ExpenseManager.addExpense(rent)


        val snap = ExpenseManager.getExpenses()
        ExpenseManager.clear()
        val snapNoteExpense = snap.single { it.hasNotes }
        lunch.notes = "lunch notes updated"

        assertSame(lunch,snapNoteExpense)
        assertEquals(
            "lunch notes updated",
            snapNoteExpense.notes
        )
    }



}