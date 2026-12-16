package com.test.kt

import android.app.Activity
import android.os.Bundle
import android.widget.Button

class MainActivity : Activity() {
    private var count = 0
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val button = Button(this)
        button.text = "Kotlin"
        button.setOnClickListener { button.text = listOf("Kotlin", "${++count}").joinToString(" ") }
        setContentView(button)
    }
}
