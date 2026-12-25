package dev.learning.expenses

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val amounts = listOf(120L, 80L, 250L, 300)
        val name = displayName("Siddharth")
        val total = totalRupees(amounts)
        setContentView(TextView(this).apply {
            textSize = 22f
            setPadding(64, 160, 64, 64)
            text = "Hello, $name\n\nExpenses: $amounts\nTotal: ₹$total \n Half amount: ${total / 2}"
            //text = "Half amount: ${total / 2}"
        })
    }
}
