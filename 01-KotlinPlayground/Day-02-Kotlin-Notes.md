# Day 2 · Idiomatic Kotlin for an iOS developer

**Project** — `01-KotlinPlayground`  
**Package** — `dev.learning.expenses`

**Progress** — All eight coding sessions complete. Assessment complete · 70.9/100 · [Worked answers](Day-02-Assessment.md) · [Day 3 handoff](Day-03-Handoff.md)

**Review guide** — Read the code first, predict the result, then check the inline comments. Run statements inside a function in the playground package. Keep type declarations at file level. Examples that redefine a type are separate experiments. Examples using ExpenseRecord use the playground model.

| Session | Review focus |
|---|---|
| 1 · Sections 1–3 | Snapshots, nullable text and numeric input |
| 2 · Sections 4–9 | Identity, shallow copies and destructuring |
| 3 · Section 10 | Enums, sealed results and UI state |
| 4 · Section 11 | Nullable extensions and safe calls |
| 5 · Section 12 | Scope function inputs and return values |
| 6 · Section 13 | Collections, grouping and budgets |
| 7 · Section 14 | Generics, variance and error handling |
| 8 · End of notes | JUnit, test isolation and final review |

The playground’s production `Expense` remains a regular class.

## 1. Session 1 — What a snapshot preserves

```kotlin
val lunch = Expense("Lunch", 250L, notes = "Original")
val items = mutableListOf(lunch)
val snapshot = items.toList()

lunch.notes = "Updated"
items.clear()

println(items.size)             // 0
println(snapshot.size)          // 1
println(snapshot.first().notes) // Updated
```

Trace two things separately. Which list contains the entry? Which object does that entry point to?

- `toList()` captures the entries at that moment. Clearing the source leaves the snapshot intact.
- Both lists initially point to the same lunch. Changing its notes is visible through the snapshot. Clearing the list removes its reference to lunch. Both `lunch` and the snapshot still reach the object.
- A Swift struct with a String property would preserve “Original” in the array. A struct containing a class instance can still share that instance. Value semantics alone do not guarantee a recursive deep copy.

## 2. Null, empty and blank strings

```kotlin
fun displayName(name: String?): String =
    name?.trim()?.ifBlank { null } ?: "Unknown"
```

```kotlin
println(displayName(null))           // Unknown
println(displayName("   "))          // Unknown
println(displayName("  Lunch  "))    // Lunch
```

| Input | After `?.trim()` | After `?.ifBlank { null }` | Result |
|---|---|---|---|
| `null` | `null` | skipped, still `null` | `"Unknown"` |
| `""` | `""` | `null` | `"Unknown"` |
| `"   "` | `""` | `null` | `"Unknown"` |
| `"  Siddharth  "` | `"Siddharth"` | `"Siddharth"` | `"Siddharth"` |

Kotlin’s `?:` works like Swift’s `??`. Only null triggers the fallback. A null receiver skips the safe call, so `name?.trim()?.ifBlank { "Unknown" }` can still return null.

| Function | What the lambda supplies | Example |
|---|---|---|
| `ifBlank` | A replacement, with no lambda argument | `"   ".ifBlank { "Kotlin" }` returns `"Kotlin"` |
| `takeIf` | A Boolean condition on `it` | `"Android".takeIf { it.length > 10 }` returns null |

The equivalent predicate version is `name?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown"`. Trimming first matters because a space counts as a character.

## 3. Parsing positive whole rupees

```kotlin
fun parseAmount(input: String?): Long? =
    input?.trim()?.toLongOrNull()?.takeIf { it > 0 }
```

```kotlin
println(parseAmount(" 250 ")) // 250
println(parseAmount("250L"))  // null
println(parseAmount("0"))     // null
```

| Input | First step that determines the outcome |
|---|---|
| `null` | Safe call skips the chain |
| `""`, `"   "` | Trimming yields an empty string. Parsing returns null |
| `" 250 "` | Parsing yields 250 and validation keeps it |
| `"250L"`, `"12.50"` | Parsing fails. The Kotlin literal suffix and decimal point are invalid here |
| `"0"`, `"-100"` | Parsing succeeds. The positive amount check rejects the value |
| `"9223372036854775808"` | Parsing fails because this exceeds `Long.MAX_VALUE` by one |

Kotlin `Long` corresponds to Swift `Int64`. Distinguish a valid number that fails a business rule from text that never becomes a number.

## 4. Session 2 — Equality and identity

`==` uses null-safe equality. For a non-null left operand it calls `equals()`. The default inherited from `Any` checks identity. `===` always checks whether two references denote the same instance, like Swift class identity.

```kotlin
data class Expense(val name: String, var amount: Long)

val a = Expense("Lunch", 250L)
val b = a
val c = a.copy()
val d = a.copy(amount = 500L)

println(a == c)  // true
println(a === c) // false
b.amount = 1000L
println(listOf(a.amount, b.amount, c.amount, d.amount)) // [1000, 1000, 250, 500]
println(a == c)  // false
```

Four variables point to three expenses. Only `a` and `b` share an expense. A `val` fixes the reference while the object's `var` properties remain writable.

| Two separately constructed Lunch expenses of ₹250 | Regular class with defaults | Data class above |
|---|---|---|
| `==` | false | true |
| `===` | false | false |
| Printed form on the JVM | Class name, @ and hexadecimal hash | `Expense(name=Lunch, amount=250)` |

A data class remains a reference type. Kotlin generates `equals()`, `hashCode()`, `toString()`, `copy()` and `componentN()` using primary constructor properties. Equal objects must have equal hash codes. Matching hash codes alone cannot prove equality.

## 5. Shallow copies and mutable tags

```kotlin
data class Expense(val name: String, val amount: Long, val tags: MutableList<String>)

val a = Expense("Lunch", 250L, mutableListOf("Food", "Office"))
val b = a.copy()
val c = a.copy(tags = a.tags.toMutableList())
```

```text
a → Expense A → List 1 [Food, Office]
b → Expense B ↗
c → Expense C → List 2 [Food, Office]
```

The named argument on the left selects the property to replace. On the right, `a.tags` identifies the source list. Swift arrays provide value semantics through copy-on-write. Kotlin's mutable list can be shared directly.

Now run `b.tags.add("Personal")`. Both A and B see the addition. C retains the original two tags.

| Comparison | Before | After |
|---|---|---|
| `a == b` | true | true |
| `a === b` | false | false |
| `a.tags === b.tags` | true | true |
| `a == c` | true | false |
| `a === c` | false | false |
| `a.tags == c.tags` | true | false |
| `a.tags === c.tags` | false | false |

For this example the extra list copy is sufficient because strings are immutable. A list of mutable objects would still share those elements. When predicting a result, draw one arrow per reference and check identity separately at each level.

## 6. Session 2 — Where notes are declared

```kotlin
data class Expense(val name: String, val amount: Long) {
    var notes: String? = null
}

val a = Expense("Lunch", 250L)
val b = Expense("Lunch", 250L)
a.notes = "Office lunch"
b.notes = "Personal lunch"
val c = a.copy()
```

