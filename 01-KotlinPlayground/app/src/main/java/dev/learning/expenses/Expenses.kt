package dev.learning.expenses

import java.math.BigDecimal
import kotlin.text.orEmpty

fun totalRupees(amounts: List<Long>): Long = amounts.sum()

fun displayName(name: String?): String {
    return name?.trim().orEmpty().ifBlank { "Guest" }
}

fun remainingBudget(budget: Long, amounts: List<Long>): Long {
    return budget - totalRupees(amounts)
}

fun checkBigDecimal(): Unit {
    val amount = "1000.50".toBigDecimal()
    val discount = "100.25".toBigDecimal()

    val total = amount - discount
    print(BigDecimal(0.01))
    print("\n")
    print(BigDecimal("0.01"))
    print("\n")
    println(total)
    print(" test \n")
}

var name = "Siddharth"
var name2: String? = null

fun nullSafetyMethod() {
    val name4: String? = null
    val nameLength = name4?.length

    val disp = name4 ?: "empty"
    val length2 = name4?.length ?: 0
    println("length2 = $length2")

    val name5 = name4 ?: return
}

fun processUser(name: String?) {
    val validName = name
        ?: throw IllegalArgumentException("Name required")
    println(validName.uppercase())
}

fun processUser2(name: String?) {
    val validName = requireNotNull(name) {
        "Name required"
    }

    println(validName.uppercase())
    println(validName.length)
}

fun printName(name: String?) {
    if (name != null) {
        println(name.length)
        println(name.uppercase())
    }
}

fun scopeFunction() {
    val name: String? = "Kothari"

    name?.let {
        println(it.uppercase())
        println(it.length)
    }
}

fun normalizeCategory(category: String?): String {
    return category?.trim().orEmpty().uppercase().ifBlank { "UNCATEGORIZED"  }
}

fun parseExpenseAmount(input: String?): Long? {
    return input?.trim()?.toLongOrNull()?.takeIf { it > 0 }
}

fun calcRemainingBudget(budget: String? , amounts: List<Long>): Long? {
    val parsedBudget = parseExpenseAmount(budget) ?: return null

    return remainingBudget(parsedBudget, amounts)
}
