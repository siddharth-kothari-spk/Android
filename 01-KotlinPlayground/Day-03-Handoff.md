# Day 3 · Android lifecycle in LifecycleLab

**Start here.** Continue as Siddharth’s Android mentor. Day 2 is complete. Ask only the prediction at the end of this file first, then wait. Keep each session interactive, one question at a time. Let Siddharth make the first implementation attempt. When asked to check work, inspect the actual files, build and test where possible, and explain concrete failures before offering a solution. Clarify ambiguous speech transcripts before grading.

## Learning context

Siddharth is a lead iOS engineer with 15+ years of engineering experience and 11+ years in iOS. He knows Swift, SwiftUI, Combine, Swift Concurrency, MVVM, Clean Architecture and XCTest. Use short Swift comparisons and focus on observable Android behaviour. The 30-day programme allows 4–5 hours per day. Compose starts on Day 4.

- [30-day roadmap](/Users/siddharthkothari/Documents/Codex/2026-12-23/i/outputs/Android-30-Day-Plan.pdf)
- [Day 2 notes](Day-02-Kotlin-Notes.md) and [assessment with worked examples](Day-02-Assessment.md)
- Android repository root is `/Users/siddharthkothari/Documents/Projects/Android`.
- Day 2 project is `01-KotlinPlayground`, package `dev.learning.expenses`. Keep it available for revision.
- Day 3 project is `/Users/siddharthkothari/Documents/Projects/Android/02-LifecycleLab`. It was absent at handoff. Check again before creating it. Android Studio, SDK, Gradle and a Pixel 10 emulator were configured earlier. Check current emulator status before using it.

## Verified Day 2 state

All eight sessions completed. Exercises covered nullable text, ExpenseRecord copying, category IDs and validation, extensions, scope functions, collections, generic results and local JUnit tests. The latest verified code commit is `9a77c2d` on main, pushed to origin. The final notes update, assessment and this handoff are local pending a commit request. Check git status again. Leave unrelated PDF and RepoBrowser work untouched. Commit or push only on request.

The last offline Gradle run succeeded. Three tasks executed and 38 were up-to-date, including debug assembly. JUnit reported 44 permanent passes, zero failures, errors or skips. ExpensesTest 21, ExpenseTest 15, ExpenseManagerTest 8. Temporary JVM checks are separate. Reproduce from the playground if needed.

```bash
cd /Users/siddharthkothari/Documents/Projects/Android/01-KotlinPlayground
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew --offline :app:assembleDebug :app:testDebugUnitTest
```

Optional Day 2 cleanup can wait. The validation success description lacks ₹, the scope demo covers Netflix only and its recurring summary lacks a period. The individual recurrence tests use ₹100, while the manager fixture includes recurring ₹649. A future factory test can reproduce the original ₹649 to ₹7,788 regression exactly.

## Revision priorities

Day 1 scored 77/100. Day 2 scored 70.9/100. Topics differ. Strengths include sealed types, collections after revision, error handling and test isolation. Use about 20 minutes for targeted retrieval before the lab.

1. Variance (3/10). Ask what a caller could legally pass to a consumer. Contrast an existing Producer<Car> with a Consumer<Vehicle>.
2. Scope functions (4.4/10). Trace returned values separately from property mutations. Only assignments write back.
3. Nullable extensions (5/10). Contrast a direct call with a safe call that skips the whole function.
4. Reference semantics (6/10). A generated copy shares nested references and reinitializes body properties.
5. SDKs (7.5/10). Revisit compile SDK, installation floor and target behaviour. The playground uses compile 37.1, min 24, target 37.

## Suggested Day 3 sessions

| Minutes | Practical outcome |
|---:|---|
| 20 | Targeted revision, one prediction at a time |
| 50 | Create a Views-based LifecycleLab and log Activity callbacks with one Logcat tag and an instance ID |
| 55 | Predict then observe cold launch, Home, return, Back and rotation. Compare observations with iOS scene and view controller callbacks |
| 65 | Build a visible counter. Compare a plain field, saved instance state and ViewModel across recreation |
| 45 | Explore process recreation separately from rotation. Record what survives and avoid assuming onDestroy always runs |
| 35 | Review logs, assess understanding, save worked answers and prepare Day 4 handoff |

First lab task after revision: have Siddharth instrument onCreate, onStart, onResume, onPause, onStop, onRestart and onDestroy, then predict the cold launch trace before running it. Use actual observations to guide the next scenario.

Maintain Day 3 Markdown notes progressively in LifecycleLab with relevant Kotlin snippets, expected output, Swift comparisons and observed errors. Preserve user edits. Keep assessment answers separate. Record actual builds, tests and commit status at the end.

## Opening prediction — ask and wait

```kotlin
fun String?.label(): String = this?.trim() ?: "Guest"
val name: String? = null

val a = name.label()
val b = name?.label() ?: "Unknown"
```

What are the values of a and b, and which calls enter the function body?
