package com.myname.routermanager

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.browser.customtabs.CustomTabsIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

data class NetworkDetails(
    val isWifiConnected: Boolean = false,
    val gatewayIp: String = "",
    val localIp: String = "",
    val dnsServers: List<String> = emptyList(),
    val linkSpeedMbps: Int = 0,
    val signalRssi: Int = 0
)

data class ConnectedDevice(
    val ip: String,
    val hostName: String,
    val isGateway: Boolean = false,
    val isCurrentDevice: Boolean = false
)

object NetworkUtils {

    fun getNetworkDetails(context: Context): NetworkDetails {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return NetworkDetails()
        val capabilities = cm.getNetworkCapabilities(network) ?: return NetworkDetails()

        if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return NetworkDetails(isWifiConnected = false)
        }

        val linkProperties = cm.getLinkProperties(network)
        var gateway = ""
        var localIp = ""
        val dnsList = mutableListOf<String>()

        if (linkProperties != null) {
            for (route in linkProperties.routes) {
                if (route.isDefaultRoute && route.gateway is Inet4Address) {
                    gateway = route.gateway?.hostAddress ?: ""
                    break
                }
            }
            for (linkAddr in linkProperties.linkAddresses) {
                if (linkAddr.address is Inet4Address) {
                    localIp = linkAddr.address.hostAddress ?: ""
                    break
                }
            }
            for (dns in linkProperties.dnsServers) {
                if (dns is Inet4Address) {
                    dns.hostAddress?.let { dnsList.add(it) }
                }
            }
        }

        var linkSpeed = 0
        var rssi = 0
        try {
            val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                capabilities.transportInfo as? WifiInfo
            } else {
                @Suppress("DEPRECATION")
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                @Suppress("DEPRECATION")
                wm.connectionInfo
            }
            if (wifiInfo != null) {
                linkSpeed = wifiInfo.linkSpeed
                rssi = wifiInfo.rssi
            }
        } catch (_: Exception) { }

        return NetworkDetails(
            isWifiConnected = true,
            gatewayIp = gateway,
            localIp = localIp,
            dnsServers = dnsList,
            linkSpeedMbps = linkSpeed,
            signalRssi = rssi
        )
    }

    fun getSignalQualityLabel(rssi: Int): String {
        if (rssi == 0) return "غير متاح"
        return when {
            rssi >= -55 -> "ممتازة ($rssi dBm)"
            rssi >= -68 -> "جيدة جداً ($rssi dBm)"
            rssi >= -78 -> "متوسطة ($rssi dBm)"
            else -> "ضعيفة ($rssi dBm)"
        }
    }

    suspend fun scanLanDevices(
        localIp: String,
        gatewayIp: String,
        onProgress: (Float) -> Unit
    ): List<ConnectedDevice> = withContext(Dispatchers.IO) {
        val parts = localIp.split(".")
        if (parts.size != 4) return@withContext emptyList()
        val subnet = "${parts[0]}.${parts[1]}.${parts[2]}"

        val semaphore = Semaphore(35)
        var completed = 0
        val lock = Any()

        val tasks = (1..254).map { host ->
            async {
                semaphore.withPermit {
                    val targetIp = "$subnet.$host"
                    val reachable = isHostAlive(targetIp)
                    synchronized(lock) {
                        completed++
                        onProgress(completed / 254f)
                    }
                    if (reachable) {
                        val hostName = try {
                            val name = InetAddress.getByName(targetIp).canonicalHostName
                            if (name == targetIp) "جهاز متصل" else name
                        } catch (_: Exception) {
                            "جهاز متصل"
                        }
                        ConnectedDevice(
                            ip = targetIp,
                            hostName = hostName,
                            isGateway = targetIp == gatewayIp,
                            isCurrentDevice = targetIp == localIp
                        )
                    } else null
                }
            }
        }

        tasks.awaitAll()
            .filterNotNull()
            .sortedWith(compareByDescending<ConnectedDevice> { it.isGateway }
                .thenByDescending { it.isCurrentDevice }
                .thenBy { it.ip.substringAfterLast(".").toIntOrNull() ?: 0 })
    }

    private fun isHostAlive(ip: String): Boolean {
        return try {
            if (InetAddress.getByName(ip).isReachable(220)) return true
            val probePorts = intArrayOf(80, 443, 62078, 53)
            for (port in probePorts) {
                if (probeTcpPort(ip, port, 140)) return true
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun probeTcpPort(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
            }
            true
        } catch (_: ConnectException) {
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun measurePing(host: String): String = withContext(Dispatchers.IO) {
        return@withContext try {
            val cleanHost = host.trim().removePrefix("http://").removePrefix("https://").substringBefore("/")
            val start = System.currentTimeMillis()
            val address = InetAddress.getByName(cleanHost)
            val reachable = address.isReachable(2500)
            val time = System.currentTimeMillis() - start
            if (reachable) {
                "نجح الاتصال بـ $cleanHost (${address.hostAddress}) - الزمن: ${time}ms"
            } else {
                val tcpStart = System.currentTimeMillis()
                val tcpAlive = probeTcpPort(address.hostAddress ?: cleanHost, 80, 2000) ||
                    probeTcpPort(address.hostAddress ?: cleanHost, 443, 2000)
                val tcpTime = System.currentTimeMillis() - tcpStart
                if (tcpAlive) {
                    "استجاب $cleanHost عبر TCP - الزمن: ${tcpTime}ms"
                } else {
                    "لم يستجب العنوان $cleanHost (انتهت المهلة)"
                }
            }
        } catch (_: Exception) {
            "تعذر الوصول إلى العنوان: تأكد من الاتصال بالإنترنت أو صحة العنوان"
        }
    }

    fun openInCustomTab(context: Context, url: String) {
        try {
            val customTabsIntent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabsIntent.launchUrl(context, Uri.parse(url))
        } catch (_: Exception) { }
    }
}
