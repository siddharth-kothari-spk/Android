# Day 1 assessment — Kotlin and Android fundamentals

**Siddharth Kothari · 77/100**

The scores reflect the original oral assessment. The answers below are worked solutions for revision. Each question is independent. Try predicting the output before opening the answer.

| Question | Topic | Score |
|---|---|---:|
| 1 | Mutability | 9/10 |
| 2 | Null safety | 6/10 |
| 3 | Early returns and type inference | 9/10 |
| 4 | Classes and computed properties | 9/10 |
| 5 | Objects and companion objects | 8/10 |
| 6 | Reference semantics | 5/10 |
| 7 | Equality and identity | 7/10 |
| 8 | Android build configuration | 7/10 |
| 9 | Collections and higher-order functions | 8/10 |
| 10 | Practical code review | 9/10 |
| | **Total** | **77/100** |

**Start your revision with questions 6 and 2.** Draw the two lists and the objects they share, then trace the difference between a null string and an empty string. Revisit questions 7 and 8 next.

## 1. Mutability

```kotlin
val expenses = mutableListOf(100L, 200L)
expenses.add(300L)
expenses[0] = 500L
expenses = mutableListOf(400L, 500L)
```

Which lines compile? What changes if you use `listOf()`? What is the closest Swift equivalent?

<details>
<summary>Answer — distinguish the reference from the collection</summary>

Lines 1–3 compile. With line 4 removed, the list ends up as `[500, 200, 300]`. Line 4 attempts to reassign a `val`.

| Declaration | Edit elements through this variable | Reassign variable |
|---|---|---|
| `val` with `listOf` | No | No |
| `var` with `listOf` | No | Yes |
| `val` with `mutableListOf` | Yes | No |
| `var` with `mutableListOf` | Yes | Yes |

A Kotlin `List` exposes read-only operations. Another reference may still mutate its backing collection. In Swift, a `let` reference to an `NSMutableArray` is a close analogy to `val` with `mutableListOf`. A Swift `Array` bound to `let` disallows element changes.

</details>

## 2. Null safety

```kotlin
fun getUserName(name: String?): String =
    name?.trim()?.uppercase() ?: "Guest"
```

Predict the results for `"Siddharth"`, `"  Siddharth  "`, `null`, `""` and `"   "`. Explain `?.` and `?:`. How would you return `"Guest"` for all missing or blank names? What risk does `!!` introduce?

<details>
<summary>Answer — trace the value after trimming</summary>

The results in order are `"SIDDHARTH"`, `"SIDDHARTH"`, `"Guest"`, `""` and `""`. The last two print as blank lines.

The safe call `?.` skips the operation when its receiver is null. The Elvis operator `?:` supplies a fallback only when its left side is null. Trimming whitespace produces an empty string, which is still a value. Asserting `name!!` throws a `NullPointerException` on null input.

```kotlin
fun getUserName(name: String?): String =
    name?.trim().orEmpty().uppercase().ifBlank { "Guest" }
```

Putting `ifBlank` last preserves the capitalization of `"Guest"`.

</details>

## 3. Early returns and type inference

```kotlin
fun processAmount(input: String?): Long? {
    val amount = input?.trim()?.toLongOrNull() ?: return null
    return amount * 2
}
```

Predict the results for `"100"`, `" 50 "`, `"abc"`, `null`, `"-100"` and `"0"`. What type does `amount` have? Why is `!!` unnecessary? How would you accept only positive amounts?

<details>
<summary>Answer — separate parsing from validation</summary>

The results are `200L`, `100L`, `null`, `null`, `-200L` and `0L`. A failed parse exits the function. The remaining path binds a non-null `Long` to `amount`, much like Swift’s `guard let`.

```kotlin
val amount = input?.trim()?.toLongOrNull()?.takeIf { it > 0 }
    ?: return null
```

This also rejects zero and negative values. The playground’s `parseExpenseAmount` already performs these checks.

</details>

## 4. Classes and computed properties

```kotlin
class Product(name: String, var price: Long) {
    val productName = name.uppercase()
    val discountedPrice = price - 100
    val computedDiscountedPrice: Long
        get() = price - 100

    init { require(price > 0) { "Invalid price" } }
}

val product = Product("Laptop", 1000L)
println(product.productName)
println(product.discountedPrice)
println(product.computedDiscountedPrice)
product.price = 2000L
println(product.discountedPrice)
println(product.computedDiscountedPrice)
```

What are the five outputs? Is `product.name` accessible? Why can the price change on a `val`? Compare constructing a product at `-100L` with assigning `-500L` after construction.

<details>
<summary>Answer — distinguish initialization from subsequent writes</summary>

The output is `LAPTOP`, `900`, `900`, `900`, `1900`. The stored discount captures the initial calculation. The getter reads the current price each time.

`name` is a constructor parameter without `val` or `var`, so `product.name` is unavailable. The reference is fixed, but `price` is mutable.

