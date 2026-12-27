# Day 2 handoff — Idiomatic Kotlin and testing

**Suggested chat title** — Android Day 02 — Idiomatic Kotlin and JUnit

**Start here.** Day 1 is complete. Continue as Siddharth’s Android mentor. Begin with the short prediction exercise at the end of this document and wait for his answer. Skip environment setup and the Day 1 assessment. Teach one session at a time.

## Learning context

Siddharth Kothari is a lead iOS engineer with 15+ years in software engineering and 11+ years in iOS. He knows Swift, SwiftUI, Combine, Swift Concurrency, MVVM, Clean Architecture, dependency injection, XCTest and HealthKit. His Kotlin Multiplatform experience is limited to shared persistence and ViewModels. His goal is to build and debug native Android apps independently.

The plan covers 30 days at 4–5 hours per day, with one chat per day. Days 1–2 use the expense calculator. Day 3 covers Android lifecycle in LifecycleLab. Later projects are TaskManager, GitHubExplorer and WellnessTracker.

[Full 30-day roadmap (PDF)](/Users/siddharthkothari/Documents/Codex/2026-12-23/i/outputs/Android-30-Day-Plan.pdf)

## Project and repository

- All Android practice projects belong under `/Users/siddharthkothari/Documents/Projects/Android`. This directory is also an existing Git repository with other projects.
- **Day 2 working directory** — `/Users/siddharthkothari/Documents/Projects/Android/01-KotlinPlayground`. Reuse it.
- Package — `dev.learning.expenses`. Production files are under `app/src/main/java/dev/learning/expenses/`. Local tests are under `app/src/test/java/dev/learning/expenses/`.
- Last verified playground commit — `f44fe91` on `main`, committed locally. The playground was clean at handoff. Check the current state before editing. Leave unrelated RepoBrowser files and PDF changes alone. Scope Git operations to the intended project files.
- Reference files in the playground root — `Day-01-Kotlin-Notes.md` and `Day-01-Assessment.md`. Read the relevant sections if more context is needed.
- Android Studio, Android SDK, Gradle wrapper and Pixel 10 emulator were set up on macOS. Check emulator status if needed. Local JUnit tests do not require an emulator.

### Build and test from Terminal

```bash
cd /Users/siddharthkothari/Documents/Projects/Android/01-KotlinPlayground
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew --offline :app:assembleDebug :app:testDebugUnitTest
```

These tasks passed at the last review. The offline command uses cached dependencies. Report what actually ran, including any skipped or up-to-date tasks.

### What exists

| File | Current behaviour |
|---|---|
| `Expenses.kt` | Top-level functions for whole-rupee totals, display names, category normalization, parsing positive amounts and calculating remaining budgets. `calcRemainingBudget` allows a negative balance. |
| `Expense.kt` | Regular class with constructor validation, read-only core properties and mutable nullable `notes`. Computed properties, `yearlyExpense()`, `printExpenseDetails()`, constants and nullable `Expense.create()` factory. |
| `ExpenseManager.kt` | Singleton backed by a private mutable list. Provides shallow list snapshots, filtered expensive items, totals and `clear()`. |
| `MainActivity.kt` | Simple TextView and Logcat demonstration. Compose starts on Day 4. |
| `ExpensesTest.kt` | Four existing JUnit tests for totals and missing or blank display names. |

**Testing distinction.** Day 1 passed 72 separate exercise checks across four reviews (5 + 23 + 25 + 19). They were temporary verification checks. Only four JUnit tests are in the project. Day 2 should turn high-value cases into permanent tests.

## Day 1 learning record

All four exercises and corrections are complete. The oral assessment scored **77/100**.

| Topic | Score | Day 2 focus |
|---|---:|---|
| Mutability | 9/10 | A fixed reference can hold mutable data. |
| Null safety | 6/10 | Trace null, empty and whitespace-only values separately. |
| Early returns | 9/10 | Reuse `?: return null` in parsing. |
| Classes and properties | 9/10 | Separate constructor validation from later writes. |
| Objects and companions | 8/10 | Test the factory and direct constructor independently. |
| Reference semantics | 5/10 | Highest priority. Draw shared references and compare with Swift structs. |
| Equality and identity | 7/10 | Contrast `==`, `===` and generated data class equality. |
| Android build configuration | 7/10 | Briefly revisit compile, minimum and target SDKs before Day 3. |
| Collections | 8/10 | Distinguish `it` from `this` and `map` from `mapNotNull`. |
| Practical code review | 9/10 | Use code review to reinforce validation and encapsulation. |

