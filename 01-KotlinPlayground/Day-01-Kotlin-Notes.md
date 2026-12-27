# Day 1 · Kotlin for an iOS developer

**Project** — `01-KotlinPlayground`  
**Package** — `dev.learning.expenses`

These notes follow the expense calculator in `Expenses.kt`. The examples use whole rupees. Exercises 1–3 are complete. Exercise 4.1 is complete and covers companion objects, factories and singletons.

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

## 9. Session 6 — Objects and companion objects

The call `lunch.printExpenseDetails()` needs a particular expense. A factory such as `Expense.create(...)` runs before you have an expense. A manager such as `ExpenseManager` can hold several expenses. Choosing which object owns the operation determines how you call it.

| Kotlin construct | When to use it | Swift comparison |
|---|---|---|
| Instance method | Read or change one expense | Instance method |
| `object` declaration | Share a single manager within the app process | `static let shared` |
| `companion object` | Group a type’s constants and factories | `static` members |
| `object : Interface` | Implement a callback at the point of use | A small protocol-conforming helper |

The snippets below show the intended Exercise 4 design. See the review at the end for remaining changes.

### 6.1 Object declarations and singletons

```kotlin
object ExpenseManager {
    private val expenses = mutableListOf<Expense>()

    fun addExpense(expense: Expense) {
        expenses.add(expense)
    }

    fun getExpenses(): List<Expense> = expenses.toList()
    fun totalExpenses(): Long = expenses.sumOf { it.amount }
    fun clear() = expenses.clear()
}
```

Call `ExpenseManager.addExpense(lunch)` directly. Kotlin initializes the object on first access and makes initialization thread-safe. Concurrent writes to the list still need coordination.

`toList()` takes a shallow snapshot. Clearing the manager leaves the snapshot’s entries in place, but both lists reference the same expense objects. Editing `lunch.notes` is visible through either list.

**Android lifecycle** — The singleton survives Activity recreation within the same process. Repeatedly adding sample data in `onCreate()` can produce duplicates. Clear the manager before each demo. Process death discards its in-memory data. Avoid holding an Activity or View in the singleton because the singleton can outlive the screen.

### 6.2 Companion objects

A companion is an object associated with a class. You can access its members through the class name, pass the companion as a value and have it implement an interface. A class can declare one companion.

For `Expense`, the threshold and months per year are shared. The amount and recurrence flag belong to each instance. Use the companion shown in section 6.4 with these instance members.

```kotlin
val isExpensive: Boolean
    get() = amount > EXPENSIVE_THRESHOLD

fun yearlyExpense(): Long =
    if (isRecurring) amount * MONTHS_PER_YEAR else amount
```

From outside the class, use `Expense.EXPENSIVE_THRESHOLD`. Keep `printExpenseDetails()` on the instance because it reads that expense’s properties.

### 6.3 Choosing between val and const val

| Feature | `val` | `const val` |
|---|---|---|
| Initial value | Can be computed at runtime | Must be a compile-time constant |
| Type | Any type | Non-null primitive type or `String` |
| Placement | Local, instance, object or top-level | Top-level, object or companion |
| Custom getter | Allowed on properties | Unavailable |

```kotlin
const val APP_NAME = "Expense Tracker"          // Top-level constant
val startedAt = System.currentTimeMillis()     // Calculated at runtime
```

A `val` prevents reassignment. The manager’s `val expenses` still refers to a mutable list.

### 6.4 Nullable factory methods

Swift’s `init?` can fail by returning `nil`. In Kotlin, a factory can return `Expense?`. Keep the existing public constructor and its `init` checks for this exercise. The factory handles invalid form input before calling the constructor.

```kotlin
// Inside Expense
companion object {
    const val EXPENSIVE_THRESHOLD = 1_000L
    const val MONTHS_PER_YEAR = 12

    fun create(
        title: String?,
        amount: String?,
        category: String? = null,
        isRecurring: Boolean = false
    ): Expense? {
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val rupees = parseExpenseAmount(amount) ?: return null
        return Expense(
            title = cleanTitle,
            amount = rupees,
            category = category?.trim().orEmpty().ifBlank { "OTHER" },
            isRecurring = isRecurring
        )
    }
}
```

```kotlin
val coffee = Expense.create("  Coffee  ", "100")
println(coffee?.title)                     // Coffee
println(coffee?.category)                  // OTHER
println(Expense.create("Rent", "abc"))     // null
println(Expense.create("   ", "100"))      // null
```

The factory uses `"OTHER"` for a missing category to match the constructor default. The standalone `normalizeCategory()` function uses `"UNCATEGORIZED"` for blank input. A private constructor would force callers to use a factory and require changing the existing direct calls in `MainActivity`.

### 6.5 Object expressions and anonymous callbacks

```kotlin
interface ExpenseListener {
    fun onExpenseAdded(expense: Expense)
}

val listener = object : ExpenseListener {
    override fun onExpenseAdded(expense: Expense) {
        println("Added ${expense.title}")
    }
}
```

Call `listener.onExpenseAdded(lunch)` to print `Added Lunch`. Each evaluation of the object expression creates a new instance. This is useful for one-off Android callbacks, especially when several interface methods need implementations.

### 6.6 Exercise 4 checklist


- [x] Move the threshold and months per year into companion constants.
- [x] Add a nullable `Expense.create()` factory and an `ExpenseManager` singleton.
- [x] Check totals of ₹25,899 and ₹308,038 annually, then clear the manager.
- [x] Verify that missing titles, blank titles and invalid amounts return null.
- [x] Verify that the expense snapshot contains three entries, only rent is expensive and the manager is empty after clearing.

### 6.7 Exercise 4.1 verification

The debug build and four existing JUnit tests passed. Separate checks of the compiled code confirmed all seven original factory examples and the manager totals for directly constructed expenses.

| Creation path | Netflix annual cost | Explanation |
|---|---:|---|
| Direct constructor with recurrence enabled | ₹7,788 | The constructor receives true. |
| Factory with recurrence enabled | ₹7,788 | Forwarding isRecurring fixed the original ₹649 result. |

- [x] Forward `isRecurring = isRecurring` from the factory. Repeat the Netflix check through both paths.
- [x] Replace `"250L"` with `"250"` in MainActivity. The L suffix belongs to Kotlin numeric literals. In a string it is an extra character and parsing returns null. Use a valid amount when testing a bad title.
- [x] Return `expenses.toList()` from `getExpenses()` and `expenses.filter { it.isExpensive }` from `expensiveExpenses()`. Read `.size` at the call site. Save a snapshot before clearing and check that it retains three items.
- [x] Rename `totalTearlyExpenses()` to `totalYearlyExpenses()` at the declaration and call site.

All 19 separate checks passed. With factory-created expenses, the total was ₹25,899 and annual spending was ₹308,038. Only rent exceeded ₹1,000. After clearing, the manager contained zero entries and the snapshot retained three. Editing Netflix notes also changed the notes visible through the snapshot because both referenced the same object.

### Day 1 self-assessment

1. Why does a string containing `250L` fail while the Kotlin literal `250L` works?
2. Why did the manager’s annual total pass despite the factory bug?
3. What happens to a list snapshot after clearing the manager? What happens if you edit an expense’s notes?
4. Why can a private `val` hold a list that supports `add` and `clear`?
5. When can an Activity be recreated while the singleton still contains the previous expenses?
