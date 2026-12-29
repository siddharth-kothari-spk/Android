# Day 2 · Idiomatic Kotlin for an iOS developer

**Project** — `01-KotlinPlayground`  
**Package** — `dev.learning.expenses`

Session 1 is complete. Session 2 is in progress. The examples below are independent snippets. The playground’s production `Expense` remains a regular class.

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

Adding HEALTHCARE makes the original spendingType expression fail to compile until it covers the new entry. With an else branch returning "Unclassified", HEALTHCARE would silently receive that label. Both forms are exhaustive. Listing every entry explicitly lets the compiler flag each new category for review, like a Swift switch without default. Use else when the fallback is intentional for future entries too.

### Sealed classes and smart casts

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

Debug build passed (11 tasks executed, 30 up-to-date). All four existing JUnit tests passed. Temporary JVM checks passed all four category lookups and six of nine validation cases. Null and blank names became "true", Lunch became "false", and padded " 250 " failed parsing. Preserve trimmed strings separately from Boolean checks. The exhaustive when printed messages but returned "kotlin.Unit" every time. Return strings from the branches and print only in the demo. Format success using the expense name and amount. Corrections pending.

### Session 3 recheck

Debug build passed (10 tasks executed, 31 up-to-date). Four permanent tests passed, none skipped. Temporary JVM checks confirmed all nine validation outcomes and four enum lookups. The demo returns meaningful messages without kotlin.Unit. Four of five description formats match. Success needs a comma and rupee symbol to produce `Expense created: Lunch, ₹250`. Remove old commented code and demonstrate padded inputs. The existing blank amount example checks a different case.

### Cleanup recheck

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

For `fun String?.lengthOrZero(): Int = this?.length ?: 0`, the outputs were 0, null, 7, 7 and -1. A direct call on null enters the function and returns 0. A safe call on null skips the function, so the inner fallback cannot run. An outer Elvis then sees null and returns -1. Elvis tests only for null. It preserves 0 and false.

### Null versus empty — 5/6

For a null receiver, the direct call, safe call and safe call with an outer fallback yield 0, null and -1. For an empty string they yield 0, 0 and 0. The safe call runs because the empty string exists. Its length is 0, so the outer Elvis keeps that value. This matches Swift’s optional chaining and nil coalescing.

### Session 4 practical — complete

All three nullable string extensions and ExpenseRecord.isExpensive passed the demo. ₹1,000 gives false and ₹1,001 gives true. The positive parser accepts Long.MAX_VALUE and rejects overflow and decimals. Since trimmedOrNull accepts a nullable receiver, both callers can use trimmedOrNull() directly.

The refactor preserved all nine validation outcomes. Keeping numeric parsing separate from the positivity check distinguishes malformed input from a valid number outside the allowed range. The earlier success description still lacks ₹.

Debug build and four permanent JUnit tests passed (11 tasks executed, 30 up-to-date). Demo and extra checks ran separately on the JVM.
