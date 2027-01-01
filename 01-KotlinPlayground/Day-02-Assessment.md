# Day 2 · Kotlin oral assessment

**Final score — 70.9/100** · Day 1 was 77/100. The difference is 6.1 points across different topics.

| Question | Topic | Marks out of 10 |
|---|---|---:|
| 1 | References and copying | 6 |
| 2 | Nullable extensions | 5 |
| 3 | Enums and sealed types | 10 |
| 4 | Scope functions | 4.4 |
| 5 | Collections, after revision | 10 |
| 6 | Generic variance | 3 |
| 7 | Error handling | 9.5 |
| 8 | JUnit isolation | 9 |
| 9 | Android SDK levels | 7.5 |
| 10 | Production code review | 6.5 |

Review variance and scope functions first. Then revisit safe calls, shallow copies and target SDK behaviour. The 44 passing permanent tests are a separate practical result.

## 1. Data classes and reference semantics — 6/10

Predict the six outputs and explain which references are shared.

```kotlin
data class Employee(val name: String, val skills: MutableList<String>) {
    var experience: Int = 0
}

val a = Employee("Siddharth", mutableListOf("Swift"))
a.experience = 15
val b = a.copy()
val c = a.copy(skills = a.skills.toMutableList())
b.skills.add("Kotlin")
c.skills.add("Android")

println(a.skills)              // [Swift, Kotlin]
println(b.skills)              // [Swift, Kotlin]
println(c.skills)              // [Swift, Android]
println(b.experience)          // 0
println(a == b)                // true
println(a.skills === c.skills) // false
```

Four correct predictions earned 4/6. Explaining why a and b share the original skills list earned 2/4 for reasoning. The two missed predictions were 15 for b.experience and true for a.skills === c.skills.

Each copy creates a new Employee. The body initializer resets experience to 0. Generated equality checks name and skills only, so a and b remain equal. The explicit toMutableList() gives c a second list. Its Android entry never appears in the first list.

## 2. Nullable extensions and safe calls — 5/10

Predict each value and inferred type. Explain which calls enter the extension.

```kotlin
fun String?.displayName(): String =
    this?.trim()?.takeIf { it.isNotEmpty() } ?: "Guest"

val a: String? = null
val b: String? = "   "
val c: String? = " Android "
val r1 = a.displayName()              // String, "Guest"
val r2 = a?.displayName()             // String?, null
val r3 = b?.displayName()             // String?, "Guest"
val r4 = c.displayName()              // String, "Android"
val r5 = a?.displayName() ?: "Unknown" // String, "Unknown"
```

Outputs earned 2/5 (r3 and r4). Types earned 2/2.5 (r1 through r4). Identifying direct versus safe calls earned 1/2.5 for reasoning. The predicted outputs for r1, r2 and r5 were null, Guest and Guest. The predicted type for r5 was String?.

A direct call enters the extension with this equal to null, so its inner fallback runs. The safe call on a skips the entire extension. Only r5 supplies an outer fallback, which guarantees a non-null String.

## 3. Enums and sealed interfaces — 10/10

Two marks each for choosing the models, explaining Pending, writing the exhaustive when, predicting the effect of Refunded and identifying the Swift equivalent.

PaymentMethod has fixed choices. PaymentResult carries different data for each outcome, like a Swift enum with associated values. Pending has no payload and can use a singleton. Adding Refunded would make the expression fail compilation until handled.

```kotlin
enum class PaymentMethod { CASH, CARD, UPI }

sealed interface PaymentResult {
    data class Success(val transactionId: String) : PaymentResult
    data class Failure(val reason: String) : PaymentResult
    data object Pending : PaymentResult
}

fun describePayment(result: PaymentResult): String = when (result) {
    is PaymentResult.Success -> "Payment successful: ${result.transactionId}"
    is PaymentResult.Failure -> "Payment failed: ${result.reason}"
    PaymentResult.Pending -> "Payment pending"
}
```

The submitted short names work when the nested declarations are in scope, as with explicit imports. The qualified version above can stand alone.

## 4. Scope functions — 4.4/10

Predict seven outputs and infer the five variable types.

