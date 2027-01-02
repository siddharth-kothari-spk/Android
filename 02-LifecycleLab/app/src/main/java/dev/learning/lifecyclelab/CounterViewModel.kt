package dev.learning.lifecyclelab

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle

class CounterViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    private companion object {
        const val COUNTER_SAVED_KEY = "counter"
    }

    var counter: Int
        get() = savedStateHandle[COUNTER_SAVED_KEY] ?: 0
        private set(value) {
            savedStateHandle[COUNTER_SAVED_KEY] = value
        }

    fun increment() {
        counter += 1
    }

    init {
        Log.d(
            "LifecycleLab", "CounterViewModel initialized, instance: ${
                System.identityHashCode(
                    this
                )
            }, initial value = $counter"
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