# Day 1 · Kotlin for an iOS developer

**Project** — `01-KotlinPlayground`  
**Package** — `dev.learning.expenses`

These notes follow the expense calculator in `Expenses.kt`. The examples use whole rupees. Exercises 1–3 are complete. Exercise 4 covers companion objects, factories and singletons.

## 1. Find your way around Android Studio

In **Android** view, expand **app → kotlin+java → dev.learning.expenses**. The package labelled **(test)** contains local unit tests. Switch the dropdown to **Project** to see the directory structure.

| File | What to look for |
|---|---|
| `settings.gradle.kts` | Project name, repositories and included modules |
| `build.gradle.kts` | Project-level plugin configuration |
| `app/build.gradle.kts` | Application ID, SDK levels, versions and dependencies |
| `app/src/main/AndroidManifest.xml` | Launcher activity and app declarations |
| `MainActivity.kt` | `onCreate()` calls the calculator and displays results |
| `Expenses.kt` | Kotlin functions for parsing, validation and totals |
| `Expense.kt` | Expense model, computed properties and annual cost |
| `ExpensesTest.kt` | Local JUnit tests |

`minSdk` is closest to the iOS deployment target. `compileSdk` determines which SDK APIs you can compile against. `targetSdk` declares the Android API level whose behaviour the app targets.

Run these from the playground root in Android Studio’s terminal.

```bash
cd /Users/siddharthkothari/Documents/Projects/Android/01-KotlinPlayground
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The Gradle wrapper uses the project’s configured Gradle version. A successful build checks compilation. A passing test checks only the behaviours it asserts.

## 2. Swift to Kotlin quick reference

| Swift | Kotlin |
|---|---|
| `let`, `var` | `val`, `var` |
| `Int64`, `Bool`, `Void` | `Long`, `Boolean`, `Unit` |
| `[Int64]` | `List<Long>` |
| `String?`, `nil` | `String?`, `null` |
| `name?.count` | `name?.length` |
| `name ?? "Guest"` | `name ?: "Guest"` |
| `guard let x = value else { return nil }` | `val x = value ?: return null` |
| `name!` | `name!!` |
| `print("Hello")` | `println("Hello")` |
| `self` | `this` |

### A read-only reference can point to mutable data

```kotlin
val amounts = mutableListOf(120L, 80L)
amounts.add(250L)              // Allowed
// amounts = mutableListOf()   // Cannot reassign a val
```

`List` exposes read-only operations. Another reference to the same underlying mutable list may still change its contents.

### Functions and string templates

```kotlin
fun totalRupees(amounts: List<Long>): Long = amounts.sum()

fun remainingBudget(budget: Long, amounts: List<Long>): Long =
    budget - totalRupees(amounts)

val amounts = listOf(120L, 80L, 250L)
val total = totalRupees(amounts)
println("Total ₹$total, remaining ₹${remainingBudget(1000L, amounts)}")
```

Use `$name` for a simple variable and `${expression}` for a calculation. A negative remaining balance means spending exceeded the budget. An empty list sums to zero.

## 3. Representing money

```kotlin
val a = 1000           // Int
val b = 1000L          // Long
val c: Long = 1000     // Long inferred from the declared type
val d = 1000.0         // Double
```

The `L` suffix selects a type without changing the value. Store whole rupees or paise in a `Long` when the unit is fixed. Integer arithmetic is exact within range. Watch for overflow in totals and multiplication.

**Division check** — `751L / 2` gives `375` because integer division truncates toward zero. `751L / 2.0` gives `375.5`. For money, decide how to handle fractional units explicitly.

### Why the decimal constructor matters

```kotlin
import java.math.BigDecimal

val amount = "1000.50".toBigDecimal()
val discount = "100.25".toBigDecimal()
println(amount - discount)       // 900.25
println(BigDecimal("0.01"))      // 0.01
println(BigDecimal(0.01))        // 0.0100000000000000002081668...
```

The last line starts from a binary floating-point approximation. The string constructor preserves the decimal input. Kotlin has no dedicated `BigDecimal` suffix. `java.math.BigDecimal` is a JVM API, a consideration if moving this code to KMP common code.

## 4. Null safety and display names

```kotlin
fun displayName(name: String?): String =
    name?.trim().orEmpty().ifBlank { "Guest" }
