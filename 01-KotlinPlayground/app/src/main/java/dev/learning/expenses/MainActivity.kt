package dev.learning.expenses

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import java.math.BigDecimal

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val amounts = listOf(120L, 80L, 250L, 300)
        val name = displayName(" Sidd harth ")
        val total = totalRupees(amounts)
        val remainingBudget = remainingBudget(100, amounts)
        checkBigDecimal()
        nullSafetyMethod()
        processUser(name)
        //processUser(null)
        printName(name)
        //printName(null)
        scopeFunction()

        setContentView(TextView(this).apply {
            textSize = 22f
            setPadding(64, 160, 64, 64)
            text = "Hello, $name\n\nExpenses: $amounts\nTotal: ₹$total \n Half amount: ${total / 2}, \n Remaining budget = $remainingBudget"

            //text = "Half amount: ${total / 2}"
        })
    }
}
