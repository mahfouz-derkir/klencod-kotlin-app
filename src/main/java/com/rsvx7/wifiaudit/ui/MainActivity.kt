<![CDATA[package com.rsvx7.wifiaudit.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.button.MaterialButton
import com.rsvx7.wifiaudit.R
import com.rsvx7.wifiaudit.core.Shell
import com.rsvx7.wifiaudit.data.WifiNetwork

class MainActivity : AppCompatActivity() {

    private lateinit var wifi: WifiManager
    private lateinit var adapter: NetworkAdapter
    private lateinit var tvCount: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var tvRoot: TextView

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                @Suppress("DEPRECATION")
                val ok = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
                if (ok) refreshList()
            }
        }
    }

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.all { it }) startScan() else tvEmpty.text = "الصلاحيات مرفوضة"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        tvCount = findViewById(R.id.tvCount)
        tvEmpty = findViewById(R.id.tvEmpty)
        tvRoot = findViewById(R.id.tvRoot)

        adapter = NetworkAdapter { net ->
            val i = Intent(this, CaptureActivity::class.java)
            i.putExtra("ssid", net.ssid)
            i.putExtra("bssid", net.bssid)
            i.putExtra("freq", net.frequency)
            i.putExtra("level", net.level)
            i.putExtra("caps", net.capabilities)
            startActivity(i)
        }

        findViewById<RecyclerView>(R.id.rvNetworks).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }

        findViewById<SwipeRefreshLayout>(R.id.swipe).setOnRefreshListener { scan() }
        findViewById<MaterialButton>(R.id.btnScan).setOnClickListener { scan() }

        Thread {
            val root = Shell.hasRoot()
            val tools = Shell.hasAircrack()
            runOnUiThread {
                tvRoot.text = when {
                    root && tools -> getString(R.string.root_ok)
                    root -> "root متاح — aircrack مفقود"
                    else -> getString(R.string.root_no)
                }
            }
        }.start()

        registerReceiver(receiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION))
    }

    private fun scan() {
        val perms = if (Build.VERSION.SDK_INT >= 33)
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES, Manifest.permission.ACCESS_FINE_LOCATION)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permLauncher.launch(missing.toTypedArray())
            return
        }
        startScan()
    }

    private fun startScan() {
        tvEmpty.visibility = View.GONE
        @Suppress("DEPRECATION")
        wifi.startScan()
        tvCount.text = "جارٍ المسح..."
        refreshList()
    }

    private fun refreshList() {
        @Suppress("DEPRECATION")
        val raw: List<ScanResult> = wifi.scanResults
        val list = raw
            .filter { it.SSID.isNotEmpty() }
            .map {
                WifiNetwork(
                    ssid = it.SSID,
                    bssid = it.BSSID ?: "00:00:00:00:00:00",
                    frequency = it.frequency,
                    level = it.level,
                    capabilities = it.capabilities ?: ""
                )
            }
            .distinctBy { it.key }
            .sortedByDescending { it.level }

        adapter.submit(list)
        findViewById<SwipeRefreshLayout>(R.id.swipe).isRefreshing = false
        tvCount.text = "${list.size} شبكة"
        tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(receiver) }
    }
}
]]>