```

| Expression | Result type | What happens |
|---|---|---|
| `name` | `String?` | The caller may pass null |
| `name?.trim()` | `String?` | Trim surrounding whitespace when present |
| `.orEmpty()` | `String` | Replace null with an empty string |
| `.ifBlank { "Guest" }` | `String` | Supply a fallback for empty or whitespace-only text |

`"  Siddharth  "` becomes `"Siddharth"`. Null, `""` and `"   "` all become `"Guest"`. Using only `name ?: "Guest"` would preserve blank strings.

### Safe calls, Elvis and smart casts

```kotlin
fun inspectName(name: String?) {
    val optionalLength = name?.length       // Int?
    val length = optionalLength ?: 0        // Int
    println("length = $length")
    val validName = name ?: return
    println(validName.uppercase())
    println(name.length)                    // Smart cast after the early return
}
```

A stable value can be smart-cast after a null check. Avoid `!!` when the compiler can establish the value is non-null. A failed `!!` assertion throws a null pointer exception.

`name?.let { println(it.uppercase()) }` runs only for a non-null name. `it` is the implicit single lambda parameter, similar to Swift’s `$0`. The lambda’s last expression supplies its result.

## 5. Expense validation

### Normalize a category

```kotlin
fun normalizeCategory(category: String?): String =
    category?.trim().orEmpty().uppercase().ifBlank { "UNCATEGORIZED" }
```

`"  Travel  "` becomes `"TRAVEL"`. Null and blank categories share the fallback.

### Parse first, then enforce the business rule

```kotlin
fun parseExpenseAmount(input: String?): Long? =
    input?.trim()?.toLongOrNull()?.takeIf { it > 0 }
```

`toLongOrNull()` accepts zero and negative integers. `takeIf` keeps only positive values. Safe calls propagate null, so this chain needs no `orEmpty()`.

| Input | Result | Reason |
|---|---|---|
| `" 250 "`, `"00100"` | `250L`, `100L` | Whitespace and leading zeroes are accepted |
| `null`, `"   "`, `"abc"`, `"10.50"` | `null` | Missing or invalid integer |
| `"-100"`, `"0"`, `"000"` | `null` | Fails the positive-value rule |
| `"9223372036854775807"` | `Long.MAX_VALUE` | Largest signed 64-bit integer |
| `"9223372036854775808"` | `null` | Outside the supported range |

| Expression | Result |
|---|---|
| `100.takeIf { it > 0 }` | `100` |
| `(-100).takeIf { it > 0 }` | `null` |
| `100.takeUnless { it > 0 }` | `null` |
| `(-100).takeUnless { it > 0 }` | `-100` |

### Unwrap the parsed value

```kotlin
fun calcRemainingBudget(budget: String?, amounts: List<Long>): Long? {
    val parsedBudget = parseExpenseAmount(budget) ?: return null
    return remainingBudget(parsedBudget, amounts)
}
```

The first attempt unwrapped the input string. A present string can still fail parsing. Put the early return on the parser’s result so `remainingBudget` receives a `Long`.

- `calcRemainingBudget("100", listOf(200L, 300L))` returns `-400L`. A valid budget can be overspent.
- `calcRemainingBudget("-100", listOf(50L))` returns `null`. The starting budget is invalid.

### When to throw

For expected invalid user input, return null or a validation result. For a violated programming contract, choose the helper that describes the failure.

| Helper | Failure |
|---|---|
| `require(condition)`, `requireNotNull(value)` | `IllegalArgumentException` |
| `check(condition)`, `checkNotNull(value)`, `error(message)` | `IllegalStateException` |

```kotlin
fun processUser(name: String?) {
    val validName = requireNotNull(name) { "Name required" }
    println(validName.uppercase())
    println(validName.length)
}
```

## 6. Debugging a missing log line

In the playground, `print("\n")` followed by `print("length2 = $length2")` emitted the blank line while the message stayed buffered. End the message with a newline.

```kotlin
println("length2 = $length2")
```

In Logcat, filter by `tag:System.out`. For Android-specific code, `Log.d("NullSafety", "length2 = $length2")` uses `android.util.Log` and can be found with `tag:NullSafety`. Check that the function call is uncommented in `onCreate()` and rerun the app.

## 7. Classes and initialization

### Primary constructor parameters and properties

In Swift, you typically declare stored properties and assign them in `init`. Kotlin lets you declare them directly in the primary constructor.

| Declaration | Available to the caller |
|---|---|
| `title: String` | Input for initialization only. No `expense.title` property is created. |
| `val title: String` | Read-only property |
| `var title: String` | Readable and writable property by default |

```kotlin
class Receipt(rawTitle: String, val amount: Long) {
    val title = rawTitle.trim()
}