A negative initial price throws `IllegalArgumentException`. Assigning `-500L` later succeeds because `init` runs only during construction. To enforce the rule on every write, validate the initial value and use a setter.

```kotlin
class ValidatedProduct(price: Long) {
    init { require(price > 0) }

    var price: Long = price
        set(value) {
            require(value > 0)
            field = value
        }
}
```

The initializer bypasses the setter. Writing `field` inside the setter avoids recursive calls.

</details>

## 5. Objects and companion objects

```kotlin
class Employee(val name: String, val salary: Long) {
    companion object {
        const val MIN_SALARY = 10000L
        fun create(name: String, salary: Long): Employee? {
            if (salary < MIN_SALARY) return null
            return Employee(name, salary)
        }
    }

    fun annualSalary(): Long = salary * 12
}

object EmployeeManager {
    private val employees = mutableListOf<Employee>()
    fun add(employee: Employee) { employees.add(employee) }
    fun count(): Int = employees.size
}

val employee1 = Employee.create("Alex", 5000L)
val employee2 = Employee.create("Sam", 20000L)
val employee3 = Employee("John", 1000L)
employee2?.let { EmployeeManager.add(it) }
```

Which employees exist? Starting empty, what does the manager count? What is `employee2?.annualSalary()`? Explain the three method receivers, how to prevent invalid construction and what happens on rotation or process death.

<details>
<summary>Answer — trace each creation path</summary>

- Alex is rejected. `employee1` is null.
- Sam is created and added. The count is `1` and annual salary is `240000L`.
- John is created by the public constructor, bypassing the factory. He is never added.

`Employee.create` belongs to the companion. `EmployeeManager.add` belongs to the singleton. `annualSalary` needs an employee instance, so `Employee.annualSalary()` fails to compile.

A private constructor can require callers to use the nullable factory. Alternatively, enforce `require(salary >= MIN_SALARY)` in `init` to reject invalid direct calls with an exception.

Rotation can recreate the Activity while the singleton survives in the same process. Process death discards its in-memory list.

</details>

## 6. Reference semantics and collection snapshots

```kotlin
class Expense(val title: String, var amount: Long)
val lunch = Expense("Lunch", 250L)
val dinner = Expense("Dinner", 500L)
val expenses = mutableListOf(lunch, dinner)
val snapshot = expenses.toList()

lunch.amount = 1000L
expenses.remove(dinner)

println(expenses.size)
println(snapshot.size)
println(expenses.first().amount)
println(snapshot.first().amount)
println(snapshot.last().amount)
```

Predict all five outputs. Is this a deep copy? Can you assign `snapshot.first().amount = 5000L`? Compare Swift structs and Kotlin data classes.

<details>
<summary>Answer — draw the object references</summary>

The outputs are `1`, `2`, `1000`, `1000`, `500`.

```text
expenses[0] ──┐
              ├──► Lunch  { amount = 1000 }
snapshot[0] ──┘
snapshot[1] ─────► Dinner { amount = 500 }
```

`toList()` makes a shallow snapshot. Removal changes membership in the original list. Editing lunch changes the single object referenced by both lists.

Assigning `snapshot.first().amount = 5000L` succeeds. Both lists then report `5000L` for lunch. In the actual playground, `amount` is read-only. You can repeat this experiment with `notes`.

Swift arrays of structs with these value-type fields preserve independent values. Kotlin data classes still share references on assignment. With a data class, `expenses.map { it.copy() }` creates separate expense instances. Nested mutable objects still need explicit copying.

</details>

## 7. Equality and identity

```kotlin
class Product(val name: String, val price: Long)
val product1 = Product("Laptop", 1000L)
val product2 = Product("Laptop", 1000L)
val product3 = product1

println(product1 == product2)
println(product1 === product2)
println(product1 == product3)
println(product1 === product3)
```

Evaluate each comparison above for the original class and then for a `data class`. Explain both operators and give the Swift identity operator.

<details>
<summary>Answer — compare equality and identity</summary>

| Comparison | Regular class as written | Data class |
|---|---|---|
| `product1 == product2` | false | true |
| `product1 === product2` | false | false |
| `product1 == product3` | true | true |
| `product1 === product3` | true | true |

`==` performs a null-safe equality check using `equals()`. This regular class inherits identity-based equality. The data class generates equality using its primary constructor properties. `===` tests whether both references identify the same instance. Swift also uses `===` for class identity.

</details>

## 8. Android build configuration

```kotlin
android {
    compileSdk = 36
    defaultConfig {
        applicationId = "com.example.expense"
        minSdk = 24
        targetSdk = 35
        versionCode = 10
        versionName = "2.1.0"
    }
}
```

Explain each setting and its closest iOS equivalent. Can devices running API 23 or 34 install the app? Can it call an API introduced in 36? Does raising `compileSdk` automatically raise `minSdk`?

