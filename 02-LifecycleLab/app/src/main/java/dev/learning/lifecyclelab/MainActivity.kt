package dev.learning.lifecyclelab

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.activity.viewModels

class MainActivity : AppCompatActivity() {

    private val viewModel: CounterViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logLifecycle("onCreate")
        Log.d(
            "LifecycleLab",
            "ViewModel instance: ${System.identityHashCode(viewModel)}"
        )
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)


        val counterValue = findViewById<TextView>(R.id.counterValue)
        val incrementButton = findViewById<Button>(R.id.incrementButton)

        counterValue.text = getString(R.string.counter_number, viewModel.counter)

        incrementButton.setOnClickListener {
            Log.d("LifecycleLab", "Button tapped")
            viewModel.increment()
            counterValue.text = getString(R.string.counter_number, viewModel.counter)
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
        Log.d(
            "LifecycleLab",
            "$method | " +
                    "taskId=$taskId | " +
                    "pid=${android.os.Process.myPid()} | " +
                    "instance=${System.identityHashCode(this)}"
        )
    }
}