val receipt = Receipt("  Lunch  ", 250L)
println(receipt.title)   // Lunch
println(receipt.amount)  // 250
// receipt.rawTitle would fail to compile
```

### Default arguments, validation and computed properties

```kotlin
class Expense(
    val title: String,
    val amount: Long,
    val category: String = "OTHER",
    val isRecurring: Boolean = false
) {
    init {
        require(title.isNotBlank()) { "Title cannot be blank" }
        require(amount > 0) { "Amount must be positive" }
    }

    val formattedAmount: String
        get() = "₹$amount"

    val isExpensive: Boolean
        get() = amount > 1000L
}
```

Property initializers and `init` blocks run in declaration order. Calling `Expense("Lunch", -250L)` throws `IllegalArgumentException` during construction. Validate user input before creating the object.

```kotlin
val lunch = Expense("Lunch", 250L)
val netflix = Expense("Netflix", 649L, "Entertainment", isRecurring = true)
val rent = Expense(title = "Rent", amount = 25_000L, isRecurring = true)
println(rent.category)        // OTHER
println(rent.formattedAmount) // ₹25000
println(rent.isExpensive)     // true
```

Naming `isRecurring` lets you skip `category` and keep its default. Exactly ₹1,000 gives `false` because the comparison is strict.

### Secondary constructors

```kotlin
class CategorizedExpense(val title: String, val amount: Long, val category: String) {
    constructor(title: String, amount: Long) : this(title, amount, "OTHER")
}
```

Both `CategorizedExpense("Lunch", 250L)` and `CategorizedExpense("Lunch", 250L, "Food")` work. The two-argument constructor delegates to the primary constructor through `this(...)`. A default parameter is simpler here. A secondary constructor is useful when the inputs differ in shape or need conversion.

### Stored values and computed getters

```kotlin
class Price(var amount: Long) {
    val doubleAmount = amount * 2
    val computedDoubleAmount: Long
        get() = amount * 2
}

val price = Price(100L)
price.amount = 200L
println(price.doubleAmount)         // 200
println(price.computedDoubleAmount) // 400
```

The initializer captures the original calculation. The getter runs on every read. For Exercise 3, use a getter for `hasNotes` so it reflects edits to `notes`.

### Setter visibility and backing fields

```kotlin
class Wallet(val owner: String, initialBalance: Long = 0L) {
    init {
        require(initialBalance >= 0) { "Invalid starting balance" }
    }

    var balance = initialBalance
        private set

    val formattedBalance: String
        get() = "₹$balance"

    fun spend(amount: Long) {
        require(amount > 0)
        balance -= amount
    }
}
```

### Validating a write

The wallet above restricts who can update the balance. A custom setter can also validate each assignment.

```kotlin
class PrepaidWallet {
    var balance: Long = 0L
        set(value) {
            require(value >= 0L) { "Balance cannot be negative" }
            field = value
        }
}
```

`field` refers to the stored value. Writing `balance = value` inside the setter would call the same setter recursively and eventually overflow the stack. The initial property assignment bypasses the setter, so validate constructor inputs separately.

### Inheritance and overriding

```kotlin
open class BaseExpense(val amount: Long) {
    open fun description(): String = "General expense"
}

