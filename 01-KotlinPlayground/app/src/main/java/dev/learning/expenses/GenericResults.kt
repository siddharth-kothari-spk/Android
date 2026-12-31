package dev.learning.expenses

sealed interface AppResult<out T> {
    data class Success<T> (val data: T): AppResult<T>
    data class Failure(val message: String): AppResult<Nothing>
    data object Loading: AppResult<Nothing>
}

fun <T> successOrNull(result: AppResult<T>): T? {
      return  when(result) {
          is AppResult.Success -> result.data
          is AppResult.Failure -> null
          AppResult.Loading -> null
        }
}



fun demonstrateGenericSealedInterface() {
    val success: AppResult<String> =
        AppResult.Success("Android")

    println(successOrNull(success)) // Android

    val success2: AppResult<ExpenseRecord> = AppResult.Success(ExpenseRecord(name = "Coffee", amount = 259L))
    println(successOrNull(success2))

    val failure: AppResult<Long> = AppResult.Failure(message = "Invalid Long")
    println(successOrNull(failure))

    val loading: AppResult<ExpenseRecord> = AppResult.Loading
    println(successOrNull(loading))


}
fun parseExpenseAmountSafely(
    input: String?
): Result<Long> {
   return runCatching {

       val trimmedAmount = requireNotNull(
           input.trimmedOrNull()
       ) {
           "Amount is required"
       }

       val parsedAmount = trimmedAmount.toLong()

       require(parsedAmount > 0) {
           "Amount must be positive"
       }

       parsedAmount

    }
}


fun processAmount(input: String?): Long {
    val result = parseExpenseAmountSafely(input)
        .onSuccess { println("Amount: ${it}") }
        .onFailure { println("Failure: ${it.message}") }
        .getOrElse { 0L }

    return result
}

fun demonstrateErrorHandling() {
    println(processAmount(""))
    println(processAmount(" "))
    println(processAmount("100"))
    println(processAmount("-100"))
    println(processAmount("100.9"))
    println(processAmount("ABS"))
    println(processAmount("0"))
    println(processAmount("100 "))
    println(processAmount(input = null))
}