Exercise 5 scored 4/6. Both `a == b` and `a == c` are true. Both identity checks are false. Printing a gives `Expense(name=Lunch, amount=250)`. The two corrections are that `copy()` creates a distinct instance and the body initializer sets `c.notes` to null. Generated equality, hashing, printing, copying and destructuring use only primary constructor properties.

## 7. Notes as part of the expense value

For two ₹250 Food expenses, “Lunch” versus “Dinner” matters to the summary. Including notes in the primary constructor lets generated equality distinguish these values. A separate stable ID can identify a transaction across edits if needed.

A HashSet uses the hash at insertion to organize lookup. Changing a constructor var such as notes can change the hash while the entry stays in its old location. Iteration can show the edited expense even when contains or remove fails. Shared references see the edit. Other independent expenses remain unchanged.

Prefer immutable properties for values stored in a set. Replace the old value explicitly when editing.

```kotlin
data class Expense(val name: String, val amount: Long, val notes: String? = null)
val lunch = Expense("Food", 250L, "Lunch")
val expenses = hashSetOf(lunch)
val dinner = lunch.copy(notes = "Dinner")
expenses.remove(lunch)
expenses.add(dinner)
```

## 8. Session 2 — Positional destructuring

Exercise 6. All three output predictions and both inferred types were correct.

```kotlin
// Use the Expense data class from section 7.
val expense = Expense("Netflix", 649L, "Monthly")
val (amount, name, notes) = expense
```

| Local variable | Generated call | Inferred type | Printed value |
|---|---|---|---|
| `amount` | `expense.component1()` | `String` | Netflix |
| `name` | `expense.component2()` | `Long` | 649 |
| `notes` | `expense.component3()` | `String?` | Monthly |

With positional destructuring, the primary constructor order determines which property each variable receives. Like Swift tuple unpacking, local names can be misleading. Use `val (name, amount, notes) = expense` for clarity. Use `_` to skip a position.

## 9. ExpenseRecord practical — first review

```kotlin
val original = ExpenseRecord("Netflix", 649L, true)
original.notes = "Monthly"
val shared = original.copy()
val separate = original.independentCopy()
shared.tags.add("Streaming")

println(original.tags)          // [Streaming]
println(separate.tags)          // []
println(shared.notes)           // null
println(separate.notes)         // Monthly
println(original.yearlyExpense()) // 7788
```

The offline debug build and four existing JUnit tests passed. Gradle executed 11 tasks and marked 30 up-to-date. Separate temporary JVM checks confirmed ₹649 monthly gives ₹7,788 annually, ₹250 once stays ₹250, and nonpositive amounts are rejected.

The demo added “documentaries” to both the regular copy and original. The independent list kept its original three tags. Both copies printed null for notes. Only the regular copy should lose the notes in this exercise.

Next corrections in ExpenseRecord.kt

- Reject a whitespace-only name such as `"   "` even when the amount is valid.
- Preserve notes in independentCopy() while keeping the separate tags list.
- Make tags a val. Populate the list without replacing the reference in the demo.

Recheck after corrections. The four permanent tests do not cover ExpenseRecord.

### First recheck

Debug build and all four permanent tests passed again (10 tasks executed, 31 up-to-date). The demo threw IllegalArgumentException at ExpenseRecord.kt line 17. The current condition accepts empty and whitespace-only names and rejects Lunch. Remember that require needs the condition for a valid input. The independent copy now explicitly preserves notes. The constructor takes tags directly, so its property can now be a val. Recheck both changes before closing Session 2.

### Final recheck — Session 2 complete

The debug build succeeded (13 tasks executed, 28 up-to-date). All four permanent JUnit tests passed, none skipped. Temporary JVM checks confirmed that `require(name.isNotBlank())` rejects empty and whitespace-only names, Lunch rejects zero and negative amounts, and ₹250 once stays ₹250. Netflix costs ₹7,788 annually.

The demo ran successfully. The original and regular copy shared four tags after adding documentaries. The independent copy retained three tags and the original notes. The regular copy had null notes. Declaring tags as a val fixes the reference while still allowing add(). Two obsolete comments remain as optional cleanup.

## 10. Session 3 — Expense categories

Kotlin enum entries represent a fixed set of choices. Like Swift enum cases, they can be handled exhaustively. A Kotlin when expression returning a value must cover every possible input.

### Enum lookup exercise

```kotlin
enum class OriginalCategory { FOOD, ENTERTAINMENT, TRANSPORT, UTILITIES, OTHER }

fun inspectCategory() {
    val item = OriginalCategory.TRANSPORT
    println(item.name)                     // TRANSPORT
    println(item.ordinal)                  // 2
    println(OriginalCategory.entries.size) // 5
    // OriginalCategory.valueOf("food") throws IllegalArgumentException
}
```

For FOOD, ENTERTAINMENT, TRANSPORT, UTILITIES and OTHER in that order, printing TRANSPORT directly or printing its name displays `TRANSPORT`. The first uses the default toString() and the second reads the declared name. Its ordinal is 2 and entries.size is 5.

`ExpenseCategory.valueOf("FOOD")` returns the FOOD entry. Append `.ordinal` to get 0. Lowercase `"food"` throws IllegalArgumentException because lookup is case-sensitive. OTHER is an ordinary entry. Any fallback must be chosen explicitly.

### Stable category IDs

Adding SHOPPING at ordinal 1 leaves the stored number 2 unchanged, but the new app reads it as ENTERTAINMENT instead of TRANSPORT. Appending entries preserves existing positions until someone reorders or removes an entry.

Use explicit, unique IDs like Swift integer raw values. Preserve the original mapping for existing rows and give SHOPPING a fresh ID. Never reuse a retired ID.

```kotlin
enum class ExpenseCategory(val id: Int) {
    FOOD(0), SHOPPING(5), ENTERTAINMENT(1), TRANSPORT(2), UTILITIES(3), OTHER(4)
}

fun categoryFor(id: Int): ExpenseCategory? =
    ExpenseCategory.entries.firstOrNull { it.id == id }
```

Store category.id and look up by id. Indexing entries by the stored number still uses declaration order. Unknown IDs return null so the caller can decide how to handle them.

### Enum properties and nullable lookup

```kotlin
val category = ExpenseCategory.TRANSPORT
println(category.id)          // 2
println(category.ordinal)     // 3 after inserting SHOPPING
println(category.displayName) // Transportation
println(ExpenseCategory.fromId(100))          // null
println(ExpenseCategory.fromIdOrDefault(100)) // OTHER
```

All seven output predictions were correct. For TRANSPORT, the name is `TRANSPORT`, displayName is `Transportation`, id is 2, ordinal is 3 and isEssential is true. ID 5 yields `SHOPPING`. ID 100 yields null.

Both lookup expressions infer `ExpenseCategory?`. The value found at runtime can be SHOPPING even though the type allows null. Kotlin’s `firstOrNull { it.id == 5 }` corresponds to Swift’s `first(where: { $0.id == 5 })`. Both return the first match or null/nil.

### Companion object factories

Inside ExpenseCategory, end the enum entries with a semicolon before the companion object.

```kotlin
companion object {
    fun fromId(id: Int): ExpenseCategory? =
        entries.firstOrNull { it.id == id }

    fun fromIdOrDefault(id: Int): ExpenseCategory =
        fromId(id) ?: OTHER
}
```