## How to run the session

- Explain each concept with a short Swift comparison, a Kotlin example and a prediction or coding task. Focus on differences the learner can observe.
- Let Siddharth implement the first attempt. Give hints before full solutions. For an explanation request, diagnose the issue without silently completing the exercise.
- When he says “Exercise done”, inspect his actual files, build and test where possible, explain any failures with concrete inputs, and recheck corrections. Keep permanent tests separate from temporary checks.
- Ask assessment questions one at a time. Spoken answers may be transcribed imperfectly. Clarify ambiguous answers before grading. Explain corrections and track the running score.
- Keep notes and assessment questions with worked answers in separate Markdown files. Preserve user edits. Commit when requested and leave unrelated changes untouched.

## Day 2 schedule — 4 hours 40 minutes

| Session | Minutes | Practical outcome |
|---|---:|---|
| 1. Targeted revision | 20 | Predict snapshot and null-handling results, then verify them. |
| 2. Data classes | 45 | Compare a regular class with a data class. Test equality, identity, `copy()`, destructuring and nested mutable state. |
| 3. Sealed types and enums | 40 | Model categories and distinct validation results. Handle each case with an exhaustive `when`. |
| 4. Extensions | 30 | Write a nullable string extension and compare it with Swift extensions. |
| 5. Scope functions | 30 | Compare `let`, `run`, `with`, `apply` and `also` by receiver and return value. |
| 6. Collections | 40 | Parse mixed inputs, group expenses by category and calculate totals using `mapNotNull`, `groupBy`, `filter`, `sumOf` and `fold`. |
| 7. Generics and errors | 30 | Model a typed result and decide when to return null, a validation error or an exception. |
| 8. JUnit and review | 45 | Write regression tests, run the suite, review the diff and record progress. |
| **Total** | **280** | **4 h 40 min** |

Start with a small comparison type before changing the existing `Expense` class. Discuss whether mutable `notes` should participate in equality and hashing. A data class generates equality and copying from primary constructor properties. Its generated copy is shallow.

### Regression cases worth keeping

- Parse `" 250 "` as 250. Reject null, blank, `"250L"`, zero, negatives, decimals and overflow.
- Preserve overspending as a negative balance. Distinguish invalid input from a valid zero balance.
- A recurring ₹649 expense must yield ₹7,788 through both constructor and factory. The factory previously dropped the recurrence flag.
- ₹1,000 is below or at the cutoff. ₹1,001 is expensive.
- Lunch ₹250 once, Netflix ₹649 monthly and rent ₹25,000 monthly total ₹25,899 and ₹308,038 annually. Only rent is expensive.
- Clear the singleton between tests. After clearing, the manager is empty and a saved snapshot retains three entries. Editing a shared object’s notes remains visible through the snapshot.

## End-of-day handoff routine

1. Record completed exercises, outstanding issues and the latest verified build and test results.
2. Save `Day-02-Kotlin-Notes.md` and `Day-02-Assessment.md` in the playground root. Include the actual score and corrections once assessed.
3. Prepare `Day-03-Handoff.md` for the next chat with the current project state, revision priorities and first task. The planned Day 3 project is `/Users/siddharthkothari/Documents/Projects/Android/02-LifecycleLab`.
4. Report the actual commit status and any deferred tasks. Keep one chat per day.

## First message for the Day 2 mentor

Ask Siddharth to predict the three outputs below and explain which values share the same object. Let him answer before explaining or moving to the null-safety exercise. This uses the current regular `Expense` class, whose `notes` property is mutable.

```kotlin
val lunch = Expense("Lunch", 250L, notes = "Original")
val items = mutableListOf(lunch)
val snapshot = items.toList()

lunch.notes = "Updated"
items.clear()

println(items.size)
println(snapshot.size)
println(snapshot.first().notes)
```

