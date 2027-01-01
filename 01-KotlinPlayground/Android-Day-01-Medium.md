# My First Day of Android Development After 11 Years of iOS

*How a ₹649 Netflix subscription exposed a bug in my Kotlin code, and why I got a question about copying a list wrong.*

By Siddharth Kothari

I had two ways to create a Netflix subscription in my first Android app. One gave me an annual cost of ₹7,788. The other gave me ₹649.

Both compiled. Both accepted the same monthly amount. And the total I’d been checking in Logcat was correct.

That was probably the most useful bug I found on Day 1 of learning Android.

I’ve spent over 11 years building iOS apps. On my last app, I worked a little with Kotlin Multiplatform, mainly around shared persistence and ViewModels. I wanted to learn the Android side of the stack, so I set aside four to five hours a day for a month.

For Day 1, I picked a problem small enough to check by hand. I’d build an expense calculator with three entries.

- Lunch — ₹250, once
- Netflix — ₹649 a month
- Rent — ₹25,000 a month

The three amounts add up to ₹25,899. Over a year, including lunch just once, I should spend ₹308,038.

I kept the UI to a single Android `TextView` and used Logcat for most of my experiments. Even that took a small adjustment. Swift’s `print()` adds a newline by default. Kotlin’s `print()` left my last message sitting in a buffer. Switching to `println()` made it appear in Logcat.

## The first Swift habit that helped

I wanted to accept an amount from a text field. For this exercise, I used whole rupees, so a valid expense had to be a positive `Long`.

My first attempt looked reasonable.

```kotlin
fun parseExpenseAmount(input: String?): Long? {
    return input?.trim().orEmpty().toLongOrNull()
}
```

It handled spaces, missing input and `"abc"`. Then I tried `"-100"` and `"0"`. Both went straight through.

I’d asked Kotlin whether the text represented an integer. I’d forgotten to tell it what counted as an expense.

```kotlin
fun parseExpenseAmount(input: String?): Long? =
    input?.trim()?.toLongOrNull()?.takeIf { it > 0 }
```

`takeIf` keeps the value when the condition passes and returns `null` otherwise. That gave me a neat way to write the budget calculation.

```kotlin
fun calcRemainingBudget(
    budget: String?,
    amounts: List<Long>
): Long? {
    val parsedBudget = parseExpenseAmount(budget) ?: return null
    return parsedBudget - amounts.sum()
}
```

The line ending in `?: return null` is where Kotlin started to feel familiar. In Swift, I’d reach for `guard let`.

```swift
guard let parsedBudget = parseExpenseAmount(budget) else {
    return nil
}
```

The placement matters. I’d initially unwrapped the input string. A perfectly good string like `"abc"` can still fail to parse, so it’s the result of parsing that I need to unwrap.

There’s also a useful distinction in the return value. A starting budget of `"-100"` is invalid. A budget of ₹100 with ₹500 of expenses is valid, and the ₹400 shortfall is precisely what I want to show.

## How I lost eleven months of Netflix

Here’s a simplified version of my expense model.

```kotlin
class Expense(
    val title: String,
    val amount: Long,
    val category: String = "OTHER",
    val isRecurring: Boolean = false,
    var notes: String? = null
) {
    init {
        require(title.isNotBlank())
        require(amount > 0)
    }

    fun yearlyExpense(): Long =
        if (isRecurring) amount * 12 else amount
}
```

I created my sample expenses directly in `MainActivity`.

```kotlin
val netflix = Expense("Netflix", 649L, isRecurring = true)
println(netflix.yearlyExpense()) // 7788
```

Later, I added a factory method inside a `companion object` so I could create an expense from text input. Here’s the part of my original implementation that mattered.

```kotlin
fun create(
    title: String?,
    amount: String?,
    category: String? = null,
    isRecurring: Boolean = false
): Expense? {
    if (title.isNullOrBlank()) return null

    return Expense(
        title = title.trim(),
        amount = parseExpenseAmount(amount) ?: return null,
        category = category?.trim().orEmpty().uppercase().ifBlank { "OTHER" }
    )
}
```

Can you spot it?

I accepted `isRecurring` in the factory and never passed it to the constructor. Kotlin happily used the default value, `false`.

The fix was one line in the constructor call.

```kotlin
isRecurring = isRecurring
```

What bothered me was how easy it had been to miss. My factory checks covered invalid amounts, blank titles and whitespace. My annual total was correct because I’d populated the manager with objects created directly through the constructor.

I’d tested both pieces separately. I hadn’t tested a recurring expense travelling through both.

Here’s the regression test I want to keep as I move into JUnit on Day 2.

```kotlin
@Test
fun factoryPreservesMonthlyRecurrence() {
    val netflix = requireNotNull(
        Expense.create("Netflix", "649", isRecurring = true)
    )

    assertEquals(7_788L, netflix.yearlyExpense())
}
```

## The question I got wrong about copying a list

At the end of the day, I took a short assessment. The question I struggled with most involved a snapshot of a list. Here’s a version using the actual `Expense` model from my app.

```kotlin
val lunch = Expense("Lunch", 250L, notes = "Original")
val expenses = mutableListOf(lunch)
val snapshot = expenses.toList()

lunch.notes = "Updated"
expenses.clear()

println(expenses.size)
println(snapshot.size)
println(snapshot.first().notes)
```

I expected the snapshot to remember the original value. Take a second to predict the last line before reading on.

```text
0
1
Updated
```

I was right about the collection keeping its entry. I was wrong about what that entry contained.

`toList()` copied the references into a separate list. There was still only one lunch expense. Clearing the original list removed its reference to lunch. Editing the note changed the object both lists had been pointing to.

The Swift comparison that finally made it click was an array of class instances. I’d been mentally picturing an array of structs with value-type fields. Had I used a Swift class for `Expense`, I’d have seen the same shared mutation.

That distinction matters to me as someone who works with ViewModels. Imagine keeping a previous UI state so you can compare it with the next one. If both states share a mutable expense and I edit its notes in place, the old state can appear to have the new notes too.

A read-only list alone won’t preserve that history.

## What I’m taking into Day 2

I scored 77 out of 100 on the assessment. My lowest score was on reference semantics, a topic I’d have been tempted to skip because of my iOS experience.

So tomorrow I’m going to run the lunch experiment again. First I’ll change `class` to `data class`. Then I’ll try `copy()`. Finally, I’ll add a mutable collection inside the model and see which changes still leak into the snapshot.

That’s the question I want to be able to answer before I start building Android screens with more complicated state.

**When I save a previous version of my UI, what exactly have I copied?**

