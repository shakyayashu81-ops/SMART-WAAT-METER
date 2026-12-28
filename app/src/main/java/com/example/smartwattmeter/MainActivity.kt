package com.example.smartwattmeter

import android.app.Activity
import android.os.Bundle
import android.os.BatteryManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var watt: TextView
    private lateinit var current: TextView
    private lateinit var voltage: TextView
    private lateinit var temp: TextView
    private lateinit var level: TextView
    private lateinit var status: TextView
    private lateinit var eta: TextView
    private lateinit var health: TextView
    private lateinit var capacity: TextView
    private lateinit var charger: TextView
    private lateinit var cable: TextView
    private var lastLevel = -1
    private var lastTime = 0L
    private var levelRatePerHour = 0.0

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null) updateBattery(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = registerReceiver(batteryReceiver, filter)
        if (sticky != null) updateBattery(sticky)
    }

    override fun onDestroy() {
        try { unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(24))
            setBackgroundColor(Color.rgb(8, 13, 18))
        }
        scroll.addView(root)
        setContentView(scroll)

        text("⚡ SMART WATT METER", 25, Color.WHITE, true, Gravity.CENTER)
        text("LIVE CHARGING • BATTERY LAB", 11, Color.rgb(57,255,136), true, Gravity.CENTER)
        space(18)

        val hero = card()
        hero.addView(label("CHARGING POWER"))
        watt = value("-- W", 42, Color.rgb(57,255,136))
        hero.addView(watt)
        hero.addView(note("Estimated from Android battery current × voltage. Device support varies."))
        root.addView(hero)
        space(12)

        val grid = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        current = metric(left, "CURRENT", "-- mA")
        voltage = metric(right, "VOLTAGE", "-- V")
        temp = metric(left, "BATTERY TEMP", "-- °C")
        level = metric(right, "BATTERY LEVEL", "-- %")
        grid.addView(left); grid.addView(right); root.addView(grid)
        space(12)

        val charge = card()
        charge.addView(section("CHARGING STATUS"))
        status = value("Checking…", 18, Color.WHITE)
        charge.addView(status)
        eta = note("Estimated full-charge time: waiting for data")
        charge.addView(eta)
        root.addView(charge)
        space(12)

        val healthCard = card()
        healthCard.addView(section("BATTERY HEALTH"))
        health = value("Not reported by device", 20, Color.rgb(255,209,102))
        healthCard.addView(health)
        capacity = note("Capacity estimate: checking charge-counter support")
        healthCard.addView(capacity)
        healthCard.addView(note("Android usually does not expose true battery health/design capacity to ordinary apps. A percentage will only be shown when a reliable design-capacity reference is available."))
        root.addView(healthCard)
        space(12)

        val checks = card()
        checks.addView(section("CHARGER & CABLE CHECK"))
        charger = note("Charger: authenticity cannot be verified by phone software.")
        cable = note("Cable: authenticity cannot be verified by phone software.")
        checks.addView(charger); checks.addView(cable)
        checks.addView(note("This app can observe charging behaviour, not prove whether accessories are genuine."))
        root.addView(checks)
        space(12)
        text("SAFETY NOTE", 12, Color.rgb(57,255,136), true)
        text("If the battery becomes unusually hot, unplug the charger and let the phone cool. Readings may be unavailable or smoothed by some phones.", 12, Color.LTGRAY, false)
        space(10)
        text("SMART WATT METER • Version 1.0", 10, Color.GRAY, false, Gravity.CENTER)
    }

    private fun updateBattery(i: Intent) {
        val rawLevel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (rawLevel >= 0) (rawLevel * 100f / scale).roundToInt() else -1
        val statusCode = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val charging = statusCode == BatteryManager.BATTERY_STATUS_CHARGING ||
                statusCode == BatteryManager.BATTERY_STATUS_FULL
        val voltageMv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val tempTenths = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
        val currentUa = try { bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) } catch (_: Exception) { 0 }
        val chargeCounterUah = try { bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) } catch (_: Exception) { 0 }

        val ma = abs(currentUa) / 1000.0
        val volts = voltageMv / 1000.0
        val watts = ma * volts / 1000.0

        watt.text = if (voltageMv > 0 && currentUa != 0) String.format(Locale.getDefault(), "%.2f W", watts) else "-- W"
        current.text = if (currentUa != 0) String.format(Locale.getDefault(), "%.0f mA", ma) else "N/A"
        voltage.text = if (voltageMv > 0) String.format(Locale.getDefault(), "%.2f V", volts) else "N/A"
        temp.text = if (tempTenths >= 0) String.format(Locale.getDefault(), "%.1f °C", tempTenths / 10.0) else "N/A"
        level.text = if (pct >= 0) "$pct %" else "N/A"
        status.text = when {
            statusCode == BatteryManager.BATTERY_STATUS_FULL -> "Fully charged"
            charging -> if (plugged != 0) "Charging • power connected" else "Charging"
            plugged != 0 -> "Connected • not charging"
            else -> "Not charging"
        }

        val now = System.currentTimeMillis()
        if (pct >= 0 && lastLevel >= 0 && now > lastTime && charging && pct > lastLevel) {
            val hours = (now - lastTime) / 3600000.0
            if (hours > 0) levelRatePerHour = (pct - lastLevel) / hours
        }
        if (pct >= 0) { lastLevel = pct; lastTime = now }
        eta.text = if (charging && pct in 1..99 && levelRatePerHour > 0.2) {
            val mins = ((100 - pct) / levelRatePerHour * 60).roundToInt()
            "Estimated full-charge time: about ${mins / 60} h ${mins % 60} min (based on recent level change)"
        } else if (statusCode == BatteryManager.BATTERY_STATUS_FULL) {
            "Estimated full-charge time: 0 min"
        } else {
            "Estimated full-charge time: collecting charging-rate data"
        }

        // Charge counter is remaining charge, not a health measurement.
        capacity.text = if (chargeCounterUah > 0 && pct > 0) {
            val estimatedFullMah = chargeCounterUah / 1000.0 / (pct / 100.0)
            String.format(Locale.getDefault(), "Estimated full capacity from charge counter: %.0f mAh (not battery health)", estimatedFullMah)
        } else {
            "Capacity estimate: charge-counter data not supported by this device"
        }
        health.text = "Not reliably measurable on this phone"
        charger.text = if (charging && watts > 0) {
            String.format(Locale.getDefault(), "Charging performance: %.2f W observed. Genuine/duplicate status: cannot be confirmed.", watts)
        } else "Charger: connect power to observe charging performance."
        cable.text = if (charging && currentUa != 0) {
            "Cable: current flow detected. Cable originality cannot be confirmed."
        } else "Cable: performance check needs charging-current data."
    }

    private fun metric(parent: LinearLayout, title: String, initial: String): TextView {
        val c = card()
        c.addView(label(title))
        val v = value(initial, 23, Color.WHITE)
        c.addView(v)
        parent.addView(c)
        val lp = c.layoutParams as LinearLayout.LayoutParams
        lp.setMargins(dp(4), dp(4), dp(4), dp(4))
        c.layoutParams = lp
        return v
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setBackgroundColor(Color.rgb(19, 31, 42))
        elevation = dp(2).toFloat()
    }

    private fun section(s: String) { text(s, 13, Color.rgb(57,255,136), true) }
    private fun label(s: String) = TextView(this).apply {
        text = s; textSize = 11f; setTextColor(Color.rgb(164,184,199))
        typeface = Typeface.DEFAULT_BOLD
    }
    private fun value(s: String, size: Int, color: Int) = TextView(this).apply {
        text = s; textSize = size.toFloat(); setTextColor(color)
        typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        setPadding(0, dp(4), 0, dp(4))
    }
    private fun note(s: String) = TextView(this).apply {
        text = s; textSize = 11f; setTextColor(Color.rgb(190,203,214))
        setPadding(0, dp(5), 0, 0)
    }
    private fun text(s: String, size: Int, color: Int, bold: Boolean, gravity: Int = Gravity.START) {
        root.addView(TextView(this).apply {
            text = s; textSize = size.toFloat(); setTextColor(color); this.gravity = gravity
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(3), 0, dp(3))
        })
    }
    private fun space(h: Int) { root.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