```kotlin
data class Account(val name: String, var balance: Long)
val account = Account("Siddharth", 1000L)
val a = account.apply { balance += 500 }
val b = account.also { it.balance -= 200 }
val c = account.run { balance * 2 }
val d = account.let { it.balance + 100 }
val e = with(account) {
    balance -= 300
    balance
}
println(a.balance)       // 1000
println(b.balance)       // 1000
println(c)               // 2600
println(d)               // 1400
println(e)               // 1000
println(account.balance) // 1000
println(a === b)         // true
```

The predictions were 2400, 2400, 2600, 2700, the account object, 2700 and true. The third and seventh were correct (2/7). Four of five types were correct (2.4/3). Both a and b are Account references. The other three are Long, including e because with returns its final expression.

The balance changes only on assignment. It goes from 1000 to 1500 to 1300 and finally 1000. Multiplication in run and addition in let produce independent numbers. Neither writes back to the account.

## 5. Collections — 10/10 after revision

Predict each value and type, then explain which values mapNotNull drops and why runningFold has an extra entry.

```kotlin
val inputs = listOf("100", "200", null, "ABC", "-50", "0", " 300 ")
val a = inputs.map { it?.trim()?.toLongOrNull() }
val b = inputs.mapNotNull { it?.trim()?.toLongOrNull() }
val c = b.filter { it > 0 }
val d = c.sumOf { it }
val e = c.runningFold(1000L) { balance, amount -> balance - amount }
```

| Variable | Type | Value |
|---|---|---|
| a | List<Long?> | [100, 200, null, null, -50, 0, 300] |
| b | List<Long> | [100, 200, -50, 0, 300] |
| c | List<Long> | [100, 200, 300] |
| d | Long | 600 |
| e | List<Long> | [1000, 900, 700, 400] |

Revised predictions 5/5, types 3/3, reasoning 2/2. Both transformations parse -50 and 0 successfully. Only the positive filter removes them. The opening balance comes before three deductions, so the running list has four entries. Its last element is 400.

## 6. Generics and variance — 3/10

Predict which assignments compile and explain out, in and the mutable property restriction. The submitted answers were yes, no, yes, yes, no. Only A was correct (1/5).

```kotlin
open class Vehicle
class Car : Vehicle()
class Bike : Vehicle()
interface Producer<out T> { fun produce(): T }
interface Consumer<in T> { fun consume(value: T) }
class Container<T>(var value: T)

fun checkTypes(p: Producer<Car>, all: Consumer<Vehicle>,
               cars: Consumer<Car>, box: Container<Car>) {
    val a: Producer<Vehicle> = p // OK
    val b: Consumer<Car> = all   // OK
    // val c: Consumer<Vehicle> = cars // Cannot consume a Bike
    // val d: Container<Vehicle> = box // Would permit storing a Bike
    val e: Producer<Any> = p     // OK
}
```

Concepts 2/5. Covariance 0.5/1.5 for identifying output. It preserves the subtype direction. Contravariance 0/1.5. It reverses the direction because accepting any Vehicle includes accepting every Car. Mutable property 1.5/2 for spotting the Car-to-Bike hazard. Replacing a Car with a Bike is legal in an ordinary Container<Vehicle>. The danger arises if a Container<Car> and a wider writable reference point to the same box.

## 7. Error handling — 9.5/10

Predict the outputs, identify the stored exceptions, trace whitespace-only input and explain when a sealed result helps.

```kotlin
fun calculate(amount: String?): Result<Long> = runCatching {
    val input = requireNotNull(amount?.trim()) { "Missing amount" }
    val value = input.toLong()
    require(value > 0) { "Invalid amount" }
    value * 2
}
val a = calculate("250")
val b = calculate(null)
val c = calculate("ABC")
val d = calculate("-100")
println(a.getOrNull())                   // 500
println(b.getOrDefault(100L))            // 100
println(c.isFailure)                     // true
println(d.exceptionOrNull()?.message)    // Invalid amount
println(a.exceptionOrNull())             // null
println(c.getOrElse { -1L })             // -1
```

Outputs 6/6. Exception types 1/1.5. The spoken answers for b and c were credited as IllegalArgumentException and NumberFormatException. For d, "Invalid amount" is the message of IllegalArgumentException. Both requireNotNull and require throw that class when their conditions fail. Whitespace 1/1. Trimming yields a non-null empty string so toLong throws NumberFormatException. Design 1.5/1.5. A sealed UI state lets the caller exhaustively distinguish loading, success and domain-specific failures.

