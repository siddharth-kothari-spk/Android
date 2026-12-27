package dev.learning.expenses

class Expense(
    val title: String,
    val amount: Long,
    val category: String = "OTHER",
    val isRecurring: Boolean = false,
    var notes: String? = null,
) {
    companion object {
        const val EXPENSIVE_THRESHOLD = 1000L
        const val MONTHS_PER_YEAR = 12

        fun create(
            title: String?,
            amount: String?,
            category: String? = null,
            isRecurring: Boolean = false
        ): Expense? {
            if (title.isNullOrBlank()) return null

            return Expense(
                title = title.trim(),
                amount = parseExpenseAmount(amount) ?: return null,
                category = category?.trim().orEmpty().uppercase().ifBlank { "OTHER" },
                isRecurring = isRecurring
            )
        }
    }
    init {
        require(title.isNotBlank()) {"Title should not be blank"}
        require(amount > 0) {"Amount should be positive"}
    }

    val formattedAmount: String
        get() = "₹$amount"

    val isExpensive: Boolean
        get() = amount > EXPENSIVE_THRESHOLD

    val normalizedCategory: String
        get() = normalizeCategory(category)

    val hasNotes: Boolean
        get() = !notes.isNullOrBlank()

    fun yearlyExpense(): Long {
        return if (isRecurring) amount * MONTHS_PER_YEAR else amount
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
