package dev.learning.expenses



    fun String?.trimmedOrNull(): String? {
        return this?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun String?.toPositiveLongOrNull(): Long? {
        return this?.trimmedOrNull()?.toLongOrNull()?.takeIf { it > 0 }
    }

    fun String?.orUnknown(): String {
        return this?.trimmedOrNull() ?: "Unknown"
    }

val ExpenseRecord.isExpensive: Boolean
    get() = amount > 1000



fun demonstrateExtensions() {
    listOf<String?>(null ,"", " ", " Lunch ", "Lunch").forEach {
        println("trimmedOrNull: ${it} : ${it.trimmedOrNull()}")
    }

    listOf<String?>(null , "250", " 250 ", "0", "-100", "ABC").forEach {
        println("toPositiveLongOrNull: ${it} : ${it.toPositiveLongOrNull()}")
    }

    listOf<String?>(null ,"", " ", " Lunch ", "Lunch").forEach {
        println("orUnknown: ${it} : ${it.orUnknown()}")
    }


    val expenseRecord1: ExpenseRecord = ExpenseRecord(name = "expense 1000", amount = 1000)
    println(expenseRecord1.isExpensive)

    val expenseRecord2: ExpenseRecord = ExpenseRecord(name = "expense 1001", amount = 1001)
    println(expenseRecord2.isExpensive)

}