class TravelExpense(amount: Long, val destination: String) : BaseExpense(amount) {
    override fun description(): String = "Travel expense to $destination"
}
```

An ordinary Kotlin class is final by default. `open` on the class permits subclasses. A concrete method also needs `open` to allow an override. The subclass passes `amount` to the parent constructor and inherits the parent’s property. Abstract classes allow inheritance and sealed classes restrict direct subclasses.

### Reference semantics

```kotlin
val first = Price(100L)
val second = first
second.amount = 500L
println(first.amount)     // 500
println(first === second) // true
```

As with a Swift class, both variables refer to one instance. `val` keeps the reference fixed while `var amount` remains writable. Use `===` to test identity and `==` to test equality.

## 8. Exercise 3 — Working with the Expense model

### Empty, blank and nullable strings

| Kotlin call | Returns |
|---|---|
| `text.isEmpty()` | True for a string with zero characters |
| `text.isBlank()` | True for an empty string or whitespace alone |
| `text.isNullOrEmpty()` | True for null or an empty string |
| `text.isNullOrBlank()` | True for null, an empty string or whitespace alone |
| `text.orEmpty()` | The original string, or `""` for null |

For `"   "`, `isNullOrEmpty()` returns false and `isNullOrBlank()` returns true. The latter fits notes because spaces alone carry no information.

```kotlin
val hasNotes: Boolean
    get() = !notes.isNullOrBlank()
```

`isNullOrBlank()` is an extension on a nullable receiver (`CharSequence?`), so it accepts `null` directly. The earlier `notes?.trim()?.isNotEmpty() ?: false` produces the same result. The getter reflects every edit to `notes`.

### Annual cost and instance methods

```kotlin
fun yearlyExpense(): Long {
    return if (isRecurring) amount * 12 else amount
}
```

Kotlin uses `Boolean` and requires parentheses around the `if` condition. Both branches produce a value, so one `return` is enough.

| Expense | Amount | Recurring | Annual cost |
|---|---:|---|---:|
| Lunch | ₹250 | No | ₹250 |
| Netflix | ₹649 | Yes | ₹7,788 |
| Rent | ₹25,000 | Yes | ₹300,000 |

`printExpenseDetails()` reads the current instance’s properties. In `MainActivity.kt`, `it` is the current expense, like Swift’s `$0`.

```kotlin
listOf(lunch, netflix, rent).forEach { it.printExpenseDetails() }
```

`Expense.printExpenseDetails(it)` failed because the function belongs to an instance. A companion method could support that syntax. The equivalent method reference for the current implementation is `Expense::printExpenseDetails`.

### Progress


**Verified so far** — Exercise 1 passed five budget checks. Exercise 2.1 passed 23 checks. Exercise 3 passed 25 checks. Those were separate from the four JUnit tests in the project.

### Exercise 3 checklist

- [x] Create `Expense.kt` in `dev.learning.expenses` using a regular class.
- [x] Add read-only `title` and `amount`, default `category` to `"OTHER"`, default `isRecurring` to false and make `notes` a mutable nullable string.
- [x] Reject blank titles and nonpositive amounts in `init`.
- [x] Compute `formattedAmount`, `isExpensive` above ₹1,000, `normalizedCategory` and `hasNotes`.
- [x] Verify that editing `notes` changes `hasNotes`, including whitespace-only notes.
- [x] Implement `yearlyExpense()` for monthly recurring and one-time expenses.
- [x] Check yearly amounts for lunch (₹250 once), Netflix (₹649 monthly) and rent (₹25,000 monthly). Expect ₹250, ₹7,788 and ₹300,000 respectively.
- [ ] On Day 2, move the validation and budget edge cases into permanent JUnit tests.


## 9. Next practice session

- [ ] Move the threshold and months per year into companion constants.
- [ ] Add a nullable `Expense.create()` factory and an `ExpenseManager` singleton.
- [ ] Check totals of ₹25,899 and ₹308,038 annually, then clear the manager.
