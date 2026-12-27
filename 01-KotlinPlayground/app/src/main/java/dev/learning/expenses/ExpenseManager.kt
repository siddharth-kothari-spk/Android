package dev.learning.expenses

object ExpenseManager {
    private val expenses = mutableListOf<Expense>()

    fun addExpense(expense: Expense) {
        expenses.add(expense)
    }
    fun getExpenses(): List<Expense> {
       return expenses.toList()
    }

    fun totalExpenses(): Long {
        return expenses.sumOf { it.amount }
    }

    fun totalYearlyExpenses(): Long {
        return  expenses.sumOf { it.yearlyExpense() }
    }

    fun expensiveExpenses(): List<Expense> {
       return expenses.filter { it.isExpensive }
    }

    fun clear() {
        expenses.clear()
    }
}