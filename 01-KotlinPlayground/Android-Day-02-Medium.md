# What Kotlin’s copy() Kept, What It Lost, and What It Shared

*Day 2 of learning Android after 11 years of iOS. I added a tag to a copy of my Netflix expense. The original picked up the tag, and the copy lost my notes.*

By Siddharth Kothari

At the end of Day 1, I left myself a question.

**When I save a previous version of my UI, what exactly have I copied?**

On Day 2, I got two surprising answers from the same line of Kotlin.

I’d taken the ₹649 Netflix subscription from my expense calculator, added a few tags and written a note. Then I called `copy()` and added “Documentaries” to the copy.

The original now had “Documentaries” too.

Meanwhile, the note I’d written on the original was missing from the copy.

If you’re coming from Swift, try predicting the output before you scroll past the next snippet. I got two out of six predictions right on my first exercise with nested mutable lists.

## Two expenses, one list, one missing note

Here’s a smaller version of the model I used in KotlinPlayground.

```kotlin
data class ExpenseRecord(
    val name: String,
    val amount: Long,
    val tags: MutableList<String>
) {
    var notes: String? = null
}

val original = ExpenseRecord(
    "Netflix", 649L, mutableListOf("Streaming")
)
original.notes = "Monthly subscription"

val duplicate = original.copy()
duplicate.tags.add("Documentaries")

println(original.tags)
println(duplicate.notes)
println(original == duplicate)
```

Here’s what printed.

```text
[Streaming, Documentaries]
null
true
```

That last `true` bothered me. One expense had a note, the other didn’t, and Kotlin still considered them equal.

The most useful debugging step was to write out roughly what the compiler generates for `copy()`.

```kotlin
fun copy(
    name: String = this.name,
    amount: Long = this.amount,
    tags: MutableList<String> = this.tags
): ExpenseRecord = ExpenseRecord(name, amount, tags)
```

Two details explained all three lines of output.

First, the default value of `tags` is `this.tags`. Both records point to the same mutable list. The `val` stops me from assigning a different list to that property. I can still call `add()` on the list I have.

Second, `notes` lives in the class body. Each new instance initializes it to `null`. Kotlin uses the properties in the primary constructor for generated functions like `copy()`, `equals()` and `toString()`.

That also explained why printing the entire record had been such a poor way to debug the missing note. **The field I was looking for was missing from the log even when it had a value.**

## Where my Swift intuition got in the way

Here’s the experiment I’d been running in my head.

```swift
struct Expense {
    var tags: [String]
}

let original = Expense(tags: ["Streaming"])
var duplicate = original
duplicate.tags.append("Documentaries")

print(original.tags) // ["Streaming"]
```

I’d bundled two separate assumptions together. Swift’s struct gives me value semantics, and so does its array. Put a mutable class instance inside that struct and I can still end up sharing state between copies.

Back in Kotlin, I wanted the new expense to start with the same notes and let me edit its tags independently. I added this function inside `ExpenseRecord`.

```kotlin
fun independentCopy(): ExpenseRecord {
    val duplicate = copy(tags = tags.toMutableList())
    duplicate.notes = notes
    return duplicate
}
```

This was enough for a list of strings. If those tags ever become mutable objects, I’ll have to revisit what “independent” means.

There was another design decision hiding in this exercise. If editing a note should count as a change when comparing two versions of a screen, I’d put `notes` in the primary constructor. I’d also make it a `val` and create the edited version with `copy(notes = "…")`.

## The expense called “false”

Later that day I managed to create a perfectly valid ₹250 expense called “false”.

I was trying to trim the name, reject blank input and return a specific validation error. I wrote this inside my validation function.

```kotlin
val parsedName = name?.trim().isNullOrEmpty().toString()
    ?: return MissingName
```

For `" Lunch "`, the first part produced `"Lunch"`. Then `isNullOrEmpty()` produced `false`. Then I turned that Boolean into the string `"false"`.

A missing name became `"true"`. Both strings passed the constructor’s non-blank check.

I’d spent time thinking about what should happen on the right side of `?:`. I’d made it impossible to get there.

The fix became a nullable extension I could reuse for both the name and the amount.

```kotlin
fun String?.trimmedOrNull(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() }
```

Inside the validator, I could now keep each failure distinct.

```kotlin
val title = name.trimmedOrNull() ?: return MissingName
val raw = amount.trimmedOrNull() ?: return MissingAmount
val value = raw.toLongOrNull() ?: return InvalidAmount(raw)

if (value <= 0) return NonPositiveAmount(value)

return Success(ExpenseRecord(title, value))
```

That last line uses the full playground model, where the tags list defaults to empty. The return values are cases of a sealed interface, much like a Swift enum with associated values.

I already had a shorter helper that returned a positive number or `null`. It was ideal for adding up valid amounts. On an input screen, though, I wanted to tell someone whether they’d left the amount blank, entered “ABC” or entered zero. Once I’d collapsed those three outcomes into `null`, I couldn’t tell them apart.

## How my annual expenses doubled in a unit test

By the end of the day I’d moved from four permanent JUnit tests to 44. The first time I ran all 44, four failed.

One failure made the problem unusually easy to spot.

```text
Expected: 308038
Actual:   616076
```

I was back to the same three expenses from [Day 1](https://github.com/siddharth-kothari-spk/Android/blob/4a3a240/01-KotlinPlayground/Android-Day-01-Medium.md). Lunch cost ₹250 once, Netflix cost ₹649 a month, and rent was ₹25,000 a month.

The annual total was exactly double. Another test that expected an empty expense manager found six entries.

I’d written `@Before` and `@After` functions to clear my singleton. Both were sitting **outside the test class**. Kotlin was happy to compile the top-level functions. JUnit 4 never ran them as hooks for my tests.

Moving both functions inside the class fixed the shared state between tests. It also gave me a place to turn yesterday’s question about snapshots into a regression test.

```kotlin
class ExpenseManagerTest {
    @Before
    fun setUp() = ExpenseManager.clear()

    @After
    fun tearDown() = ExpenseManager.clear()

    @Test
    fun snapshotKeepsTheOriginalExpense() {
        val lunch = Expense("Lunch", 250L)
        lunch.notes = "Original"
        ExpenseManager.addExpense(lunch)

        val snapshot = ExpenseManager.getExpenses()
        ExpenseManager.clear()
        lunch.notes = "Updated"

        assertTrue(ExpenseManager.getExpenses().isEmpty())
        assertSame(lunch, snapshot.single())
        assertEquals("Updated", snapshot.single().notes)
    }
}
```

I’ve condensed the test here to use just Lunch. The manager returns `expenses.toList()`. Clearing the manager leaves the saved list intact. Changing the lunch note is still visible through that list.

All 44 tests eventually passed.

## What I’m taking into Day 3

My assessment score went from 77 on Day 1 to 70.9 on Day 2. I was comfortable writing tests for shared references by the end of the session. Give me a short chain of scope functions and ask me to predict the final balance without running it, and I could still get it wrong.

The habit I’m keeping is to write down two answers for each line of Kotlin. What value came back? Which object changed?

Tomorrow I’ll move from the expense calculator to the Android Activity lifecycle. I want to put a counter on screen, increment it and rotate the device.

This time, before I touch the phone, I’ll write down which object I think owns that number.

[Explore the KotlinPlayground code and tests on GitHub](https://github.com/siddharth-kothari-spk/Android/tree/4a3a240/01-KotlinPlayground)