The expression bodies are equivalent to the submitted block bodies. The lookup compares each entry’s id with the function parameter. Use fromId when an unknown ID must remain distinguishable from the valid OTHER category. Use fromIdOrDefault when both should display as OTHER.

### Exhaustive when expressions

```kotlin
fun spendingType(category: ExpenseCategory): String = when (category) {
    ExpenseCategory.FOOD, ExpenseCategory.TRANSPORT,
    ExpenseCategory.UTILITIES -> "Essential"
    ExpenseCategory.SHOPPING, ExpenseCategory.ENTERTAINMENT -> "Discretionary"
    ExpenseCategory.OTHER -> "Unclassified"
}
// spendingType(ExpenseCategory.TRANSPORT) returns "Essential"
```

Adding HEALTHCARE makes the original spendingType expression fail to compile until it covers the new entry. With an else branch returning "Unclassified", HEALTHCARE would silently receive that label. Both forms are exhaustive. Listing every entry explicitly lets the compiler flag each new category for review, like a Swift switch without default. Use else when the fallback is intentional for future entries too.

### Sealed classes and smart casts

```kotlin
sealed class ExpenseResult {
    data class Success(val amount: Long) : ExpenseResult()
    data class InvalidAmount(val input: String) : ExpenseResult()
    data object MissingName : ExpenseResult()
}

fun describe(result: ExpenseResult): String = when (result) {
    is ExpenseResult.Success -> "Valid amount: ${result.amount}"
    is ExpenseResult.InvalidAmount -> "Invalid input: ${result.input}"
    ExpenseResult.MissingName -> "Name is required"
}
```

Two separately constructed `Success(250L)` instances compare equal with `==` because Success is a data class and their amounts match. Identity (`===`) is false. Two references to the declared MissingName singleton compare true with both operators.

In a when expression, `is ExpenseResult.Success` matches any Success and smart-casts the subject so its amount is available. The branch `ExpenseResult.MissingName` compares the subject with the singleton using equality. A type check is also possible. The two describe calls return `Valid amount: 250` and `Name is required`.

### Smart casts and early returns — 3/3

A compiles inside the Success branch. B fails after that branch because InvalidAmount and MissingName can also reach it. C compiles because the early return excludes every non-Success path. The invalid B line must be removed for the whole function to compile.

```kotlin
fun processResult(result: ExpenseResult) {
    if (result !is ExpenseResult.Success) return
    println(result.amount)
}
```

Like Swift’s guard case, the early exit lets the compiler prove which case remains. For this stable parameter, the smart cast holds for the rest of the function.

### Sealed interfaces and screen state

```kotlin
sealed interface ExpenseUiState {
    data object Loading : ExpenseUiState
    data object Empty : ExpenseUiState
    data class Success(val expenses: List<ExpenseRecord>) : ExpenseUiState
    data class Error(val message: String) : ExpenseUiState
}
```

A sealed class can hold shared state through a constructor. A sealed interface lets implementations extend another class. Both support exhaustive when expressions.

For a screen with mutually exclusive modes, the ViewModel can expose one ExpenseUiState. The view handles Loading, Success(expenses), Error(message) or Empty. Each test can supply one case and verify the rendered output. Like a Swift enum with associated values, each case carries only the data it needs. The model still allows Success(emptyList()) unless we separately enforce a nonempty list.

### Resolving conflicting UI state

A list containing Lunch conflicts with isEmpty = true. If the loaded list is authoritative, the ViewModel can derive a single state after a successful load. The view renders that state without choosing which field wins.

```kotlin
fun loadedState(expenses: List<ExpenseRecord>): ExpenseUiState =
    if (expenses.isEmpty()) ExpenseUiState.Empty
    else ExpenseUiState.Success(expenses)
```

Test both branches with an empty list and a list containing Lunch. The same rule applies to validation results. Return one outcome with the data that belongs to it.

### Session 3 practical — first review

```kotlin
val cases = listOf(null, " ", "ABC", "-1", " 250 ")
for (amount in cases) {
    val result = validateExpense(" Lunch ", amount)
    println(describeValidationResult(result))
}
// MissingAmount twice, InvalidAmount, NonPositiveAmount, Success
```

Debug build passed (11 tasks executed, 30 up-to-date). All four existing JUnit tests passed. Temporary JVM checks passed all four category lookups and six of nine validation cases. Null and blank names became "true", Lunch became "false", and padded " 250 " failed parsing. Preserve trimmed strings separately from Boolean checks. The exhaustive when printed messages but returned "kotlin.Unit" every time. Return strings from the branches and print only in the demo. Format success using the expense name and amount. Corrections pending.

### Session 3 recheck

Debug build passed (10 tasks executed, 31 up-to-date). Four permanent tests passed, none skipped. Temporary JVM checks confirmed all nine validation outcomes and four enum lookups. The demo returns meaningful messages without kotlin.Unit. Four of five description formats match. Success needs a comma and rupee symbol to produce `Expense created: Lunch, ₹250`. Remove old commented code and demonstrate padded inputs. The existing blank amount example checks a different case.

### Cleanup recheck

This version incorporates the nullable extension from Session 4. Compare the separate failure paths.

```kotlin
fun validateForReview(name: String?, amount: String?): ExpenseValidationResult {
    val title = name.trimmedOrNull() ?: return ExpenseValidationResult.MissingName
    val raw = amount.trimmedOrNull() ?: return ExpenseValidationResult.MissingAmount
    val value = raw.toLongOrNull() ?: return ExpenseValidationResult.InvalidAmount(raw)
    if (value <= 0) return ExpenseValidationResult.NonPositiveAmount(value)
    return ExpenseValidationResult.Success(ExpenseRecord(title, value))
}
```

Both inputs now use `?.trim()?.takeIf { it.isNotEmpty() }`. The safe call guarantees a non-null String inside the predicate. All nine temporary validation cases and four enum lookups passed again. The build passed with 10 tasks executed and 31 up-to-date. All four JUnit tests passed. The success message now includes the comma but still needs ₹. The padded success case passed in the temporary check and remains to be added to the demo. Three commented-out checks remain.

## 11. Session 4 — Nullable receiver extensions

Prediction exercise 5/5. Null and whitespace-only strings yield null. Padded Android yields "Android".

```kotlin
fun String?.trimmedOrNull(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() }
```

The first question mark allows a null receiver. The second allows a null result. With a nullable receiver, `a.trimmedOrNull()` enters the function even if a is null. A safe call such as `a?.trimmedOrNull()` skips the function when a is null. Both yield null here, but the difference matters if the function supplies a fallback. For a String receiver, a nullable caller needs a safe call or proof that the value is non-null.

### Where the fallback runs

```kotlin
fun String?.displayName(): String =
    this?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown"

val name: String? = null
val result1 = name.displayName()   // String, "Unknown"
val result2 = name?.displayName()  // String?, null
```

The direct call passes null as this. Inside the function, the safe calls skip trimming and filtering, then Elvis supplies "Unknown". The safe call at the call site skips the entire function, including its fallback. The expression can therefore yield null even though the function returns String.

### lengthOrZero reinforcement — 3/5

