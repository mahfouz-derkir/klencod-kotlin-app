<![CDATA[package com.rsvx7.wifiaudit.ui

import android.os.Bundle
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.rsvx7.wifiaudit.R
import com.rsvx7.wifiaudit.core.CaptureEngine
import com.rsvx7.wifiaudit.core.KeyGuesser
import com.rsvx7.wifiaudit.data.GuessSource
import com.rsvx7.wifiaudit.data.KeyCandidate
import com.rsvx7.wifiaudit.data.WifiNetwork

class CaptureActivity : AppCompatActivity() {

    private lateinit var net: WifiNetwork
    private lateinit var tvLog: TextView
    private lateinit var scroll: ScrollView
    private lateinit var btnCapture: MaterialButton
    private lateinit var btnCrack: MaterialButton
    private lateinit var adapter: KeyAdapter
    private var busy = false
    private var capPath: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_capture)

        net = WifiNetwork(
            ssid = intent.getStringExtra("ssid") ?: "",
            bssid = intent.getStringExtra("bssid") ?: "00:00:00:00:00:00",
            frequency = intent.getIntExtra("freq", 2412),
            level = intent.getIntExtra("level", -60),
            capabilities = intent.getStringExtra("caps") ?: ""
        )

        tvLog = findViewById(R.id.tvLog)
        scroll = findViewById<View>(R.id.tvLog).parent as ScrollView
        btnCapture = findViewById(R.id.btnCapture)
        btnCrack = findViewById(R.id.btnCrack)

        findViewById<MaterialToolbar>(R.id.toolbar).apply {
            title = net.ssid.ifEmpty { "<مخفي>" }
            setNavigationOnClickListener { finish() }
        }

        findViewById<TextView>(R.id.tvHeader).text = buildString {
            append("BSSID  ").append(net.bssid).append('\n')
            append("الشركة  ").append(net.vendor).append('\n')
            append("الحماية ").append(net.security).append("  ·  ").append(net.band)
            append("  ·  ch").append(net.channel).append('\n')
            append("الإشارة ").append(net.level).append(" dBm (").append(net.levelLabel).append(')')
        }

        val candidates = KeyGuesser.build(net)
        adapter = KeyAdapter()
        findViewById<RecyclerView>(R.id.rvKeys).apply {
            layoutManager = LinearLayoutManager(this@CaptureActivity)
            adapter = this@CaptureActivity.adapter
        }
        adapter.submit(candidates)

        if (net.isOpen) {
            log("شبكة مفتوحة — لا تحتاج كلمة مرور")
            btnCapture.isEnabled = false
            btnCrack.isEnabled = false
        }

        log("تم توليد ${candidates.size} مرشّح محلياً")

        btnCapture.setOnClickListener {
            if (busy) return@setOnClickListener
            busy = true
            btnCapture.isEnabled = false
            btnCrack.isEnabled = false
            Thread {
                val path = CaptureEngine.capture(net) { line -> log(line) }
                capPath = path
                runOnUiThread {
                    busy = false
                    btnCapture.isEnabled = true
                    btnCrack.isEnabled = path != null
                    if (path != null) log("المصافحة جاهزة — اضغط «فك التشفير»")
                }
            }.start()
        }

        btnCrack.setOnClickListener {
            if (busy) return@setOnClickListener
            val path = capPath ?: return@setOnClickListener
            busy = true
            btnCapture.isEnabled = false
            btnCrack.isEnabled = false
            Thread {
                val key = CaptureEngine.crack(path, net, candidates) { line -> log(line) }
                runOnUiThread {
                    busy = false
                    btnCapture.isEnabled = true
                    btnCrack.isEnabled = true
                    if (key != null) {
                        log("★ المفتاح: $key")
                        val top = KeyCandidate(key, GuessSource.COMMON, 100)
                        adapter.submit(listOf(top) + candidates.filter { it.value != key })
                    } else {
                        log("✗ لم يُعثر على المفتاح في القاموس — جرّب قاموساً أكبر")
                    }
                }
            }.start()
        }
    }

    private fun log(line: String) {
        runOnUiThread {
            tvLog.append(line + "\n")
            tvLog.post { scroll.fullScroll(View.FOCUS_DOWN) }
        }
    }
}
]]>