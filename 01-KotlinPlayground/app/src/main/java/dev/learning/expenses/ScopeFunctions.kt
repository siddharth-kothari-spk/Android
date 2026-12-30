package dev.learning.expenses

fun createNetflixExpense(): ExpenseRecord =

    ExpenseRecord("Netflix", 649L, true).apply {
        notes = "Monthly subscription"
        tags.add("Entertainment")
        tags.add("Streaming")
}



fun logExpense(expense: ExpenseRecord): ExpenseRecord {
    return  expense.also {
        println("Expense created: ${it.name}")
        println("Amount: ₹${it.amount}")
    }
}

fun getAnnualAmount(expense: ExpenseRecord?): Long {
   return expense.let {
        it?.yearlyExpense() ?: 0L
    }
}

fun getExpenseSummary(expense: ExpenseRecord): String {
   return expense.run {
        if (isRecurring) {
             "${name} costs ₹${amount} monthly and ₹${yearlyExpense()} annually"
        } else {
             "${name} costs ₹${amount}"
        }

    }
}


fun printExpenseDetails(expense: ExpenseRecord) {
    with(expense) {
        println(" Name: ${name} \n Amount: ₹${amount} \n Recurring: ${isRecurring} \n Annual expense: ₹${yearlyExpense()} \n Notes: ${notes} \n Tags: ${tags.joinToString(", " )}")
    }
}

fun processExpense(expense: ExpenseRecord?): Long {
   return expense?.also {
        logExpense(it)
    }?.let {
       it.yearlyExpense()
   }?: -1L
}

fun demoScopeFunctions() {
    val expense = createNetflixExpense()
    logExpense(expense)
    println(getAnnualAmount(expense))
    println(getExpenseSummary(expense))
    printExpenseDetails(expense)
    println(processExpense(expense))
}