```kotlin
fun String?.lengthOrZero(): Int = this?.length ?: 0

fun compareLengths(value: String?) {
    println(value.lengthOrZero())
    println(value?.lengthOrZero())
    println(value?.lengthOrZero() ?: -1)
}
// compareLengths(null) prints 0, null, -1
// compareLengths("") prints 0, 0, 0
```

For `fun String?.lengthOrZero(): Int = this?.length ?: 0`, the outputs were 0, null, 7, 7 and -1. A direct call on null enters the function and returns 0. A safe call on null skips the function, so the inner fallback cannot run. An outer Elvis then sees null and returns -1. Elvis tests only for null. It preserves 0 and false.

### Null versus empty — 5/6

For a null receiver, the direct call, safe call and safe call with an outer fallback yield 0, null and -1. For an empty string they yield 0, 0 and 0. The safe call runs because the empty string exists. Its length is 0, so the outer Elvis keeps that value. This matches Swift’s optional chaining and nil coalescing.

### Session 4 practical — complete

```kotlin
fun String?.toPositiveLongOrNull(): Long? =
    trimmedOrNull()?.toLongOrNull()?.takeIf { it > 0 }

fun String?.orUnknown(): String = trimmedOrNull() ?: "Unknown"

val ExpenseRecord.isExpensive: Boolean
    get() = amount > 1_000L
```

All three nullable string extensions and ExpenseRecord.isExpensive passed the demo. ₹1,000 gives false and ₹1,001 gives true. The positive parser accepts Long.MAX_VALUE and rejects overflow and decimals. Since trimmedOrNull accepts a nullable receiver, both callers can use trimmedOrNull() directly.

The refactor preserved all nine validation outcomes. Keeping numeric parsing separate from the positivity check distinguishes malformed input from a valid number outside the allowed range. The earlier success description still lacks ₹.

Debug build and four permanent JUnit tests passed (11 tasks executed, 30 up-to-date). Demo and extra checks ran separately on the JVM.

## 12. Session 5 — let and also

```kotlin
val expense: ExpenseRecord? = null
val skipped = expense?.let { it.amount * 2 }    // Long? = null
val fallback = expense.let { it?.amount ?: 100L } // Long = 100
```

With a nullable expense, `expense?.let { it.amount * 2 }` skips the lambda for null. Inside the lambda it is an ExpenseRecord, and the expression returns Long?. With `expense.let { it?.amount ?: 100L }`, the lambda receives ExpenseRecord? and returns Long.

With a non-null expense, `expense.let { it.amount * 2 }` returns Long. For Lunch at ₹250 the answer is 500. The call `expense.also { it.notes = "Office lunch" }` returns the original ExpenseRecord. Both references see the updated notes. Generated toString() omits notes because it is a class-body property.

### Tracing a scope function chain

```kotlin
val annual = ExpenseRecord("Netflix", 649L, true)
    .also { println("Created: ${it.name}") }
    .also { it.notes = "Monthly subscription" }
    .let { it.yearlyExpense() }
    .also { println("Annual amount: $it") }
println(annual)
```

For Netflix at ₹649 monthly, the first two also calls pass the same ExpenseRecord forward. The let lambda receives that record and returns the Long 7788 from yearlyExpense(). The final also receives and returns 7788. The type of it in order is ExpenseRecord, ExpenseRecord, ExpenseRecord, Long. The final result is Long.

Only the three explicit println calls produce output here.

```text
Created: Netflix
Annual amount: 7788
7788
```

Trace the input to each call separately from its printed output. An also call preserves its own input, even when an earlier let has changed the type.

### String chain — all three outputs correct

```kotlin
val result = "Android"
    .also { println(it) } // Android
    .let { it.length }    // String to Int
    .also { println(it) } // 7
    .let { it * 2 }
println(result)           // 14
```

The console shows Android, 7 and 14. The four lambda inputs are String, String, Int and Int. In `let { it.length }`, it is still the String. The length property returns Int, which becomes the next lambda’s input. Multiplying by 2 keeps the result an Int. Multiplying by 2L would produce a Long.

### apply — configuring an existing object

Inside apply, this refers to the original expense. Setting notes and adding Entertainment mutate that instance. The result has type ExpenseRecord and result === expense is true. The generated toString() includes tags but omits the class-body property notes. Calling yearlyExpense() inside apply computes 649 × 12 = 7,788, then discards the returned Long. Calling it again inside println prints 7788.

### Comparing apply, let and also

For the same Netflix record, apply and also return the original ExpenseRecord. All three identity checks are true. In `val b = expense.let { it.yearlyExpense() }`, the lambda is the argument to let. Its result, 7788L, is stored in b. The inferred type of b is Long.

### Four scope functions on one expense — 6/6 outputs

```kotlin
val expense = ExpenseRecord("Netflix", 649L, true)
val a = expense.apply {
    notes = "A"
    yearlyExpense()
}
val b = expense.run {
    notes = "B"
    yearlyExpense()
}
val c = expense.also { it.notes = "C" }
val d = expense.let {
    it.notes = "D"
    it.yearlyExpense()
}
println(listOf(a.notes, b, c.notes, d, expense.notes, a === c))
// [D, 7788, D, 7788, D, true]
```

The assignments change notes from A to B to C to D before any print runs. Both a (apply) and c (also) refer to the same ExpenseRecord, so both read D and a === c is true. Both b (run) and d (let) store the Long result of yearlyExpense(). The outputs in order are D, 7788, D, 7788, D, true.

| Lambda receiver | Returns the receiver | Returns the lambda result |
|---|---|---|
| this | apply | run |
| it | also | let |

### with and nullable receivers — 4/4 outputs

```kotlin
val expense: ExpenseRecord? = null
val a = expense?.run { yearlyExpense() }
val b = with(expense) { this?.yearlyExpense() ?: 0L }
val c = expense?.apply { notes = "Updated" }
val d = expense.let { it?.yearlyExpense() ?: -1L }
println(listOf(a, b, c, d)) // [null, 0, null, -1]
```

| Expression | Lambda executes for null? | Inferred type | Output |
|---|---|---|---|
| expense?.run { yearlyExpense() } | No | Long? | null |
| with(expense) { this?.yearlyExpense() ?: 0L } | Yes | Long | 0 |
| expense?.apply { notes = "Updated" } | No | ExpenseRecord? | null |
| expense.let { it?.yearlyExpense() ?: -1L } | Yes | Long | -1 |

The outer safe call skips the lambda. To infer the nullable type, ask what the call would return for a non-null expense. With a direct call to with or let, the lambda runs and its inner Elvis supplies a non-null Long.

### Session 5 practical — first review

```kotlin
fun processForReview(expense: ExpenseRecord?): Long =
    expense?.also { println(it.name) }
        ?.let { it.yearlyExpense() }
        ?: -1L
// processForReview(null) returns -1 without logging
// processForReview(ExpenseRecord("Lunch", 250L)) logs Lunch and returns 250
```

Debug build passed (11 tasks executed, 30 up-to-date). All four permanent tests passed. Temporary JVM checks confirmed logExpense preserves identity and getAnnualAmount returns 7788, 250 and 0 for Netflix, Lunch and null.

processExpense returned 7788 and 250 without logging. For null, the cast to Long threw NullPointerException at line 50. An expression inside also cannot supply the chain’s fallback. Log inside also, transform with let and put the Elvis fallback after the chain.

