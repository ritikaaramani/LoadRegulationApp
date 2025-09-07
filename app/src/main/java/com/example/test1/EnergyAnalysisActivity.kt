package com.example.test1

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter

class EnergyAnalysisActivity : AppCompatActivity() {

    companion object {
        val powerEntries = ArrayList<Entry>()
        val energyEntries = ArrayList<Entry>()
        var totalEnergy = 0.0f
        var startTime: Long = 0L
        var lastTimestamp: Long = 0L
    }

    private lateinit var tvPower: TextView
    private lateinit var tvVoltage: TextView
    private lateinit var tvCurrent: TextView
    private lateinit var tvEnergy: TextView
    private lateinit var tvBill: TextView
    private lateinit var powerChart: LineChart
    private lateinit var energyChart: LineChart
    private lateinit var btnBack: Button
    private lateinit var sharedDataPrefs: SharedPreferences

    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            updateUIFromPrefs()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_energy_analysis)

        tvPower = findViewById(R.id.tvPower)
        tvVoltage = findViewById(R.id.tvVoltage)
        tvCurrent = findViewById(R.id.tvCurrent)
        tvEnergy = findViewById(R.id.tvEnergy)
        tvBill = findViewById(R.id.tvBill)
        powerChart = findViewById(R.id.powerChart)
        energyChart = findViewById(R.id.voltageCurrentChart)
        btnBack = findViewById(R.id.btnBackToManual)

        btnBack.setOnClickListener {
            val intent = Intent(this, ManualControlActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(intent)
            finish()
        }

        sharedDataPrefs = getSharedPreferences("energyData", MODE_PRIVATE)

        // Restore saved data
        totalEnergy = sharedDataPrefs.getFloat("totalEnergy", 0f)
        startTime = sharedDataPrefs.getLong("startTime", System.currentTimeMillis())
        lastTimestamp = sharedDataPrefs.getLong("lastTimestamp", startTime)
    }

    override fun onResume() {
        super.onResume()
        handler.post(updateRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(updateRunnable)
        // Save data
        with(sharedDataPrefs.edit()) {
            putFloat("totalEnergy", totalEnergy)
            putLong("startTime", startTime)
            putLong("lastTimestamp", lastTimestamp)
            apply()
        }
    }

    private fun updateUIFromPrefs() {
        val sharedPrefs = getSharedPreferences("powerPrefs", MODE_PRIVATE)
        val power = sharedPrefs.getFloat("power", 0f)
        val voltage = sharedPrefs.getFloat("voltage", 0f)
        val current = sharedPrefs.getFloat("current", 0f)

        if (power <= 0f) return  // ⛔ skip dummy/initial values

        val now = System.currentTimeMillis()
        val elapsedTime = (now - lastTimestamp) / 3600000f
        lastTimestamp = now
        totalEnergy += (power * elapsedTime)

        val elapsedSeconds = (now - startTime) / 1000f
        powerEntries.add(Entry(elapsedSeconds, power))
        energyEntries.add(Entry(elapsedSeconds, totalEnergy))

        val (bill, fixedCharge) = calculateBill(totalEnergy)
        val totalBill = bill + fixedCharge

        tvPower.text = getString(R.string.label_power, power)
        tvVoltage.text = getString(R.string.label_voltage, voltage)
        tvCurrent.text = getString(R.string.label_current, current)
        tvEnergy.text = getString(R.string.label_energy, totalEnergy)
        tvBill.text = getString(R.string.label_bill, totalBill)

        setupChart(powerChart, getString(R.string.power_chart_description), powerEntries, Color.rgb(255, 87, 34))
        setupChart(energyChart, getString(R.string.energy_chart_description), energyEntries, Color.rgb(76, 175, 80))
    }


    private fun setupChart(chart: LineChart, description: String, entries: List<Entry>, color: Int) {
        chart.description.text = description
        chart.description.textColor = Color.WHITE
        chart.legend.textColor = Color.WHITE

        val xAxis = chart.xAxis
        xAxis.textColor = Color.WHITE
        xAxis.setDrawGridLines(true)
        xAxis.setDrawAxisLine(true)
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.granularity = 1f
        xAxis.setDrawLabels(true)
        xAxis.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return "${value.toInt()}s"
            }
        }

        val leftAxis = chart.axisLeft
        leftAxis.textColor = Color.WHITE
        leftAxis.setDrawGridLines(true)
        leftAxis.axisMinimum = Float.NaN  // Let it auto-adjust


        chart.axisRight.isEnabled = false

        val dataSet = LineDataSet(entries, description).apply {
            this.color = color
            valueTextColor = Color.WHITE
            lineWidth = 2f
            setDrawCircles(false)
        }

        chart.data = LineData(dataSet)
        chart.invalidate()
    }

    private fun calculateBill(units: Float): Pair<Float, Float> {
        return when {
            units <= 50 -> Pair(units * 4.15f, 60f)
            units <= 100 -> Pair((50 * 4.15f) + ((units - 50) * 5.60f), 60f)
            units <= 200 -> Pair((50 * 4.15f) + (50 * 5.60f) + ((units - 100) * 7.15f), 70f)
            else -> Pair((50 * 4.15f) + (50 * 5.60f) + (100 * 7.15f) + ((units - 200) * 8.20f), 100f)
        }
    }
}