<details>
<summary>Answer — distinguish build time from runtime</summary>

| Setting | Meaning in this example | Closest iOS concept |
|---|---|---|
| `compileSdk` | API 36 symbols are available for compilation | Base SDK |
| `minSdk` | Requires API 24 or later | Deployment target |
| `targetSdk` | Targets API 35 platform behaviour | No exact equivalent |
| `applicationId` | Installed app and Play Store identity | Bundle identifier |
| `versionCode` | Internal build number, 10 | `CFBundleVersion` |
| `versionName` | User-facing version, 2.1.0 | `CFBundleShortVersionString` |

API 23 falls below the minimum. API 34 meets this SDK requirement. Changing `compileSdk` alone leaves `minSdk` unchanged. For a platform API introduced in 36, guard the call and provide an older-device path, as with Swift’s `#available`.

```kotlin
if (android.os.Build.VERSION.SDK_INT >= 36) {
    // Use the API 36 feature.
} else {
    // Use an older API or hide this feature.
}
```

</details>

## 9. Collections and higher-order functions

```kotlin
data class Expense(val title: String, val amount: Long, val isRecurring: Boolean)
val expenses = listOf(
    Expense("Lunch", 250L, false),
    Expense("Netflix", 649L, true),
    Expense("Rent", 25000L, true),
    Expense("Coffee", 150L, false)
)

expenses.filter { it.isRecurring }
expenses.filter { it.amount > 500L }.size
expenses.sumOf { it.amount }
expenses.filter { it.isRecurring }.sumOf { it.amount * 12 }
expenses.map { it.title.uppercase() }
```

What does each expression return? Compare `map`, `filter` and `forEach`. Explain `it`, chaining and whether filtering changes the original list.

<details>
<summary>Answer — follow the result type at each step</summary>

1. A list containing the Netflix and Rent expense objects.
2. `2`. For a count alone, use `expenses.count { it.amount > 500L }`.
3. `26049L`, the total of all four amounts.
4. `307788L`, calculated as `(649 + 25000) × 12`. This question excludes one-time expenses.
5. A `List<String>` containing `["LUNCH", "NETFLIX", "RENT", "COFFEE"]`.

`map` transforms each element. `filter` selects matching elements into a separate list while preserving shared object references. `forEach` performs an action and returns `Unit`. The implicit single lambda parameter `it` corresponds to Swift’s `$0`. Kotlin’s `this` is closer to Swift’s `self`.

Operations can be chained. For nullable lists, use safe calls or `orEmpty()` when treating missing data as empty is appropriate. `mapNotNull` discards null transformation results, like Swift’s `compactMap`.

</details>

## 10. Practical code review

```kotlin
class User(var name: String?, var age: Int) {
    fun getDisplayName(): String = name!!.uppercase()
}

object UserManager {
    var users = mutableListOf<User>()
    fun addUser(user: User) { users.add(user) }
    fun getAllUsers(): MutableList<User> = users
    fun getAverageAge(): Int = users.sumOf { it.age } / users.size
}

val user1 = User(null, -10)
val user2 = User("Siddharth", 35)
UserManager.addUser(user1)
UserManager.addUser(user2)
println(user1.getDisplayName())
println(UserManager.getAverageAge())
```

Review this as a pull request. Which statement crashes first? Address null safety, validation, mutable state, encapsulation, empty collections, precision and singleton lifetime.

<details>
<summary>Answer — prioritize the crash and invalid state</summary>

Both users are created because there is no validation. The first print fails inside `name!!` with a `NullPointerException`. The average line is never reached. Independently, integer division by zero would throw on an empty list and integer division loses fractional results.

Assuming a name is required and age cannot be negative, one solution is:

```kotlin
class User(val name: String, val age: Int) {
    init {
        require(name.isNotBlank()) { "Name cannot be blank" }
        require(age >= 0) { "Age cannot be negative" }
    }

    val displayName: String
        get() = name.trim().uppercase()
}

class UserManager {
    private val users = mutableListOf<User>()

    fun addUser(user: User) { users.add(user) }
    fun getAllUsers(): List<User> = users.toList()

    fun getAverageAge(): Double? =
        if (users.isEmpty()) null else users.map { it.age }.average()
}
```

A nullable average distinguishes no users from a valid average of zero. Ages 25 and 30 produce 27.5. Read-only properties preserve the constructor checks. If names are optional, model that decision explicitly and use the fallback from question 2.

An ordinary manager class lets each test create a fresh instance and lets the app choose its lifetime. An in-memory singleton loses data on process death. Shared mutable state also needs a concurrency strategy if several threads can update it.

</details>

## Revision before Day 2

- [ ] Predict all five outputs in question 6 without looking at the diagram.
- [ ] Explain why whitespace bypasses an Elvis fallback.
- [ ] Compare `==`, `===` and `copy()` using two data class instances.
- [ ] Explain which SDK setting controls compilation and which controls installation.