The summary called Lunch monthly. Branch on isRecurring and return the final expression from run. Match the requested Netflix notes and tags, format tags with joinToString and demonstrate Lunch and null as well.

### Session 5 recheck

Offline build passed (10 executed, 31 up-to-date). All four permanent tests passed. Temporary JVM checks confirmed processExpense logs Netflix and Lunch and returns 7788 and 250 respectively. Null returns -1 silently. The safe calls skip both lambdas and the outer Elvis handles null. Lunch now has a one-time summary.

Remaining fixes: use `tags.joinToString(separator = ", ")` because a trailing lambda transforms each element. The current lambda replaces each tag with a comma and space. Add ₹ before the annual amount and end the summary with a period. Include Lunch and null in the demo.

### Second recheck

```kotlin
val netflix = ExpenseRecord("Netflix", 649L, true).apply {
    notes = "Monthly subscription"
    tags.addAll(listOf("Entertainment", "Streaming"))
}
with(netflix) {
    println(tags.joinToString(", ")) // Entertainment, Streaming
    println(tags.joinToString(" | ") { it.uppercase() }) // ENTERTAINMENT | STREAMING
}
```

The demo now prints Entertainment, Streaming and both rupee symbols. The summary still needs its final period. demoScopeFunctions currently exercises Netflix only. Separate temporary JVM checks confirmed processExpense returns 7788 for Netflix, 250 for Lunch and -1 for null. Add Lunch and null to the demo itself. Debug build and all four permanent tests passed (10 tasks executed, 31 up-to-date).

## 13. Session 6 — map and mapNotNull

```kotlin
val inputs = listOf("250", " 649 ", null, "ABC", "-100", "0", "1000")
val all: List<Long?> = inputs.map { it.toPositiveLongOrNull() }
val valid: List<Long> = inputs.mapNotNull { it.toPositiveLongOrNull() }
println(all)   // [250, 649, null, null, null, null, 1000]
println(valid) // [250, 649, 1000]
```

All four outputs were correct. For inputs of type List<String?>, both lambdas receive it as String? and directly call the nullable receiver extension. The extension returns Long?. map keeps all seven positions as List<Long?>. mapNotNull drops null results after transformation, yielding List<Long> with 250, 649 and 1000. Kotlin List and Array are distinct types.

### CSV import — keep the source row with the validation result

A failed row may never create an ExpenseRecord. Keep the row number alongside ExpenseValidationResult before filtering. Assuming a header in row 1 and no skipped rows, index 0 is row 2. Prefer source positions from the parser if it skips rows.

```kotlin
data class CsvRow(val name: String?, val amount: String?)
val rows = listOf(CsvRow("Lunch", "250"), CsvRow("Coffee", "ABC"))
data class CheckedRow(val number: Int, val result: ExpenseValidationResult)

val checked = rows.mapIndexed { index, row ->
    CheckedRow(index + 2, validateExpense(row.name, row.amount))
}
val validExpenses = checked.mapNotNull {
    (it.result as? ExpenseValidationResult.Success)?.expense
}
val errors = checked.filter { it.result !is ExpenseValidationResult.Success }
    .map { "Row ${it.number}: ${describeValidationResult(it.result)}" }
```

The valid list contains Lunch. The error list contains `Row 3: Invalid amount: ABC`.

Validation counts tell us how many are ready to import. Count successful writes separately when reporting imported records.

### Collection predictions — 4/4 lists

```kotlin
val numbers = (1..5).toList()
println(numbers.map { it * 2 })                        // [2, 4, 6, 8, 10]
println(numbers.filter { it % 2 == 0 })                // [2, 4]
println(numbers.mapNotNull { if (it % 2 == 0) it * 2 else null }) // [4, 8]
println(numbers.mapIndexed { i, n -> i + n })         // [1, 3, 5, 7, 9]
```

For 1 through 5, doubling with map gives [2, 4, 6, 8, 10]. Filtering for even values gives [2, 4]. Doubling only even values with mapNotNull gives [4, 8]. Adding each zero-based index to its value gives [1, 3, 5, 7, 9]. All four results have type List<Int>. The remainder test selects even numbers and multiplication doubles them.

### Eager lists and lazy sequences

```kotlin
val numbers = (1..100).toList()
val eager = numbers.filter { it % 2 == 0 }.map { it * 2 }.take(3)
val lazyResult = numbers.asSequence()
    .filter { it % 2 == 0 }
    .map { it * 2 }
    .take(3)
    .toList()
println(eager == lazyResult) // true, both produce [4, 8, 12]
```

On a million inputs with half even, eager filter followed by map visits 1,500,000 elements across two stages and creates an intermediate list. mapNotNull visits the million inputs once and builds only the result list.

For 1 through 100, filtering evens, doubling and taking three gives [4, 8, 12]. A List runs filter 100 times and map 50 times before take. A Sequence consumed by toList() runs filter 6 times and map 3 times. The third match is 6, so take(3) stops requesting elements after 12 is emitted.

### groupBy and missing keys

```kotlin
val expenses = listOf(
    ExpenseRecord("Lunch", 250L),
    ExpenseRecord("Netflix", 649L, true),
    ExpenseRecord("Dinner", 500L),
    ExpenseRecord("Rent", 25_000L, true),
    ExpenseRecord("Coffee", 150L)
)
val grouped = expenses.groupBy { it.isRecurring }
println(grouped.keys)                   // [false, true]
println(grouped[true]?.map { it.name }) // [Netflix, Rent]
```

Grouping by isRecurring yields Map<Boolean, List<ExpenseRecord>>. The map exists even if every expense is a one-time purchase. In that case only the false key exists and grouped[true] returns null. Like a Swift Dictionary subscript, Kotlin Map.get returns a nullable value because the key may be absent.

- `grouped[true]` has type `List<ExpenseRecord>?`.
- `grouped[true]?.map { it.name }` has type `List<String>?`. The entire list can be absent.
- `grouped[true].orEmpty().map { it.name }` has type `List<String>`. Choose this when a missing group should yield an empty list.

### Missing group exercise — 4/4 outputs

```kotlin
val oneTime = listOf(ExpenseRecord("Lunch", 250L))
val recurring = oneTime.groupBy { it.isRecurring }[true]
println(recurring?.size)                  // null
println(recurring.orEmpty().size)         // 0
println(recurring?.map { it.name })       // null
println(recurring.orEmpty().map { it.name }) // []
```

With no recurring expenses, a is null (Int?), b is 0 (Int), c is null (List<String>?) and d is [] (List<String>). A safe call skips map when the group is absent. orEmpty() supplies an empty list, so map runs with zero elements and its lambda is never called. An empty list has size 0. A list containing one empty string has size 1 even though both print as [].

### sumOf and fold

```kotlin
// Reuse expenses from the groupBy example.
println(expenses.sumOf { it.amount })                       // 26549
println(expenses.sumOf { it.yearlyExpense() })              // 308688
println(expenses.filter { it.isRecurring }.sumOf { it.amount }) // 25649
println(expenses.fold(1_000L) { total, e -> total + e.amount }) // 27549
println(emptyList<ExpenseRecord>().fold(500L) { total, e -> total + e.amount }) // 500
```

