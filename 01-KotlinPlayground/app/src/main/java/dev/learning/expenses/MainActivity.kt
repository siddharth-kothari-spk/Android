package dev.learning.expenses

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import java.math.BigDecimal

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val amounts = listOf(120L, 80L, 250L, 300)
        val name = displayName(" Sidd harth ")
        val total = totalRupees(amounts)
        val remainingBudget = remainingBudget(100, amounts)
        checkBigDecimal()
    /*    //nullSafetyMethod()
        //processUser(name)
        //processUser(null)
        //printName(name)
        //printName(null)
        //scopeFunction()

        println(normalizeCategory("Food"))
        println(normalizeCategory("Travel"))
        println(normalizeCategory(" "))
        println(normalizeCategory(""))
        println("\n")
        println(parseExpenseAmount("1000"))
        println(parseExpenseAmount(" 1000 "))
        println(parseExpenseAmount("-1000"))
        println(parseExpenseAmount("1000.0"))
        println(parseExpenseAmount("0"))
        println(parseExpenseAmount("xyz"))
        println(parseExpenseAmount(""))
        println(parseExpenseAmount(" "))
        println("\n")

        println(calcRemainingBudget("1000", listOf(120L, 80L, 250L)))
        println(calcRemainingBudget("100", listOf(120L, 80L, 250L)))
        println(calcRemainingBudget("abc", listOf(120L, 80L, 250L)))
        println(calcRemainingBudget(" ", listOf(120L, 80L, 250L)))
        println(calcRemainingBudget("", listOf(120L, 80L, 250L)))
        println(calcRemainingBudget(budget = null, listOf(120L, 80L, 250L)))
        println("\n")

        processUser2(name)
        processUser2(null)

*/


        setContentView(TextView(this).apply {
            textSize = 22f
            setPadding(64, 160, 64, 64)
            text = "Hello, $name\n\nExpenses: $amounts\nTotal: ₹$total \n Half amount: ${total / 2}, \n Remaining budget = $remainingBudget"

            //text = "Half amount: ${total / 2}"
        })


/*
        val lunch = Expense(
            title = "Lunch",
            amount = 250L,
            category = "food"
        )


        val netflix = Expense(
            title = "Netflix",
            amount = 649L,
            category = "entertainment",
            isRecurring = true
        )

        netflix.notes = "has notes now"
        println(netflix.hasNotes)

        val rent = Expense(
            title = "Rent",
            amount = 25000L,
            category = "housing",
            isRecurring = true,
            notes = "Monthly house rent"
        )

        listOf(lunch, netflix, rent).forEach {
            it.printExpenseDetails()
        }

        val expense1 = Expense.create("Lunch", "250")
        val expense2 = Expense.create(" Lunch", "250")
        val expense3 = Expense.create(title = null, "250")
        val expense4 = Expense.create(" ", "250")
        val expense5 = Expense.create("Lunch", "-100")
        val expense6 = Expense.create("Food", "0")
        println(expense1?.title)
        println(expense2?.title)
        println(expense3?.title)
        println(expense4?.title)
        println(expense5?.title)
        println(expense6?.title)


        ExpenseManager.addExpense(lunch)
        ExpenseManager.addExpense(netflix)
        ExpenseManager.addExpense(rent)

        println(ExpenseManager.totalExpenses())
        println(ExpenseManager.totalYearlyExpenses())
        println(ExpenseManager.getExpenses().size)
        println(ExpenseManager.expensiveExpenses())
        val snap = ExpenseManager.getExpenses()
        println("before clear snap: ${snap.size}")
        ExpenseManager.clear()
        println("after clear snap: ${snap.size}")
        println(ExpenseManager.getExpenses().size)



        demonstrateFunction()

        expenseValidationDemoFunction()

        demonstrateExtensions()

        demoScopeFunctions()

        demonstrateHigherOrderFunctions()
*/
        demonstrateErrorHandling()

        demonstrateGenericSealedInterface()

    }
}
