package dev.learning.expenses


data class ExpenseRecord(
    val name: String,
    val amount: Long,
    val isRecurring: Boolean = false,
    val tags: MutableList<String> = mutableListOf(), //emptyArray<String>().toMutableList(),
) {
    var notes: String? = null

    companion object {
        const val MONTHS_YEAR = 12
    }

    init {
        require(name.isNotBlank()) {
            "Name must be non-blank."
        }

        require(amount > 0) {
            "Amount must be positive."
        }
    }

    fun yearlyExpense(): Long {
        return if (isRecurring) amount * MONTHS_YEAR else amount
    }

    fun independentCopy(): ExpenseRecord {
        val expenseCopy = this.copy(tags= this.tags.toMutableList())
        expenseCopy.notes = this.notes
        return  expenseCopy
    }
}

fun demonstrateFunction() {
    val netflix = ExpenseRecord(
        name= "netflix",
        amount = 649L,
        isRecurring = true,
        tags = mutableListOf("entertainment", "movies", "tv shows"),
    )
    //mutableListOf("entertainment", "movies", "tv shows").also { netflix.tags = it }
    netflix.notes = "netflix notes"

    val regularCopy = netflix.copy()
    val independentCopy = netflix.independentCopy()

    regularCopy.tags.add("documentaries")

    println("Original")
    println(netflix)
    println(netflix.notes)
    println("\n")
    println("Regular copy")
    println(regularCopy)
    println(regularCopy.notes)
    println("\n")
    println("Independent copy")
    println(independentCopy)
    println(independentCopy.notes)

    println(netflix == regularCopy)
    println(netflix === regularCopy)

    println(independentCopy == regularCopy)
    println(independentCopy === regularCopy)

    println(netflix == independentCopy)
    println(netflix === independentCopy)


   val (name, amount) = netflix
   println("name: $name, amount: $amount")
}