All five expressions return Long. The five amounts sum to ₹26,549. Netflix and Rent total ₹25,649 per month, or ₹3,07,788 per year. Lunch, Dinner and Coffee add ₹900 once, bringing the annual total to ₹3,08,688. Starting fold at ₹1,000 gives ₹27,549. An empty list leaves the initial accumulator of 500L unchanged because the lambda runs zero times.

### runningFold includes the initial value

```kotlin
val values = listOf(10, 20, 30)
println(values.fold(100) { acc, n -> acc + n })        // 160
println(values.runningFold(100) { acc, n -> acc + n }) // [100, 110, 130, 160]
```

Starting at 100 and adding 10, 20 and 30 gives 110, 130 and 160. fold returns 160 (Int). runningFold returns [100, 110, 130, 160] (List<Int>). Three updates produce four entries because index 0 holds the opening balance. For n inputs, runningFold returns n + 1 entries.

### Running account balance

```kotlin
val transactions = listOf(-250L, -649L, 5_000L, -1_000L)
val balances = transactions.runningFold(10_000L) { balance, change ->
    balance + change
}
println(balances) // [10000, 9750, 9101, 14101, 13101]
```

The lambda receives two inputs, balance and transaction. Their sum is one Long, so balances is a List<Long>. The opening balance is recorded before any transaction. Applying -250, -649, +5000 and -1000 gives [10000, 9750, 9101, 14101, 13101]. With zero transactions the result is [10000]. No zero transaction is inserted.

### Session 6 practical — complete

```kotlin
// Reuse expenses from the groupBy example.
val budget = expenses.runningFold(30_000L) { balance, expense ->
    balance - expense.amount
}
println(budget) // [30000, 29750, 29101, 28601, 3601, 3451]
check(budget == runningBudget(30_000L, expenses))
```

All six ExpenseCollections functions passed on the first review. The demo returned ₹26,549 total, ₹3,08,688 annual and ₹3,451 remaining. The running budget subtracts each amount once. Starting at ₹250 with Lunch and Netflix produced [250, 0, -649]. Empty inputs preserve the opening budget and yield zero totals.

Offline debug build succeeded (11 tasks executed, 30 up-to-date). All four permanent JUnit tests passed, none skipped. Fifteen separate temporary JVM checks passed across sample data, empty inputs, parsing, cutoff and overspending.

## 14. Session 7 — Generics and error handling

```kotlin
data class Box<T>(val value: T)
fun <T> identity(value: T): T = value

fun inspectBoxes() {
    val a = Box("Android")             // Box<String>
    val b = Box(250L)                  // Box<Long>
    val c = Box(listOf(10, 20, 30))    // Box<List<Int>>
    val d = Box<String?>(null)         // Box exists, value absent
    val absent: Box<String>? = null    // Box absent
    println(a.value.length)            // 7
    println(b.value * 2)               // 500
    println(c.value.size)              // 3
    println(d.value?.length)           // null
    println(absent?.value)             // null
    // val e: Box<String> = Box(250L)   // Type mismatch
}
```

Compare `Box<String?>` with `Box<String>?` above. The position of the question mark determines whether the value or the container can be absent. A Long cannot satisfy a required String type argument.

A generic Box preserves the static type of its value, so the compiler can check operations such as length. With Any, type-specific operations need a type check or cast. Members common to Any are available directly. Any? also permits null.

```kotlin
val generic = Box("Android")
val erased: Any = "Android"
println(generic.value.length)             // 7
if (erased is String) println(erased.length) // 7 after a smart cast
```

### Generic sealed results

A Swift enum with associated values can carry a generic success payload. In Kotlin, try the same idea with a sealed interface.

```kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val message: String) : AppResult<Nothing>
    data object Loading : AppResult<Nothing>
}
```

Predict which declarations compile. Try each separately and explain how `out T` and `Nothing` affect the assignment.

```kotlin
val a: AppResult<String> = AppResult.Success("Android")
val b: AppResult<Long> = AppResult.Failure("Invalid amount")
val c: AppResult<ExpenseRecord> = AppResult.Loading
val d: AppResult<String> = AppResult.Success(250L)
```

### What out T and Nothing mean

A, B and C compile. D fails because 250L is a Long and the success payload must be a String. The type argument describes what a successful operation produces. Failure has its own String message. Loading carries no data. Neither produces a success value.

```kotlin
fun label(state: AppResult<Long>): String = when (state) {
    AppResult.Loading -> "Calculating…"
    is AppResult.Failure -> state.message
    is AppResult.Success -> "Total: ₹${state.data}"
}

println(label(AppResult.Loading))                   // Calculating…
println(label(AppResult.Failure("Invalid amount"))) // Invalid amount
println(label(AppResult.Success(250L)))             // Total: ₹250
```

Nothing has no values and is a subtype of every Kotlin type. Loading and Failure are real values of their own types. They implement AppResult<Nothing> because neither can supply a success payload. The out modifier makes AppResult covariant, so AppResult<Nothing> fits wherever AppResult<Long> or AppResult<ExpenseRecord> is expected. With an invariant AppResult<T>, that substitution would fail.

```kotlin
val error: AppResult<Nothing> = AppResult.Failure("Offline")
val total: AppResult<Long> = error
val receipt: AppResult<ExpenseRecord> = error
```

Swift models the same distinction directly with enum cases. Swift Never is the closest analogy to Kotlin Nothing.

```swift
enum LoadState<T> {
    case loading
    case failure(String)
    case success(T)
}
let total: LoadState<Int64> = .failure("Invalid amount")
```

### Covariance — 4/4 predictions

```kotlin
open class Animal
class Dog : Animal()
class Cat : Animal()
data class Box<out T>(val value: T)

val a: Box<Animal> = Box(Dog()) // OK
val b: Box<Animal> = Box(Cat()) // OK
// val c: Box<Dog> = Box(Animal()) // An Animal need not be a Dog
// val d: Box<Dog> = Box(Cat())    // Cat is not a subtype of Dog

val dogs: Box<Dog> = Box(Dog())
val animals: Box<Animal> = dogs // OK because Box is covariant
```

When constructing a box directly, the expected type can guide Kotlin to infer Animal for T. Assigning an existing box isolates the effect of covariance because its type argument is already fixed.

### Producer out, consumer in — 3/3

Repository compiles because get produces T. Storage<out T> fails because save consumes T. An invariant DataManager<T> can do both.

```kotlin
interface Repository<out T> {
    fun get(): T
}

interface Storage<in T> {
    fun save(value: T)
}

interface DataManager<T> {
    fun get(): T
    fun save(value: T)
}
```

Contravariance reverses the assignment direction. A storage service that accepts any Animal can accept every Dog.

```kotlin
fun saveDog(storage: Storage<Animal>) {
    val dogStorage: Storage<Dog> = storage
    dogStorage.save(Dog())
}
```

### Contravariant validators — 3/4

A and C compile. B and D fail. Ask whether the assigned validator accepts every input the variable promises to handle. Use this standalone hierarchy separately from the playground Expense class.

