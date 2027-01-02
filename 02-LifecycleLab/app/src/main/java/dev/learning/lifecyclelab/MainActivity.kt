package dev.learning.lifecyclelab

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private var counter = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logLifecycle("onCreate")
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        counter = savedInstanceState?.getInt(COUNTER_BUNDLE_KEY) ?: 0

        val counterValue = findViewById<TextView>(R.id.counterValue)
        val incrementButton = findViewById<Button>(R.id.incrementButton)

        counterValue.text = getString(R.string.counter_number, counter)

        incrementButton.setOnClickListener {
            Log.d("LifecycleLab", "Button tapped")
            counter += 1
            counterValue.text = getString(R.string.counter_number,counter)
        }
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        logLifecycle("onSaveInstanceState")
        outState.putInt(COUNTER_BUNDLE_KEY, counter)
    }

    override fun onStart() {
        super.onStart()
        logLifecycle("onStart")
    }

    override fun onResume() {
        super.onResume()
        logLifecycle("onResume")
    }

    override fun onPause() {
        super.onPause()
        logLifecycle("onPause")
    }

    override fun onStop() {
        super.onStop()
        logLifecycle("onStop")
    }

    override fun onRestart() {
        super.onRestart()
        logLifecycle("onRestart")
    }

    override fun onDestroy() {
        super.onDestroy()
        logLifecycle("onDestroy")
    }

    private fun logLifecycle(method: String) {
        Log.d("LifecycleLab", "${method} instance: ${System.identityHashCode(this)}")
    }

    companion object {
        const val COUNTER_BUNDLE_KEY = "counter"
    }
}