package com.example.test1

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private val requestPermissionsCode = 2
    private lateinit var btnConnect: Button
    private lateinit var statusTextView: TextView
    private lateinit var dataTextView: TextView
    private lateinit var btnNavigate: Button

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothSocket: BluetoothSocket? = null
    private var inputStream: InputStream? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.main_activity)

        btnConnect = findViewById(R.id.btnConnect)
        statusTextView = findViewById(R.id.statusTextView)
        dataTextView = findViewById(R.id.dataTextView)
        btnNavigate = findViewById(R.id.btnNavigate)

        val bluetoothManager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter

        btnConnect.setOnClickListener { connectToDevice() }

        btnNavigate.setOnClickListener {
            startActivity(Intent(this, ManualControlActivity::class.java))
        }
    }

    private fun connectToDevice() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                requestPermissionsCode
            )
            return
        }

        val device = bluetoothAdapter?.bondedDevices?.find {
            it.name == "ESP32_BT_NAME"
        }

        if (device == null) {
            statusTextView.text = getString(R.string.device_not_found)
            return
        }

        device.let {
            try {
                val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
                bluetoothSocket = it.createRfcommSocketToServiceRecord(uuid)
                bluetoothSocket?.connect()
                BluetoothConnectionManager.socket = bluetoothSocket

                inputStream = bluetoothSocket?.inputStream

                statusTextView.text = getString(R.string.device_connected)

                thread {
                    val reader = inputStream?.bufferedReader()
                    try {
                        while (true) {
                            val incoming = reader?.readLine() ?: break
                            runOnUiThread {
                                parseAndDisplayData(incoming)
                            }
                        }
                    } catch (e: IOException) {
                        runOnUiThread {
                            statusTextView.text = getString(R.string.bluetooth_not_supported)
                        }
                    }
                }

            } catch (e: IOException) {
                statusTextView.text = getString(R.string.connection_failed)
                e.printStackTrace()
            }
        }
    }

    private fun parseAndDisplayData(data: String) {
        Log.d("BT_DATA", "Incoming: $data")

        val parts = data.split(",")
        var voltage = 0f
        var current = 0f
        var power = 0f

        for (part in parts) {
            val (key, value) = part.split(":").map { it.trim() }
            when (key) {
                "V" -> voltage = value.toFloatOrNull() ?: 0f
                "I" -> current = value.toFloatOrNull() ?: 0f
                "P" -> power = value.toFloatOrNull() ?: 0f
            }
        }

        getSharedPreferences("powerPrefs", MODE_PRIVATE).edit {
            putFloat("voltage", voltage)
            putFloat("current", current)
            putFloat("power", power)
        }

        dataTextView.text = getString(R.string.readings_display, voltage, current, power)
    }
}