```kotlin
open class Expense
class FoodExpense : Expense()
class TravelExpense : Expense()
interface Validator<in T> {
    fun validate(value: T): Boolean
}

fun compare(all: Validator<Expense>, food: Validator<FoodExpense>) {
    val a: Validator<FoodExpense> = all
    // val b: Validator<Expense> = food        // Rejected
    val c: Validator<TravelExpense> = all
    // val d: Validator<TravelExpense> = food  // Rejected
    c.validate(TravelExpense()) // Safe because all accepts every Expense
}
```

If B compiled, b.validate(TravelExpense()) would be legal through the declared type, yet the underlying food validator could only accept FoodExpense. The Boolean return type is independent of T.

### require, check and expected failures

```kotlin
fun withdraw(balance: Long, amount: Long): Long {
    require(amount > 0) { "Invalid withdrawal amount" }
    check(balance >= amount) { "Insufficient balance" }
    return balance - amount
}
// Evaluate each independently.
// withdraw(1000L, 250L)  returns 750L
// withdraw(1000L, -100L) throws IllegalArgumentException
// withdraw(1000L, 1500L) throws IllegalStateException
```

A failed guard stops the function before subtraction. For a consumer app, insufficient funds is an expected outcome. A sealed result lets the caller handle that outcome explicitly.

```kotlin
sealed interface WithdrawalResult {
    data class Success(val remaining: Long) : WithdrawalResult
    data object InvalidAmount : WithdrawalResult
    data class InsufficientFunds(val shortfall: Long) : WithdrawalResult
}

fun previewWithdrawal(balance: Long, amount: Long): WithdrawalResult = when {
    amount <= 0 -> WithdrawalResult.InvalidAmount
    amount > balance -> WithdrawalResult.InsufficientFunds(amount - balance)
    else -> WithdrawalResult.Success(balance - amount)
}
// previewWithdrawal(1000L, 1500L) returns InsufficientFunds(shortfall=500)
```

Each call returns one outcome. Concurrent calls can each return their own result. A real withdrawal needs an atomic balance check and debit in the authoritative data store. The preview changes no stored balance.

### Kotlin Result — reading the value or the exception

```kotlin
val a = Result.success(250L)
val b = Result.failure<Long>(IllegalArgumentException("Invalid amount"))

println(a.isSuccess)                  // true
println(b.isSuccess)                  // false
println(a.getOrNull())                // 250
println(b.getOrNull())                // null
println(b.getOrDefault(0L))           // 0
println(b.exceptionOrNull()?.message) // Invalid amount
println(a.exceptionOrNull()?.message) // null
// println(b.getOrThrow()) throws IllegalArgumentException before println runs
```

A success has no exception. The safe call skips message and println receives null. getOrDefault chooses the fallback on failure, even when the successful type allows null.

```kotlin
val empty = Result.success<Long?>(null)
println(empty.isSuccess)        // true
println(empty.getOrDefault(0L)) // null
println(empty.getOrNull() ?: 0L) // 0
```

### runCatching — 5/5 output predictions

```kotlin
fun parseNumber(input: String): Result<Long> = runCatching {
    require(input.isNotBlank()) { "Input cannot be blank" }
    input.toLong()
}

val a = parseNumber("250")
val b = parseNumber("ABC")
val c = parseNumber("   ")
val d = parseNumber("-100")

println(a.getOrNull())                 // 250
println(b.isFailure)                   // true
println(c.exceptionOrNull()?.message)  // Input cannot be blank
println(d.getOrNull())                 // -100
println(b.getOrDefault(0L))            // 0
println(b.exceptionOrNull() is NumberFormatException)    // true
println(c.exceptionOrNull() is IllegalArgumentException) // true
```

ABC passes the blank check and fails conversion. Whitespace fails require before conversion. The failed Result still holds its exception after getOrDefault returns a fallback. A signed Long can be negative. The expense extension adds a separate positivity rule.

### Observing a Result and extracting its value

```kotlin
fun showNumber(input: String) {
    val result = parseNumber(input)      // Result<Long>
        .onSuccess { println("Success: $it") } // it is Long
        .onFailure { println("Failure detected") } // it is Throwable
        .getOrElse {                     // it is Throwable
            println("Returning fallback")
            -1L
        }
    println(result)                      // result is Long
}
```

Both callbacks preserve the original Result. Logging the exception leaves the failure in place. getOrElse extracts the successful Long or computes a fallback Long.

```text
showNumber("ABC")
Failure detected
Returning fallback
-1

showNumber("250")
Success: 250
250
```

### Session 7 practical — result chaining

The offline build passed (11 tasks executed, 30 up-to-date). Four permanent JUnit tests and 16 temporary checks passed. The temporary checks covered four generic results, six parse outcomes and six processAmount return values. The demo still needs explicit AppResult cases and null input.

```kotlin
val failed: AppResult<Long> = AppResult.Failure("Invalid amount")
println(successOrNull(failed)) // null
println(processAmount(null)) // logs a failure, then prints 0
```

Inside onFailure, interpolating it prints the exception type and message. Use `it.message` for the message alone. The fallback 0L is useful for this exercise, but callers needing a reason should retain the Result.

### Session 7 complete — final recheck

Both demo functions ran on the JVM. The debug build succeeded (13 tasks executed, 28 up-to-date). All four permanent JUnit tests passed with none skipped. All 16 temporary checks passed again.

```kotlin
val coffee = ExpenseRecord("Coffee", 259L)
println(successOrNull(AppResult.Success(coffee)) === coffee) // true
println(successOrNull<Long>(AppResult.Failure("Invalid Long"))) // null
println(successOrNull<ExpenseRecord>(AppResult.Loading)) // null
println(processAmount(null)) // logs "Failure: Amount is required", returns 0
```

### Session 8 — First permanent JUnit exercise

A local JUnit test, like an XCTest method, should assert the observable result. JUnit assertEquals takes the expected value first.

```kotlin
@Test
fun emptyTotal() {
    val actual = totalRupees(emptyList())
    assertEquals(0L, actual)
}
```

Use this pattern to test parseExpenseAmount with padded input, malformed text, nonpositive values and overflow.

### Exercise 1 review — duplicate test names

The project test compilation failed because emptyTotal() was declared twice. Expression and block bodies have the same signature. Keep the original and remove the repeated block. All 14 JUnit tests passed on a temporary copy with only that duplicate removed. Project recheck pending.

```kotlin
@Test fun parseExpenseAmountValidAmount() {
    assertEquals(250L, parseExpenseAmount("250"))
}

@Test fun parseExpenseAmountOverflow() {
    assertNull(parseExpenseAmount("9223372036854775808"))
}
```

### Kotlin test names with spaces

Use plain backticks around the name. The earlier example included two stray backslashes, which caused a compiler error on line 32. The duplicate is gone. All 14 tests passed in a temporary copy with the two backslashes removed. Gradle verification in the project is pending.

```kotlin
@Test
fun `parseExpenseAmount returns null for negative input`() {
    assertNull(parseExpenseAmount("-123"))
}
```

### Exercise 1 complete — project verification

Gradle compiled the corrected tests and ran all 14 permanent JUnit tests with zero failures, errors or skips. The XML report includes the backtick-named negative input test. Debug assembly was up-to-date. Two tasks executed and 39 were up-to-date.

### Exercise 2 — Budget outcomes

