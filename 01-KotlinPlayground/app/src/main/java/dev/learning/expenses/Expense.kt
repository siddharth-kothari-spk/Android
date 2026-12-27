package dev.learning.expenses

class Expense(
    val title: String,
    val amount: Long,
    val category: String = "OTHER",
    val isRecurring: Boolean = false,
    var notes: String? = null,
) {
    init {
        require(title.isNotBlank()) {"Title should not be blank"}
        require(amount > 0) {"Amount should be positive"}
    }

    val formattedAmount: String
        get() = "₹$amount"

    val isExpensive: Boolean
        get() = amount > 1000L

    val normalizedCategory: String
        get() = normalizeCategory(category)

    val hasNotes: Boolean
        get() = !notes.isNullOrBlank()

    fun yearlyExpense(): Long {
        return if (isRecurring) amount * 12 else amount
    }

    fun printExpenseDetails() {
        println("""
        Title: ${title}
        Amount: ${formattedAmount}
        Category: ${normalizedCategory}
        Expensive: ${isExpensive}
        Yearly: ${yearlyExpense()}
        Has notes: ${hasNotes}
    """.trimIndent())
    }
}
