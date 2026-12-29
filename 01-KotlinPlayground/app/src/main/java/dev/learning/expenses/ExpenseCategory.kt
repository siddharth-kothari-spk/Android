package dev.learning.expenses

enum class ExpenseCategory(
    val id: Int,
    val displayName: String,
    val isEssential: Boolean) {
    FOOD(0, "Food & Dining", true),
    SHOPPING(5, "Shopping", false),
    ENTERTAINMENT(1, "Entertainment", false),
    TRANSPORT(2, "Transportation", true),
    UTILITIES(3, "Utilities", true),
    OTHER(4, "Others", false);


    companion object {
        fun fromId(id: Int): ExpenseCategory? =
            entries.firstOrNull { it.id == id }

        fun fromIdOrDefault(id: Int): ExpenseCategory =
            fromId(id) ?: OTHER
    }
}