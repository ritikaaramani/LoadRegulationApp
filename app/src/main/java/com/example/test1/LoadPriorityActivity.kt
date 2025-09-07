package com.example.test1

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoadPriorityActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_priority)

        val prefs = getSharedPreferences("priorityPrefs", MODE_PRIVATE).edit()

        val priorities = listOf<EditText>(
            findViewById(R.id.priority1),
            findViewById(R.id.priority2),
            findViewById(R.id.priority3),
            findViewById(R.id.priority4)
        )

        findViewById<Button>(R.id.btnSavePriority).setOnClickListener {
            priorities.forEachIndexed { index, editText ->
                val value = editText.text.toString().toIntOrNull() ?: return@forEachIndexed
                prefs.putInt("load${index + 1}_priority", value)
            }
            prefs.apply()
            Toast.makeText(this, "Priorities saved", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnBackToManual).setOnClickListener {
            finish()
        }
    }
}

