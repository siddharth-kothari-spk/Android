package dev.learning.expenses

// Day 1 uses whole rupees. Each amount is an expense, not a refund.
fun totalRupees(amounts: List<Long>): Long = amounts.sum()

fun displayName(name: String?): String = name?.trim().orEmpty().ifBlank { "Guest" }

// Your turn: implement remainingBudget(budget: Long, amounts: List<Long>): Long
// Preserve a negative result when spending exceeds the budget.

fun remainingBudget(budget: Long, amounts: List<Long>): Long {
    return budget - totalRupees(amounts)
}


