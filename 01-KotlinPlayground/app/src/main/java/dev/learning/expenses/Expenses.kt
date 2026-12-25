package dev.learning.expenses

import java.math.BigDecimal

// Day 1 uses whole rupees. Each amount is an expense, not a refund.
fun totalRupees(amounts: List<Long>): Long = amounts.sum()

fun displayName(name: String?): String {
    return name?.trim().orEmpty().ifBlank { "Guest" }

    /*
    Expression	                    Purpose	Return type
    name	                        Nullable input	String?
    name?.trim()	                Remove surrounding whitespace if present	String?
    .orEmpty()	                    Convert null to empty string	String
    ".ifBlank { ""Guest"" }"	    Supply fallback for blank text	String

Expected behaviour
    Input	                    Output
    """Siddharth"""	        """Siddharth"""
    """  Siddharth  """	    """Siddharth"""
    null	                """Guest"""
    """"""	                """Guest"""
    """   """	            """Guest"""
Notice that using only name ?: "Guest" would leave empty and whitespace-only strings unchanged.
     */
}

// Your turn: implement remainingBudget(budget: Long, amounts: List<Long>): Long
// Preserve a negative result when spending exceeds the budget.

fun remainingBudget(budget: Long, amounts: List<Long>): Long {
    return budget - totalRupees(amounts)
}

fun checkBigDecimal(): Unit {
    val amount = "1000.50".toBigDecimal()
    val discount = "100.25".toBigDecimal()

    val total = amount - discount
    print(BigDecimal(0.01)) // 0.01000000000000000020816681711721685132943093776702880859375
    print("\n")
    print(BigDecimal("0.01")) // 0.01
    print("\n")
    println(total) // 900.25
    print(" test \n")
}
/*
NOTES:
Q. 4. Why are we using `Long` instead of `Double` for whole-rupee calculations?
We use `Long` instead of `Double` for whole-rupee calculations because money requires **exact arithmetic**.

- **`Long`** stores whole numbers exactly, avoiding floating-point precision errors.
- **`Double`** can introduce rounding errors, especially when calculating percentages, discounts, or taxes.
- **`Long`** provides a large range, sufficient for most financial calculations.
- **`Long`** enforces whole-rupee values, preventing accidental fractional amounts.

For example:

```kotlin
val amount = 1000L
val discount = 150L
val total = amount - discount // Exactly 850
```

If we need paise in the future, we can store amounts in paise using `Long` or use `BigDecimal` for precise decimal calculations.

**Rule of thumb:** Use `Long` for whole rupees or paise and `BigDecimal` for decimal financial calculations. Avoid `Double` for money.



 In Kotlin, `L` is a suffix that tells the compiler to treat a number as a **`Long`**.

```kotlin
val amount = 1000    // Int (32-bit)
val amount = 1000L   // Long (64-bit)
val amount = 1000.0  // Double (64-bit)
```

These two declarations are equivalent:

```kotlin
val amount = 1000L
val amount: Long = 1000
```

The `L` changes the **data type**, not the numerical value. Both represent exactly 1000.


In Kotlin, you can represent `BigDecimal` using the `java.math.BigDecimal` class.

```kotlin
import java.math.BigDecimal

val amount = BigDecimal("1000.50")
```

Or use Kotlin’s built-in extension function:

```kotlin
val amount = "1000.50".toBigDecimal()
```

### Comparison

| Data type | Representation |
|---|---|
| `Int` | `1000` |
| `Long` | `1000L` |
| `Double` | `1000.50` |
| `BigDecimal` | `"1000.50".toBigDecimal()` |

### Example calculation

```kotlin
val amount = "1000.50".toBigDecimal()
val discount = "100.25".toBigDecimal()

val total = amount - discount

println(total) // 900.25
```

**Important:** `BigDecimal` has no dedicated suffix like `L` for `Long`. Prefer creating it from a string to preserve decimal precision.

```kotlin
BigDecimal("0.1")  // Exact
BigDecimal(0.1)    // Floating-point precision error
```



 */


// Nullable safety:
    // # Nullable types
        var name = "Siddharth"
        var name2: String? = null
       // var name3: String = null // Null cannot be a value of a non-null type 'String'.


fun nullSafetyMethod() {
    // # Safe call operator - ?.
    val name4: String? = null
    val nameLength = name4?.length


    // # Elvis operator — ?:
    val disp = name4 ?: "empty"
    val length2 = name4?.length ?: 0
    println("length2 = $length2")

    // return and throw can appear on the right side of the Elvis operator.
    // behaviour similar to Swift's guard let
    val name5 = name4 ?: return
}

fun processUser(name: String?) {
    //val validName = name ?: return
    val validName = name
        ?: throw IllegalArgumentException("Name required")
    println(validName.uppercase())

    val length = name!!.length // If name is null, this crashes at runtime.

}

fun printName(name: String?) {
    if (name != null) {
        // Inside the if block, Kotlin understands that name is non-null.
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
    // The lambda runs only when name is non-null.
    //
    //it is the implicit lambda parameter, similar to $0 in Swift.
}