package com.example.test1

import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class LoadDurationActivity : AppCompatActivity() {

    companion object {
        // Persist load timers and start times across recreations
        val loadTimers = LongArray(4)
        val loadOnSince = LongArray(4) { -1L }
    }

    private lateinit var tvLoad1: TextView
    private lateinit var tvLoad2: TextView
    private lateinit var tvLoad3: TextView
    private lateinit var tvLoad4: TextView
    private lateinit var backButton: Button
    private lateinit var sharedPrefs: SharedPreferences

    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            updateDurations()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_load_duration)

        tvLoad1 = findViewById(R.id.tvLoad1Duration)
        tvLoad2 = findViewById(R.id.tvLoad2Duration)
        tvLoad3 = findViewById(R.id.tvLoad3Duration)
        tvLoad4 = findViewById(R.id.tvLoad4Duration)
        backButton = findViewById(R.id.btnBackToManual)

        sharedPrefs = getSharedPreferences("relayPrefs", MODE_PRIVATE)

        backButton.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        handler.post(updateRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(updateRunnable)
        persistDurations()
    }

    private fun updateDurations() {
        val now = System.currentTimeMillis()
        for (i in 0 until 4) {
            val isOn = sharedPrefs.getBoolean("relay${i + 1}_on", false)
            if (isOn) {
                if (loadOnSince[i] == -1L) {
                    loadOnSince[i] = now
                }
            } else {
                if (loadOnSince[i] != -1L) {
                    loadTimers[i] += now - loadOnSince[i]
                    loadOnSince[i] = -1L
                }
            }

            val elapsed = if (isOn && loadOnSince[i] != -1L) {
                loadTimers[i] + (now - loadOnSince[i])
            } else {
                loadTimers[i]
            }

            when (i) {
                0 -> tvLoad1.text = getString(R.string.load_1_duration, formatDuration(elapsed))
                1 -> tvLoad2.text = getString(R.string.load_2_duration, formatDuration(elapsed))
                2 -> tvLoad3.text = getString(R.string.load_3_duration, formatDuration(elapsed))
                3 -> tvLoad4.text = getString(R.string.load_4_duration, formatDuration(elapsed))
            }
        }
    }

    private fun persistDurations() {
        val now = System.currentTimeMillis()
        for (i in 0 until 4) {
            val isOn = sharedPrefs.getBoolean("relay${i + 1}_on", false)
            if (isOn && loadOnSince[i] != -1L) {
                loadTimers[i] += now - loadOnSince[i]
                loadOnSince[i] = now
            }
        }
    }

    private fun formatDuration(ms: Long): String {
        val totalSeconds = ms / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }
}
