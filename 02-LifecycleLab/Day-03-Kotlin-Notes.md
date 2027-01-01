# Day 3 · Android lifecycle

## Session 1 · Kotlin revision

### Nullable extensions

```kotlin
fun String?.label(): String = this?.trim() ?: "Guest"

fun main() {
    val name: String? = null
    val a = name.label()
    val b = name?.label() ?: "Unknown"
    println("$a / $b")
}
```

Trace the receiver type, the call site and the return type separately. Mark which Elvis operator supplies each fallback.

Expected output is `Guest / Unknown`.

- `name.label()` enters the extension with `this == null`. The safe call skips `trim()`, so the inner Elvis operator supplies `"Guest"`.
- `name?.label()` skips the whole extension when `name` is null. The expression yields null, so the outer Elvis operator supplies `"Unknown"`.

Like Swift optional chaining, a Kotlin safe call skips the call on a missing value. A direct call to a Kotlin nullable extension is like calling a method defined on Swift's Optional itself.

### Scope functions and shared references

```kotlin
data class Expense(var amount: Int)

fun main() {
    val expense = Expense(100)
    val a = expense.apply { amount + 50 }      // 150 discarded
    val b = expense.let { it.amount + 100 }    // Int value 200
    val c = expense.also { it.amount += 200 }  // writes 300
    println(a.amount)       // 300
    println(b)              // 200
    println(c.amount)       // 300
    println(expense.amount) // 300
}
```

Both `apply` and `also` return the receiver. Here `a === expense && c === expense` is true. Reading `a.amount` immediately after `apply` gives 100. Reading it after `also` gives 300. The Int returned by `let` remains 200. This Kotlin data class behaves like a Swift class for assignment.

### Variance and the direction of data flow

```kotlin
open class Vehicle
class Car : Vehicle()
class Bike : Vehicle()

interface Producer<out T> { fun produce(): T }
interface Consumer<in T> { fun consume(item: T) }

fun demo(carProducer: Producer<Car>, vehicleConsumer: Consumer<Vehicle>) {
    val a: Producer<Vehicle> = carProducer
    val b: Consumer<Car> = vehicleConsumer
    val vehicle: Vehicle = a.produce() // Every Car is a Vehicle.
    b.consume(Car())                  // The garage accepts any Vehicle.
    // b.consume(Bike())              // b exposes only Consumer<Car>.
}
```

For covariance (`out`), check what the implementation returns to the caller. For contravariance (`in`), check every input the caller can legally send to the implementation. Assigning the garage to `b` sends no vehicle. The caller supplies the car when calling `consume`.

### Shallow copies and body properties

```kotlin
data class Expense(val name: String, val tags: MutableList<String>) {
    var isSelected = false
}

fun main() {
    val original = Expense("Netflix", mutableListOf("Entertainment"))
    original.isSelected = true
    val duplicate = original.copy(name = "Spotify")
    duplicate.tags.add("Subscription")
    println(original.tags)                    // [Entertainment, Subscription]
    println(duplicate.tags)                   // [Entertainment, Subscription]
    println(original.isSelected)              // true
    println(duplicate.isSelected)             // false
    println(original.tags === duplicate.tags) // true
}
```

Generated `copy()` reuses the constructor's list reference and runs the body initializer again. For an independent list use `original.copy(tags = original.tags.toMutableList())`. Swift Array has value semantics, whereas both Kotlin objects here refer to one mutable list.

### SDK versions

- compileSdk determines which framework APIs the compiler can resolve (like the iOS Base SDK).
- minSdk sets the installation floor (like the deployment target).
- targetSdk selects applicable target-dependent platform behaviour. It does not cap the APIs available at runtime or grant permissions.
- Build.VERSION.SDK_INT reports the device's major API level.

With compile SDK 37 and min SDK 24, an ordinary API 33 framework method resolves at compile time. Lint can flag an unguarded call. On API 29 the app passes the installation floor but calling the missing method can throw NoSuchMethodError. On API 35 the method exists even with target SDK 29, assuming no other requirements.

```kotlin
// Like Swift's if #available
if (android.os.Build.VERSION.SDK_INT >= 33) {
    // Call the API 33 method here.
} else {
    // Use a compatible fallback.
}
```

## Session 2 · LifecycleLab

The launcher intent filter in AndroidManifest.xml points to MainActivity. Android creates the Activity and invokes its callbacks. Think of a screen host with both view controller and window responsibilities. The XML file describes the view hierarchy.

```kotlin
// Excerpt from MainActivity.onCreate
super.onCreate(savedInstanceState)
enableEdgeToEdge()
setContentView(R.layout.activity_main)
```

The generated insets listener adds padding for system bars. Keep it intact while adding logs. Use one Logcat tag and an Activity instance identifier to distinguish a returning instance from a newly created one.

Project baseline: Kotlin DSL, compile SDK 37, min SDK 24, target SDK 37, package dev.learning.lifecyclelab.

Baseline debug build succeeded after dependency download. The single generated local test passed. Lifecycle behaviour has yet to be observed.

### Why savedInstanceState is nullable

A fresh Activity has no previous snapshot, so onCreate receives null. On recreation after a normal rotation, Android can supply a Bundle of saved values. Nullability describes whether state is available, not how far startup has progressed.

```kotlin
// Inside onCreate, after super.onCreate(savedInstanceState)
val hasSnapshot = savedInstanceState != null
```

Android creates new Views from the layout. Eligible views with stable IDs can restore values such as EditText text. An ordinary Activity field or arbitrary model is not automatically saved. A non-null Bundle does not guarantee any particular key exists. Think of UIKit state restoration, where a new controller can recover selected values.

### Callback logging · first review

All seven overrides and superclass calls were present. The build failed at compileDebugKotlin before tests ran. Kotlin requires positional arguments for Java methods such as android.util.Log.d. Android Studio may display parameter hints, which are separate from the source text.

```kotlin
// Inside onStart(), after super.onStart()
Log.d("LifecycleLab", "onStart | instance=${System.identityHashCode(this)}")
```

The tag filters the trace, the callback name identifies the event, and the identity hash helps track the Activity instance. The first attempt omitted the onCreate log and used identical messages for the other six callbacks.

### Callback logging · second review

All seven callbacks now call super and log their own names with a shared tag and Activity identity hash. Offline debug assembly succeeded and the generated local test passed (1/1). Runtime order still needs Logcat verification.

The final helper is private to MainActivity. The shorter string template below is equivalent to the one in the source.

```kotlin
private fun logLifecycle(method: String) {
    Log.d("LifecycleLab", "$method instance: ${System.identityHashCode(this)}")
}
```
