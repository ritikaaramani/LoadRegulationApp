package com.example.test1

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import java.io.OutputStream

class ManualControlActivity : AppCompatActivity() {

    private lateinit var thresholdEditText: EditText
    private lateinit var statusTextView: TextView
    private lateinit var buttons: List<Button>
    private val loadStatus = BooleanArray(4)

    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            updatePowerDisplay()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manual_control)

        thresholdEditText = findViewById(R.id.thresholdEditText)
        statusTextView = findViewById(R.id.statusTextView)

        buttons = listOf(
            findViewById(R.id.btnLoad1),
            findViewById(R.id.btnLoad2),
            findViewById(R.id.btnLoad3),
            findViewById(R.id.btnLoad4)
        )

        buttons.forEachIndexed { index, button ->
            button.setOnClickListener {
                loadStatus[index] = !loadStatus[index]
                updateLoad(index)
            }
        }

        findViewById<Button>(R.id.btnPriorityPage).setOnClickListener {
            startActivity(Intent(this, LoadPriorityActivity::class.java))
        }

        findViewById<Button>(R.id.btnAnalysisPage).setOnClickListener {
            startActivity(Intent(this, EnergyAnalysisActivity::class.java))
        }

        findViewById<Button>(R.id.btnLoadDurationPage).setOnClickListener {
            startActivity(Intent(this, LoadDurationActivity::class.java))
        }

        findViewById<Button>(R.id.btnCheckThreshold).setOnClickListener {
            autoCutOff()
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(updateRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(updateRunnable)
    }

    private fun updateLoad(index: Int) {
        val isOn = loadStatus[index]
        buttons[index].text = getString(
            R.string.relay_status,
            index + 1,
            if (isOn) "ON" else "OFF"
        )

        // Save relay status
        getSharedPreferences("relayPrefs", MODE_PRIVATE).edit {
            putBoolean("relay${index + 1}_on", isOn)
        }

        // Send Bluetooth command to ESP32
        val command = if (isOn) "ON${index + 1}" else "OFF${index + 1}"
        sendBluetoothCommand(command)
    }

    private fun sendBluetoothCommand(command: String) {
        try {
            val socket = BluetoothConnectionManager.socket
            if (socket != null && socket.isConnected) {
                val outputStream: OutputStream = socket.outputStream
                outputStream.write((command + "\n").toByteArray())
            } else {
                statusTextView.text = getString(R.string.bluetooth_not_connected)

            }
        } catch (e: Exception) {
            e.printStackTrace()
            statusTextView.text = getString(R.string.command_failed)

        }
    }

    private fun autoCutOff() {
        val threshold = thresholdEditText.text.toString().toFloatOrNull() ?: return
        val power = getSharedPreferences("powerPrefs", MODE_PRIVATE).getFloat("power", 0f)
        if (power <= threshold) return

        val prefs = getSharedPreferences("priorityPrefs", MODE_PRIVATE)
        val priorities = (0..3).map { it to prefs.getInt("load${it + 1}_priority", it + 1) }
        val sortedLoads = priorities.sortedByDescending { it.second }

        for ((index, _) in sortedLoads) {
            if (loadStatus[index]) {
                loadStatus[index] = false
                updateLoad(index)
                break
            }
        }

        statusTextView.text = getString(R.string.auto_cutoff_with_power, power)
    }

    private fun updatePowerDisplay() {
        val power = getSharedPreferences("powerPrefs", MODE_PRIVATE).getFloat("power", 0f)
        statusTextView.text = getString(R.string.label_power, power)
    }
}