## 8. JUnit and test isolation — 9/10

Trace three tests sharing a singleton. A adds Apple and expects size 1. B adds Banana and expects size 1. C saves a snapshot, clears the manager and expects the snapshot to be empty.

Execution 5/5. A passes. B observes two items and fails. C still sees two in the snapshot and fails. With a fresh empty manager each passes, but C then checks an already empty snapshot. Lifecycle and assertions 3/3. Clear the manager in @Before and @After inside the test class. assertEquals checks equality and assertSame checks identity.

Encapsulation 1/2. Both getters expose a read-only List<String>. Only the snapshot preserves membership when the manager clears its backing list.

```kotlin
val items = mutableListOf("Apple", "Banana")
val live: List<String> = items
val snapshot: List<String> = items.toList()
items.clear()
println(live.size)     // 0
println(snapshot.size) // 2
```

A stronger C adds Apple, saves the snapshot and clears the manager. Assert that a fresh lookup is empty and that the snapshot still contains Apple.

## 9. Android build configuration — 7.5/10

Explain compileSdk 36, minSdk 26 and targetSdk 35. Assess installation on API 25 and 34 and use of a new API 36 feature on API 30.

- compileSdk 1.5/2. The build uses the API 36 SDK to compile code. The running device has its own API level.
- minSdk 2/2. API 26 is the installation floor, like the iOS deployment target.
- targetSdk 0/2. Targeting 35 selects applicable platform compatibility behaviour. It sets no upper device limit.
- Scenarios 4/4. API 25 is below the minimum. API 34 meets it. Code can reference API 36. Guard that call and take the fallback on API 30.

```kotlin
if (android.os.Build.VERSION.SDK_INT >= 36) {
    // Use the API 36 feature.
} else {
    // Use the older-device fallback.
}
```

References — [Android SDK levels](https://developer.android.com/guide/topics/manifest/uses-sdk-element) and [compilation SDK](https://developer.android.com/build/jdks).

## 10. Production code review — 6.5/10

Review a repository that force-unwraps nullable inputs, exposes a mutable list, doubles an amount inside apply and computes totals through map and sum. Identify five issues and recommend fixes.

| Review area | Credit | Feedback |
|---|---:|---|
| Missing input | 2/2 | Correctly flagged both forced unwraps. Reject missing values without adding an expense. |
| Snapshot | 2/2 | Correctly identified that deleting entries would affect a live list. An empty list already gives a valid snapshot. |
| Update | 2/2 | Correctly identified the discarded multiplication. Assign the result or return a copy. |
| Total | 0.5/2 | The zero seed and addition were useful. runningFold returns a list of intermediate totals. Use fold or sumOf for one Long. |
| Input validity | 0/2 | Also check blank names, malformed amounts, overflow during parsing and nonpositive amounts. |

### Worked example

This standalone example uses the exercise model, separate from the playground’s existing Expense. It assumes the repository owns its records and that updates should replace a stored entry.

```kotlin
data class ReviewedExpense(val name: String, val amount: Long)

class ReviewedRepository {
    private val items = mutableListOf<ReviewedExpense>()

    fun addExpense(name: String?, amount: String?): Boolean {
        val title = name?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val value = amount?.trim()?.toLongOrNull()?.takeIf { it > 0 } ?: return false
        items.add(ReviewedExpense(title, value))
        return true
    }

    fun getExpenses(): List<ReviewedExpense> = items.toList()

    fun doubleAt(index: Int): Boolean {
        val old = items.getOrNull(index) ?: return false
        if (old.amount > Long.MAX_VALUE / 2) return false
        items[index] = old.copy(amount = old.amount * 2)
        return true
    }

    fun total(): Long = items.sumOf { it.amount }
}
```

The original map followed by sum produces the right total but constructs an intermediate list. For ₹100 and ₹250, sumOf gives 350L and runningFold starting at zero gives [0, 100, 350]. For the original mutable model, keep the backing list private. A list snapshot still shares its elements. If retaining tags, avoid sharing externally mutable tag lists. For user-facing errors, return the existing sealed validation result to explain a rejection.
