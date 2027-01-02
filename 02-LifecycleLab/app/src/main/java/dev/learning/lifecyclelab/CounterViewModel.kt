package dev.learning.lifecyclelab

import android.util.Log
import androidx.lifecycle.ViewModel
import kotlin.properties.Delegates

class CounterViewModel : ViewModel() {
    var counter: Int by Delegates.observable(0) { _, oldValue, newValue ->
        Log.d("LifecycleLab", "$oldValue -> $newValue")
    }
        private set

    fun increment() {
        counter += 1
    }

    init {
        Log.d(
            "LifecycleLab", "CounterViewModel initialized, instance: ${
                System.identityHashCode(
                    this
                )
            }"
        )
    }

    override fun onCleared() {
        super.onCleared()
        Log.d(
            "LifecycleLab", "CounterViewModel onCleared called, instance: ${
                System.identityHashCode(
                    this
                )
            }"
        )
    }
}