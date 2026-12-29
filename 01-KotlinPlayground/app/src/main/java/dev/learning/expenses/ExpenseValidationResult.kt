package dev.learning.expenses

import dev.learning.expenses.ExpenseValidationResult.InvalidAmount
import dev.learning.expenses.ExpenseValidationResult.MissingAmount
import dev.learning.expenses.ExpenseValidationResult.MissingName
import dev.learning.expenses.ExpenseValidationResult.NonPositiveAmount
import dev.learning.expenses.ExpenseValidationResult.Success

sealed interface ExpenseValidationResult {

    data class Success (
        val expense: ExpenseRecord
    ): ExpenseValidationResult

    data object MissingName: ExpenseValidationResult

    data object  MissingAmount: ExpenseValidationResult

    data class InvalidAmount (
        val input: String
    ): ExpenseValidationResult

    data class NonPositiveAmount (
        val amount: Long
    ): ExpenseValidationResult



}


fun validateExpense(
    name: String?,
    amount: String?
): ExpenseValidationResult {

    val parsedName =  name?.trim()?.takeIf { it.isNotEmpty() } ?: return MissingName

    val trimmedAmount = amount?.trim()?.takeIf { it.isNotEmpty() } ?: return MissingAmount

    val parsedAmount = trimmedAmount.toLongOrNull() ?: return InvalidAmount(trimmedAmount)
    
    if (parsedAmount <= 0) {
        return NonPositiveAmount(parsedAmount)
    }

    return Success(ExpenseRecord(parsedName, parsedAmount))
}


fun describeValidationResult(
    result: ExpenseValidationResult
): String {
  return when (result) {
      is Success -> "Expense created: ${result.expense.name}, ${result.expense.amount}"
      MissingName -> "Expense name is required"
      MissingAmount -> "Amount is required"
      is InvalidAmount -> "Invalid amount: ${result.input}"
      is NonPositiveAmount -> "Amount must be positive: ${result.amount}"
  }
}


fun expenseValidationDemoFunction() {
    val missingNameValidation = validateExpense(name = null,amount = "250")
    println(describeValidationResult(missingNameValidation))

    val missingAmountValidation = validateExpense(name = "XYZ",amount = null)
    println(describeValidationResult(missingAmountValidation))

    val missingAmountValidation2 = validateExpense(name = "XYZ",amount = "  ")
    println(describeValidationResult(missingAmountValidation2))

    val invalidAmountValidation = validateExpense(name = "XYZ",amount = "XYZ")
    println(describeValidationResult(invalidAmountValidation))

    val invalidAmountValidation2 = validateExpense(name = "XYZ",amount = "125.0")
    println(describeValidationResult(invalidAmountValidation2))

    val nonPositiveAmountValidation = validateExpense(name = "XYZ",amount = "-250")
    println(describeValidationResult(nonPositiveAmountValidation))

    val successValidation = validateExpense(name = "XYZ",amount = "250")
    println(describeValidationResult(successValidation))
}