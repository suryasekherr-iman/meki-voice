package com.meki.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/** Dark UI: 5 setup step + settings + live log (Latin). */
class MainActivity : AppCompatActivity() {

    private lateinit var etWake: EditText
    private lateinit var etStart: EditText
    private lateinit var etEnd: EditText
    private lateinit var spLang: Spinner
    private lateinit var swWindow: Switch
    private lateinit var swTts: Switch
    private lateinit var tvStatus: TextView
    private lateinit var tvLog: TextView
    private lateinit var svLog: ScrollView

    private val langs = listOf("en-IN", "hi-IN", "bn-IN")

    private val logListener: (String) -> Unit = { line ->
        runOnUiThread { appendLog(line) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etWake = findViewById(R.id.etWake)
        etStart = findViewById(R.id.etStart)
        etEnd = findViewById(R.id.etEnd)
        spLang = findViewById(R.id.spLang)
        swWindow = findViewById(R.id.swWindow)
        swTts = findViewById(R.id.swTts)
        tvStatus = findViewById(R.id.tvStatus)
        tvLog = findViewById(R.id.tvLog)
        svLog = findViewById(R.id.svLog)

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, langs)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spLang.adapter = adapter

        etWake.setText(Prefs.wakeName(this))
        etStart.setText(Prefs.startTime(this))
        etEnd.setText(Prefs.endTime(this))
        swWindow.isChecked = Prefs.windowOn(this)
        swTts.isChecked = Prefs.ttsOn(this)

        val idx = langs.indexOf(Prefs.lang(this))
        spLang.setSelection(if (idx >= 0) idx else 0)

        findViewById<Button>(R.id.btnPerms).setOnClickListener { askPerms() }

        findViewById<Button>(R.id.btnAcc).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            } catch (e: Exception) {
                LogBus.add("Accessibility settings nahi khuli")
            }
        }

        findViewById<Button>(R.id.btnBattery).setOnClickListener {
            try {
                val i = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                startActivity(i)
            } catch (e: Exception) {
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (e2: Exception) {
                    LogBus.add("Battery settings nahi khuli")
                }
            }
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            Prefs.setWakeName(this, etWake.text.toString())
            Prefs.setWindow(
                this,
                etStart.text.toString().ifBlank { "00:00" },
                etEnd.text.toString().ifBlank { "23:59" }
            )
            Prefs.setWindowOn(this, swWindow.isChecked)
            Prefs.setLang(this, langs[spLang.selectedItemPosition])
            Prefs.setTtsOn(this, swTts.isChecked)
            LogBus.add(
                "Save: wake=" + Prefs.wakeName(this) +
                    " lang=" + Prefs.lang(this) +
                    " window=" + (if (Prefs.windowOn(this)) "on" else "24x7") +
                    " tts=" + (if (Prefs.ttsOn(this)) "on" else "off")
            )
            refresh()
        }

        findViewById<Button>(R.id.btnStart).setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED
            ) {
                LogBus.add("Pehle mic permission do")
                askPerms()
                return@setOnClickListener
            }
            Prefs.setRunning(this, true)
            try {
                VoiceService.start(this)
            } catch (e: Exception) {
                LogBus.add("Service start nahi hui: " + (e.message ?: ""))
            }
            refresh()
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            Prefs.setRunning(this, false)
            VoiceService.stop(this)
            refresh()
        }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            LogBus.clear()
            tvLog.text = ""
        }

        tvLog.text = LogBus.all().joinToString("\n")
        refresh()
    }

    override fun onResume() {
        super.onResume()
        LogBus.listen(logListener)
        tvLog.text = LogBus.all().joinToString("\n")
        scrollLog()
        refresh()
    }

    override fun onPause() {
        LogBus.unlisten(logListener)
        super.onPause()
    }

    private fun appendLog(line: String) {
        tvLog.append(if (tvLog.text.isNullOrEmpty()) line else "\n" + line)
        scrollLog()
    }

    private fun scrollLog() {
        svLog.post { svLog.fullScroll(View.FOCUS_DOWN) }
    }

    private fun askPerms() {
        val perms = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.SEND_SMS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            LogBus.add("Saari permissions already hain")
            refresh()
            return
        }
        requestPermissions(missing.toTypedArray(), 7)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7) {
            val ok = grantResults.count { it == PackageManager.PERMISSION_GRANTED }
            LogBus.add("Permissions: " + ok + "/" + grantResults.size + " mili")
            refresh()
        }
    }

    private fun micOk(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun accessibilityOn(): Boolean {
        return try {
            val enabled = Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val target = packageName + "/" + MekiAccessibilityService::class.java.name
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabled)
            var found = false
            while (splitter.hasNext()) {
                if (splitter.next().equals(target, ignoreCase = true)) {
                    found = true
                    break
                }
            }
            found
        } catch (e: Exception) {
            false
        }
    }

    private fun batteryOk(): Boolean {
        return try {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(packageName)
        } catch (e: Exception) {
            false
        }
    }

    private fun refresh() {
        val running = Prefs.isRunning(this)
        val sb = StringBuilder()
        sb.append(if (micOk()) "[ok] Mic" else "[--] Mic")
        sb.append("   ")
        sb.append(if (accessibilityOn()) "[ok] Accessibility" else "[--] Accessibility")
        sb.append("   ")
        sb.append(if (batteryOk()) "[ok] Battery" else "[--] Battery")
        sb.append("\n")
        sb.append(if (running) "Status: chal raha hai" else "Status: band hai")
        sb.append("  ·  wake: ").append(Prefs.wakeName(this))
        sb.append("  ·  ").append(
            if (Prefs.windowOn(this)) Prefs.startTime(this) + "-" + Prefs.endTime(this) else "24x7"
        )
        sb.append("  ·  tts: ").append(if (Prefs.ttsOn(this)) "on" else "off")
        tvStatus.text = sb.toString()
    }
}
