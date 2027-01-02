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

## Session 3 · Experiment 1 — Cold launch

Prediction before running the app, with an illustrative instance ID:

```text
onCreate instance: 123456
onStart instance: 123456
onResume instance: 123456
```

The same Activity initializes, becomes visible and enters the foreground ready for interaction. Resumed is a state reached even on first launch.

Observed in Logcat on 1 January 2027, process ID 15348, filtered to LifecycleLab:

```text
19:57:51.876  onCreate instance: 56353501
19:57:51.985  onStart instance: 56353501
19:57:51.998  onResume instance: 56353501
```

The order matched the corrected prediction. All three callbacks ran on the same Activity instance. Compare its identity hash (56353501) and the process ID (15348) separately in later experiments.

## Experiment 2 · Pressing Home

Prediction before pressing Home: onPause → onStop. The Activity is expected to stay in memory initially. Android can later reclaim the background process without calling onDestroy. Compare the next trace with PID 15348 and Activity identity hash 56353501.

Observed in process 15348:

```text
20:00:47.710  onPause instance: 56353501
20:00:48.959  onStop  instance: 56353501
```

The order matched. The PID and Activity identity hash stayed the same through onStop. No onDestroy appeared in this trace. Check both identifiers again on return to see whether the stopped instance survived.

## Experiment 3 · Returning from Home

Corrected prediction if the stopped Activity survives: onRestart → onStart → onResume. The existing instance has already been initialized, so onCreate is skipped. Expect PID 15348 and Activity identity hash 56353501.

Observed in process 15348:

```text
20:04:05.361  onRestart instance: 56353501
20:04:05.393  onStart   instance: 56353501
20:04:05.409  onResume  instance: 56353501
```

The order matched. The same Activity returned after more than three minutes stopped. The unchanged PID, matching identity hash and onRestart without onCreate all support this conclusion.

## Experiment 4 · Back from the launcher Activity

Learner prediction to test: onPause → onStop → onDestroy, followed by process termination and a new Activity on reopening. Compare the Back trace and subsequent reopening separately against PID 15348 and Activity identity hash 56353501.

Observed in process 15348:

```text
20:06:27.697  onPause instance: 56353501
20:06:28.859  onStop  instance: 56353501
```

Back matched Home. No onDestroy or process exit appeared in the supplied trace. On Android 12 and later, default Back from the root launcher Activity backgrounds the task. Finishing an Activity and terminating its process are separate events. Reopening will test whether the same instance survived.