```kotlin
val balance: Long? = calcRemainingBudget("500", listOf(300L, 200L))
println(balance) // 0
```

A zero balance means the entire budget was spent. A negative balance preserves overspending. Invalid budget input returns null. Assert the nullable return value directly because a fallback of zero would hide invalid input.

### Exercise 2 complete — 21 permanent JUnit tests passed

The seven new budget tests passed alongside the previous 14. Gradle executed two tasks and marked 39 up-to-date. No failures, errors or skipped tests.

```kotlin
assertEquals(0L, calcRemainingBudget("1000", listOf(600L, 400L)))
assertEquals(-100L, calcRemainingBudget("1000", listOf(600L, 500L)))
assertNull(calcRemainingBudget("0", listOf(600L, 500L)))
```

A zero starting budget fails the positive-input rule. A valid budget can still produce a zero or negative remaining balance. The dashboard can distinguish invalid input, fully spent and overspent.

### Exercise 3, Part 1 — Expense constructor

All four constructor tests and the previous 21 passed. No failures, errors or skips. Gradle executed two tasks and marked 39 up-to-date.

```kotlin
@Test
fun blankTitleThrows() {
    assertThrows(IllegalArgumentException::class.java) {
        Expense("   ", 250L)
    }
}
```

Keep the amount valid when testing the title and the title valid when testing the amount. Otherwise a different guard could throw the same exception and mask a bug. The constructor takes a Long and throws for invalid arguments. The factory parses a string and returns null on invalid input.

```kotlin
val direct = Expense("Lunch", 250L)
val parsed = Expense.create("Lunch", "250")
assertEquals(direct.amount, parsed?.amount)
```

The safe call passes null to assertEquals if creation fails, so the expected 250L still makes the test fail.

### Exercise 3, Part 2 — Factory tests, first review

Gradle ran 31 tests. The previous 25 passed and three of six new factory tests passed. A padded title is valid when trimming leaves text. Both category tests passed "abc" as the amount, so creation stopped before category normalization.

```kotlin
val rejected = Expense.create("Lunch", "abc", " food ")
println(rejected?.category) // null because the entire expense is null
val accepted = Expense.create(" Lunch ", "250", " food ")
println(accepted?.title)    // Lunch
println(accepted?.category) // FOOD
```

When testing one property, keep every unrelated input valid. Check the transformed property to verify normalization.

### Exercise 3, Part 2 complete — 31/31 passed

All six factory tests passed alongside the four constructor tests and 21 existing tests. No skips, errors or failures. Gradle executed two tasks and marked 39 up-to-date.

```kotlin
val coffee = Expense.create(" Coffee ", "150")
assertEquals("Coffee", coffee?.title)
assertEquals("OTHER", coffee?.category)
val food = Expense.create("Coffee", "150", category = " food ")
assertEquals("FOOD", food?.category)
```

These assertions also fail if creation unexpectedly returns null. Keeping the amount valid lets the factory reach category normalization.

### Exercise 3, Part 3 — Nullable assertions and numeric types

Gradle stopped at two Boolean? arguments. In a temporary copy, unwrapping the expenses revealed two more failures. With a Long? actual value, JUnit compared boxed Integer and Long objects. Explicit Long literals fixed both. All 36 passed in the temporary copy. Project verification is pending.

```kotlin
val item = requireNotNull(Expense.create("Coffee", "1000"))
assertFalse(item.isExpensive)
val recurring = Expense.create("Netflix", "649", isRecurring = true)
assertEquals(7_788L, recurring?.yearlyExpense())
```

Avoid a false fallback in the cutoff test. If creation failed, that fallback would let the test pass incorrectly.

### Exercise 3 complete — 36/36 passed in KotlinPlayground

Gradle compiled and ran both test classes (15 ExpenseTest and 21 ExpensesTest). No failures, errors or skips. Two tasks executed and 39 were up-to-date. The ₹1,000 and ₹1,001 assertions now unwrap the factory result. Both recurring paths verified ₹100 × 12 = ₹1,200. To match the original Day 1 example, use ₹649 and ₹7,788.

### Exercise 4 — Isolating the singleton

```kotlin
@Before
fun setUp() {
    ExpenseManager.clear()
}

@After
fun tearDown() {
    ExpenseManager.clear()
}
```

JUnit 4 runs these hooks around each test, like setUp and tearDown in XCTest. The singleton outlives each test instance. Clearing it prevents a previous test's expenses from changing the next total.

### Exercise 4 first review — 40/44 passed in Gradle

Place both JUnit lifecycle methods inside ExpenseManagerTest. Top-level methods were ignored, leaving six expenses in the initially empty test. The annual total doubled. A separate failure compared an Expense to a List<Expense>. A temporary corrected copy passed 44/44. The project still needs corrections.

```kotlin
val savedLunch = snap.single { it.hasNotes }
lunch.notes = "lunch notes updated"
assertSame(lunch, savedLunch)
assertEquals("lunch notes updated", savedLunch.notes)
```

single requires exactly one match. The identity assertion checks the shared object, while the value assertion checks the visible change. For the expensive list, verify that its only item is Rent.

### Exercise 4 recheck — local variable scope

The hooks and snapshot assertions are fixed. Gradle stopped before running tests because rent is local to addSampleExpenses(). Returning that same instance from the helper passed all 44 tests in a temporary copy. Project verification remains pending.

```kotlin
// Give addSampleExpenses() the return type Expense and finish with return rent.
// Inside the expensive expenses test:
val rent = addSampleExpenses()
assertSame(rent, ExpenseManager.expensiveExpenses().single())
```

Creating a fresh Rent in the test would give a different identity. single() already requires exactly one match.

### Exercise 4 complete — 44/44 permanent tests passed

The project Gradle run executed three tasks including test compilation and the JUnit suite. The remaining 38 were up-to-date, including debug assembly. ExpenseManagerTest passed 8 tests, ExpenseTest passed 15 and ExpensesTest passed 21. No failures, errors or skipped tests.

```kotlin
// Inside ExpenseManagerTest, with the singleton cleared before each test
val rent = addSampleExpenses()
assertSame(rent, ExpenseManager.expensiveExpenses().single())
```

The helper now returns the precise instance it added. The snapshot tests independently verify list membership after clear and shared expense identity after a notes edit.

### SDK review before Day 3

```kotlin
// Selected settings from app/build.gradle.kts
compileSdk { version = release(37) { minorApiLevel = 1 } }
defaultConfig {
    minSdk = 24
    targetSdk = 37
}
```

The compile SDK determines available Android APIs at build time. The minimum SDK sets the installation floor. The target SDK tells Android which platform behaviour changes the app targets.

## Final review — What does each expression return?

```kotlin
val amounts = listOf(100L, 250L)
println(amounts.sumOf { it })                       // 350
println(amounts.fold(0L) { acc, n -> acc + n })    // 350
println(amounts.runningFold(0L) { acc, n -> acc + n }) // [0, 100, 350]

var amount = 100L
val calculated = amount * 2
println(amount)     // 100
println(calculated) // 200
amount *= 2
println(amount)     // 200
```

For code review, ask what value leaves the expression, what state changed and who else can change it. A private backing list plus toList() isolates membership. Mutable elements can still be shared.
