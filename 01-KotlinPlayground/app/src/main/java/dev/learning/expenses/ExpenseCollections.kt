package dev.learning.expenses

fun parseValidAmounts(inputs: List<String?>): List<Long> {
    return inputs.mapNotNull {
        it.toPositiveLongOrNull()
    }
}

fun getExpensiveExpenses(
    expenses: List<ExpenseRecord>
): List<ExpenseRecord> {
    return expenses.filter { it.isExpensive }
}

fun groupByRecurrence(
    expenses: List<ExpenseRecord>
): Map<Boolean, List<ExpenseRecord>> {
   // return expenses.groupBy { it.isRecurring }
    // another way:
    return expenses.groupBy(ExpenseRecord::isRecurring)
}

fun totalExpenses(
    expenses: List<ExpenseRecord>
): Long {
    return expenses.sumOf { it.amount }
}

fun totalAnnualExpenses(
    expenses: List<ExpenseRecord>
): Long {
    return expenses.fold(0L) { acc, value ->
        acc + value.yearlyExpense()
    }
}

fun runningBudget(
    initialBudget: Long,
    expenses: List<ExpenseRecord>
): List<Long> {
    return  expenses.runningFold(initialBudget) { balance, expense ->
        balance - expense.amount
    }
}
fun demonstrateHigherOrderFunctions() {
    val inputs = listOf(
        "250", " 649 ", null, "ABC", "-100", "0", "1000"
    )
    println(parseValidAmounts(inputs = inputs))

    val expenses = listOf(
        ExpenseRecord("Lunch", 250L),
        ExpenseRecord("Netflix", 649L, true),
        ExpenseRecord("Dinner", 500L),
        ExpenseRecord("Rent", 25000L, true),
        ExpenseRecord("Coffee", 150L)
    )

    println("Expensive: ${getExpensiveExpenses(expenses)}")
    println("Recurrence: ${groupByRecurrence(expenses)}")
    println("Total expenses: ${totalExpenses(expenses)}")
    println("total Annual: ${totalAnnualExpenses(expenses)}")
    println("Running budget: ${runningBudget(30000L, expenses)}")
}