[Android Developers · Tasks and the back stack](https://developer.android.com/guide/components/activities/tasks-and-back-stack)

### Experiment 4B · Reopening after Back

Observed in process 15348:

```text
20:09:36.583  onRestart instance: 56353501
20:09:36.589  onStart   instance: 56353501
20:09:36.594  onResume  instance: 56353501
```

The prediction matched. Both Home and Back from the root launcher Activity led to the same return sequence in this run. The unchanged PID and identity hash, together with onRestart and no onCreate, show that the original Activity resumed.

## Experiment 5 · Portrait to landscape

Initial prediction before rotation: onPause → onStop → onDestroy on the original Activity, then onCreate on a new instance. Expect a different Activity identity hash from 56353501. Tentative prediction: PID 15348 stays the same. The new instance should continue from onCreate to onStart and onResume.

Observed in process 15348 throughout:

```text
20:12:20.731  onPause   instance: 56353501
20:12:20.744  onStop    instance: 56353501
20:12:20.764  onDestroy instance: 56353501
20:12:20.814  onCreate  instance: 43217027
20:12:20.836  onStart   instance: 43217027
20:12:20.839  onResume  instance: 43217027
```

Rotation recreated the Activity within the same process. Returning from Home reused the stopped instance via onRestart. Rotation created a replacement via onCreate. Unlike a typical UIKit rotation, the screen controller itself was replaced here.

The trace does not show whether savedInstanceState was non-null. To check directly, add this inside onCreate after the super call:

```kotlin
Log.d("LifecycleLab", "hasSavedState=${savedInstanceState != null}")
```

## Session 4 · State management and restoration

For the expense draft, preserve the exact amount text (including an unfinished decimal) and a stable category ID. Eligible EditText views may already restore their own text. For manually managed fields, an example inside onSaveInstanceState is:

```kotlin
outState.putString("amount_text", amountText)
outState.putString("category_id", selectedCategoryId)
```

Keep the 500 records out of the size-limited Bundle. A ViewModel can retain screen data across rotation and a repository can reload it after process recreation. Derive spinner visibility from current request state. Restoring a Boolean alone cannot restart the request.

### XML Views and MainActivity

The layout is like a XIB. ConstraintLayout positions children using constraints. With wrap_content, a view requests enough space for its content. Constrain start and end to the parent to center horizontally. Use a small top margin below the preceding view instead of large device-specific offsets.

Static labels belong in res/values/strings.xml inside resources:

```xml
<string name="counter_title">Counter</string>
<string name="increment">Increment</string>
```

Use android:text="@string/counter_title" and android:text="@string/increment". For the dynamic value, tools:text="0" is preview-only. Declare an ID with @+id/counterValue, reference it in XML as @id/counterValue and look it up in Kotlin as R.id.counterValue.

```kotlin
// Inside onCreate after setContentView, using the suggested IDs.
// Import android.widget.TextView and android.widget.Button.
val value = findViewById<TextView>(R.id.counterValue)
val increment = findViewById<Button>(R.id.incrementButton)
value.text = counter.toString()
increment.setOnClickListener {
    // Update the Activity's counter and render its new value here.
}
```

The lookup gives a reference like a UIKit outlet. The listener runs on a tap, like a UIAction. Changing a plain Kotlin property does not refresh a TextView automatically. setText(Int) treats the number as a string resource ID.

### Counter exercise · first review

The debug APK built and the generated local test passed. Lint reported ExtraText at activity_main.xml line 9. After the opening tag's closing >, XML treats tools:text="0" as content. Move it inside the counterValue tag in place of the title resource. The tools namespace is declared once on the root.

```xml
<TextView
    android:id="@+id/counterValue"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_marginTop="16dp"
    tools:text="0"
    app:layout_constraintTop_toBottomOf="@id/counterTitle"
    app:layout_constraintStart_toStartOf="parent"
    app:layout_constraintEnd_toEndOf="parent" />
```

The initial render and tap handler correctly update the display. For localized digits, define <string name="counter_number">%1$d</string> and use this at both render sites:

```kotlin
counterValue.text = getString(R.string.counter_number, counter)
```

### Plain counter · verified baseline

The corrected counterValue TextView uses tools:text="0" for preview. The value and button each sit 16dp below the preceding view. Initial rendering and clicks both use the formatted string resource.

```kotlin
incrementButton.setOnClickListener {
    counter += 1
    counterValue.text = getString(R.string.counter_number, counter)
}
```

The emulator view hierarchy showed Counter, 5 and Increment before Home or rotation. Debug assembly passed, the generated local test passed and lint reported 0 errors and 11 warnings. The local test does not exercise the counter.

### Experiment 6 · Predictions from a starting value of 5

Home or Back from this root Activity followed by return should show 5 if the same instance survives. Rotation should show 0 because the new Activity runs the counter initializer again.

### Experiment 6 · Observed on 2 January 2027

PID 27572 throughout. Logcat recorded callbacks and a tap. Displayed values came from the learner's observations.

| Action | Activity identity hash | Counter |
|---|---|---|
| Home and return | 2436822 retained | 5 |
| Back and return | 2436822 retained | 5 |
| Rotate to landscape | 2436822 → 2584969 | 5 → 0 |
| Tap Increment at 09:05:51.958 | 2584969 | 0 → 1 (inferred from one tap) |
| Rotate to portrait | 2584969 → 46654226 | Reset to 0 |

Each rotation logged onPause → onStop → onDestroy, then onCreate → onStart → onResume. Returning to portrait created a third instance. Android did not retrieve the original portrait instance.

```kotlin
private var counter = 0 // Runs for each new MainActivity instance.
```

Next experiment: use onSaveInstanceState to save the current Int, then restore the property in onCreate before rendering the first value.

### Bundle restoration · first review

The save callback logs and stores counter under COUNTER_BUNDLE_KEY. The first implementation reads the same key into a local value:

```kotlin
val previousCounterValue = savedInstanceState?.getInt(COUNTER_BUNDLE_KEY) ?: 0
counterValue.text = getString(R.string.counter_number, previousCounterValue)
```

This restores the displayed number but leaves the Activity property at 0. The click handler and next save both use that property. Restore the property before rendering and test a tap after rotation. Debug build and one generated unit test passed. Lint reported 0 errors and 11 warnings. Runtime restoration remains unverified.

### Bundle restoration · corrected implementation

```kotlin
counter = savedInstanceState?.getInt(COUNTER_BUNDLE_KEY) ?: 0
// After looking up the TextView
counterValue.text = getString(R.string.counter_number, counter)
```

The first render, tap handler and next save now share one property. Regression check: 5 → rotate → 5 → tap → 6 → rotate → 6. Verified in Experiment 7 below. Debug build and local test passed, lint had 0 errors and 11 warnings. Earlier emulator logs showed onStop → onSaveInstanceState → onDestroy twice without logging the saved numbers.

### Experiment 7 · Bundle restoration verified

2 January 2027, PID 8277 throughout. Logcat supplied callback times and identities. The learner observed the displayed numbers.

| Rotation | Old instance | onStop | onSaveInstanceState | onDestroy | New instance | Restored → next tap |
|---|---|---|---|---|---|---|
| To landscape | 240831902 | 14:19:23.740 | 14:19:23.748 | 14:19:23.751 | 136648985 | 5 → 6 |
| To portrait | 136648985 | 14:19:47.647 | 14:19:47.648 | 14:19:47.649 | 136143458 | 6 → 7 |

Both traces followed onPause → onStop → onSaveInstanceState → onDestroy, then onCreate → onStart → onResume. For apps targeting API 28+ on Android 9+, when the save callback runs it follows onStop. [Activity reference](https://developer.android.com/reference/android/app/Activity#onSaveInstanceState(android.os.Bundle))

The first tap after recreation distinguishes restoring the counter property from merely displaying saved text. This test covers rotation in one process. Process recreation remains untested.

### Why a Bundle alone cannot handle an in-flight request

At 0 seconds Activity A starts a request. At 2 seconds rotation recreates the Activity. The response is due at 5 seconds, so the saved snapshot cannot contain it. Saving isLoading alone cannot connect Activity B to future results.

Cancellation depends on who owns the work. A request tied to A's lifecycle may be cancelled. A request running elsewhere may finish, but B needs a way to observe its result. An Activity-scoped ViewModel can own the work and expose screen state across rotation within the same process.

### Kotlin property delegation · by

A delegated val forwards reads to a delegate through getValue. A delegated var also forwards writes through setValue. The delegate decides how to supply the value.

```kotlin
class Screen {
    val title: String by lazy {
        println("Building title")
        "Expenses"
    }
}
```

Like a Swift lazy var, this computes on first access and reuses the result. Each Screen here gets its own delegate. The Kotlin property is read-only.

```kotlin
// Inside MainActivity
private val viewModel: CounterViewModel by viewModels()
```

The Activity delegate obtains a ViewModel from the owner's ViewModelStore. Retaining that store across configuration changes enables reuse. The by keyword alone provides no lifecycle guarantees.

#### Lazy initialization · prediction verified by tracing

```kotlin
class UserProfile {
    val name by lazy {
        println("Initializing name")
        "Siddharth"
    }
    init { println("UserProfile created") }
}

fun main() {
    val user = UserProfile()
    println("A")
    println(user.name)
    println("B")
    println(user.name)
    println("C")
}
```

Expected output:

```text
UserProfile created
A
Initializing name
Siddharth
B
Siddharth
C
```

Construction runs init. The first read runs the lazy initializer once. The second read reuses its result.

#### Observable and vetoable

```kotlin
import kotlin.properties.Delegates

var counter by Delegates.observable(0) { _, old, new ->
    println("$old → $new")
}
var age by Delegates.vetoable(18) { _, _, new -> new >= 18 }
```

Assigning 5, 5 and 10 to counter prints 0 → 5, 5 → 5 and 5 → 10. Like Swift didSet, observable runs after each assignment, including equal values. Assigning 15, 25 and 12 to age leaves 25 because vetoable checks before storing. Final values are 10 and 25.

### Rotation prediction · two ways to delegate

Assume the counter starts at 0, reaches 5 and has no Bundle restoration.

```kotlin
// A. Each Activity gets a new lazy delegate and constructs its own model.
private val modelA by lazy { CounterViewModel() } // 0 after rotation

// B. The new delegate looks up the model in the retained Activity store.
private val modelB: CounterViewModel by viewModels() // 5 after rotation
```

Both delegates are recreated. Only B reuses the ViewModel across rotation. A plain ViewModel does not survive process death. For the experiment, remove manual counter saving and restoration so they cannot mask the result. Compare Activity and ViewModel identities across rotation. Predictions await verification.

### CounterViewModel · first review

MainActivity reads viewModel.counter and calls increment(). Manual Bundle persistence is disabled. The compiled class exposes public setCounter(int). Delegates.observable observes writes but does not restrict them. Add a private setter after the delegate, like Swift private(set):

```kotlin
var counter: Int by Delegates.observable(0) { _, old, new ->
    Log.d("LifecycleLab", "$old → $new")
}
    private set
```

The Activity still updates the TextView manually. A debug build and one generated unit test passed. Lint reported 0 errors and 11 warnings. ViewModel retention across rotation remains to be tested.

#### Setter verification

After adding private set, the compiled class exposes public getCounter() and increment() with private setCounter(int). MainActivity has no manual counter persistence. The debug build and generated test passed. Lint reported 0 errors and 11 warnings. For the rotation experiment, log System.identityHashCode(viewModel) in each onCreate to compare the model directly across Activity instances.

### Experiment 8 · Prediction before rotation

Starting at 5, expect a new Activity identity and the same CounterViewModel identity. The retained ViewModelStore supplies the existing instance, so init should not run again and onCleared should not run during rotation. Expect 5 on screen. Compare both onCreate logs to verify.

#### Experiment 8 · Verified on 2 January 2027

PID 14565 throughout. The ViewModel initialized once at 17:19:16.035. No onCleared appeared.

| Stage | Activity | CounterViewModel | Counter |
|---|---|---|---|
| Initial portrait | 256766081 | 73495294 | 0 → 5 |
| Landscape at 17:19:29.116 | 121827400 | 73495294 | 5 → 6 on tap |
| Portrait at 17:19:44.058 | 40899813 | 73495294 | 6 |

The 5 → 6 log at 17:19:36.039 confirms the retained model held 5. Both old Activities called onSaveInstanceState, but the app no longer writes the counter there. Experiment 7 restored a saved integer into a new Activity. Experiment 8 reused the same in-memory model via the retained ViewModelStore. Neither rotation tested process death.

## Session 5 · Process death

ViewModel.onCleared() runs when the ViewModelStore clears the model, for example when the Activity finishes normally. Killing a background process does not guarantee onCleared() or Activity.onDestroy(). Never rely on either as a last chance to save data.

Prediction for returning through Recents after process death: a new Activity runs onCreate and gets a new ViewModel. Android may restore a saved Bundle even in a new process. This version no longer saves the counter, so expect 0. Experiment pending.

### Experiment 9 · Background process death

Counter 6, PID 17674, Activity hash 256766081, ViewModel hash 73495294. Home logged onPause → onStop → onSaveInstanceState. With the launcher foregrounded, ran:

```sh
adb -s emulator-5554 shell am kill --user 0 dev.learning.lifecyclelab
```

Afterward pidof returned no process and task 100 remained in Recents. No onDestroy or onCleared was logged. Identity hashes can repeat across processes. Compare PID and initialization logs on return.

#### Return through Recents · verified

Task 100 resumed in a new process (17674 → 17811). The emulator view hierarchy confirmed counterValue displayed 0, previously 6.

```text
18:52:16.519  onCreate instance: 78220171
18:52:16.519  CounterViewModel initialized, instance: 59105539
18:52:16.519  ViewModel instance: 59105539
18:52:16.617  onStart instance: 78220171
18:52:16.623  onResume instance: 78220171
```

The task survived. The in-memory ViewModelStore did not. The previous onSaveInstanceState callback logged its invocation but no longer saved the counter. The trace does not show whether a Bundle was supplied. The new ViewModel initialized its counter to 0.

### Combining a ViewModel and a saved snapshot

Keep live screen state in the ViewModel. Save only small values needed to reconstruct the screen, such as draft input, a selected ID or the counter. Reload large datasets from a repository.

Accessing a property delegated to viewModels() returns an existing model or creates one. Model availability cannot distinguish these cases. A manual approach is to initialize once per model, using a saved value if present, otherwise the default. Zero is valid data.

```kotlin
// Inside CounterViewModel
private var initialized = false

fun initializeOnce(savedCounter: Int?) {
    if (initialized) return
    counter = savedCounter ?: 0
    initialized = true
}
```

Call viewModel.initializeOnce(savedInstanceState?.getInt(COUNTER_BUNDLE_KEY, 0)) before rendering. In onSaveInstanceState, save viewModel.counter with outState.putInt under the same key. The flag belongs to the model and should not be saved.

### Task removal versus process death

In Experiment 9, task 100 remained in Recents while the process was gone. A new ViewModel can recover a saved counter through SavedStateHandle when Android restores that task. Swiping the task away discards its saved state. A fresh launch therefore starts at 0 even if the process happens to remain alive. A new Activity alone does not imply state loss.

[Android Developers · Saved State module for ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel/viewmodel-savedstate)

### Stored value versus computed property

```kotlin
var storedCounter = 0 // Own backing field

var counter: Int
    get() = savedStateHandle["counter"] ?: 0
    private set(value) {
        savedStateHandle["counter"] = value
    }
```

In Swift terminology, counter is computed. Both accessors use the handle, so counter has no backing field of its own. A lookup counts as computation. An absent key returns the fallback 0 without writing it into the handle.

### SavedStateHandle implementation review

```kotlin
var counter: Int
    get() = savedStateHandle[COUNTER_SAVED_KEY] ?: 0
    private set(value) {
        savedStateHandle[COUNTER_SAVED_KEY] = value
    }
```

The compiled class has a SavedStateHandle field, a public getter and a private setter with no separate counter field. Increment reads the handle and writes the result through the same key. MainActivity renders the model value and no longer saves it manually. Debug assembly passed, the generated test passed and lint reported 0 errors and 11 warnings. Restoration after process death still needs a runtime experiment.

### Experiment 10 · SavedStateHandle and process death

Task 104, PID 19958. ViewModel 264047788 initialized at 0. Five taps preceded rotation from Activity 256766081 to 7074822. The ViewModel identity stayed the same. No sixth tap was logged, so the likely value before Home was 5. Home triggered onStop and onSaveInstanceState at 19:50:14.645 (save). ADB am kill removed the process while task 104 remained in Recents. No further cleanup callback was logged.

Prediction: same task, new process, Activity and ViewModel, init runs again, initial and displayed values both 0.

#### Experiment 10 · Verified after reopening from Recents

```text
19:52:24.108  onCreate | taskId=104 | pid=20101 | instance=78220171
19:52:24.110  CounterViewModel initialized, instance: 151465657, initial value = 5
19:52:24.110  ViewModel instance: 151465657
19:52:24.176  onStart | taskId=104 | pid=20101 | instance=78220171
19:52:24.187  onResume | taskId=104 | pid=20101 | instance=78220171
```

The task stayed at 104. A new process, Activity and ViewModel were created. The new handle already contained 5 when init read counter, so the getter skipped the fallback 0. The emulator view hierarchy confirmed 5. Experiment 8 retained an object across rotation. Experiment 10 restored a value into a new object after process death.

### Experiment 11 · Removing the task from Recents

Task 104 (PID 20101, counter 5) logged onPause → onStop → onSaveInstanceState. At 19:55:20.409 the old ViewModel 151465657 logged onCleared. No onDestroy line appeared for that Activity in the captured trace.

```text
19:55:22.934  onCreate | taskId=105 | pid=20261 | instance=256766081
19:55:22.936  CounterViewModel initialized, instance: 73495294, initial value = 0
```

The foreground task was independently confirmed as 105 and the counter displayed 0. Experiment 10 restored 5 after a PID change with task 104 retained. Here removing task 104 discarded its saved state. The PID also changed and onCleared ran in this trial. Neither observation is guaranteed for every swipe.
