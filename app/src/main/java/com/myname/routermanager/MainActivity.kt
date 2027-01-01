package com.myname.routermanager

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    RouterManagerApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterManagerApp() {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeWebUrl by remember { mutableStateOf<String?>(null) }
    var networkDetails by remember { mutableStateOf(NetworkUtils.getNetworkDetails(context)) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    if (activeWebUrl != null) {
        RouterWebViewScreen(
            initialUrl = activeWebUrl!!,
            onClose = { activeWebUrl = null }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مدير الراوتر الذكي", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        networkDetails = NetworkUtils.getNetworkDetails(context)
                        Toast.makeText(context, "تم تحديث بيانات الشبكة", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث")
                    }
                    IconButton(onClick = { showPrivacyDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "سياسة الخصوصية")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Router, contentDescription = null) },
                    label = { Text("الراوتر") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Devices, contentDescription = null) },
                    label = { Text("المتصلون") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    label = { Text("الموديلات") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Speed, contentDescription = null) },
                    label = { Text("الأدوات") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> HomeRouterTab(
                    details = networkDetails,
                    onRefresh = { networkDetails = NetworkUtils.getNetworkDetails(context) },
                    onOpenRouter = { url -> activeWebUrl = url },
                    onOpenCustomTab = { url -> NetworkUtils.openInCustomTab(context, url) }
                )
                1 -> DevicesScannerTab(details = networkDetails)
                2 -> ModelsDatabaseTab(onOpenIp = { ip -> activeWebUrl = "http://$ip" })
                3 -> ToolsTab(details = networkDetails)
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("حول التطبيق والخصوصية") },
            text = {
                Text(
                    "يعمل هذا التطبيق محلياً على شبكتك المنزلية فقط لمساعدتك في الوصول إلى إعدادات الراوتر وفحص الأجهزة المتصلة.\n\n" +
                    "• لا يجمع التطبيق أو يخزن أو يرسل كلمات المرور الخاصة بك إلى أي خادم خارجي.\n" +
                    "• يفتح التطبيق صفحة الإدارة الرسمية الخاصة بموديل الراوتر لعرض كافة المميزات المتوفرة في جهازك."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("حسناً") }
            }
        )
    }
}

@Composable
fun HomeRouterTab(
    details: NetworkDetails,
    onRefresh: () -> Unit,
    onOpenRouter: (String) -> Unit,
    onOpenCustomTab: (String) -> Unit
) {
    var customGateway by remember(details.gatewayIp) {
        mutableStateOf(details.gatewayIp.ifEmpty { "192.168.1.1" })
    }
    var useHttps by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (details.isWifiConnected)
                        MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (details.isWifiConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (details.isWifiConnected) "متصل بشبكة الواي فاي" else "غير متصل بالواي فاي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (details.isWifiConnected) {
                        Text("بوابة الراوتر (Gateway): ${details.gatewayIp.ifEmpty { "غير مكتشف" }}")
                        Text("عنوان جهازك (Local IP): ${details.localIp}")
                        Text("قوة الإشارة: ${NetworkUtils.getSignalQualityLabel(details.signalRssi)}")
                        if (details.linkSpeedMbps > 0) {
                            Text("سرعة الربط: ${details.linkSpeedMbps} Mbps")
                        }
                        if (details.dnsServers.isNotEmpty()) {
                            Text("DNS: ${details.dnsServers.joinToString(", ")}")
                        }
                    } else {
                        Text("يرجى الاتصال بشبكة الواي فاي الخاصة بالراوتر ثم الضغط على تحديث.")
                        OutlinedButton(onClick = onRefresh) {
                            Text("إعادة الفحص")
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("فتح إعدادات الراوتر الكاملة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "عند الدخول ستظهر لك جميع مميزات الراوتر الأصلية: تغيير الباسورد، إخفاء الشبكة، تحديد السرعة، وحظر الأجهزة.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    OutlinedTextField(
                        value = customGateway,
                        onValueChange = { customGateway = it.trim() },
                        label = { Text("عنوان الراوتر (IP أو رابط)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = useHttps, onCheckedChange = { useHttps = it })
                        Spacer(Modifier.width(8.dp))
                        Text("استخدام اتصال مشفر (HTTPS) للراوترات الحديثة")
                    }

                    val targetUrl = remember(customGateway, useHttps) {
                        val clean = customGateway.removePrefix("http://").removePrefix("https://")
                        val scheme = if (useHttps) "https://" else "http://"
                        "$scheme$clean"
                    }

                    Button(
                        onClick = { onOpenRouter(targetUrl) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = customGateway.isNotBlank()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("الدخول إلى لوحة التحكم")
                    }

                    OutlinedButton(
                        onClick = { onOpenCustomTab(targetUrl) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = customGateway.isNotBlank()
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("فتح سريع عبر المتصفح الآمن")
                    }
                }
            }
        }
    }
}

@Composable
fun DevicesScannerTab(details: NetworkDetails) {
    val scope = rememberCoroutineScope()
    var isScanning by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var devices by remember { mutableStateOf<List<ConnectedDevice>>(emptyList()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = {
                if (!isScanning && details.isWifiConnected && details.localIp.isNotEmpty()) {
                    isScanning = true
                    progress = 0f
                    scope.launch {
                        devices = NetworkUtils.scanLanDevices(
                            localIp = details.localIp,
                            gatewayIp = details.gatewayIp,
                            onProgress = { progress = it }
                        )
                        isScanning = false
                    }
                }
            },
            enabled = details.isWifiConnected && !isScanning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isScanning) "جاري فحص الشبكة..." else "فحص الأجهزة المتصلة الآن")
        }

        if (isScanning) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }

        if (!details.isWifiConnected) {
            Text("اتصل بشبكة الواي فاي أولاً لفحص الأجهزة المتصلة.", color = MaterialTheme.colorScheme.error)
        } else if (devices.isEmpty() && !isScanning) {
            Text("اضغط على زر الفحص لاكتشاف الأجهزة المتصلة بالراوتر حالياً.")
        } else {
            Text("الأجهزة المكتشفة: ${devices.size}", fontWeight = FontWeight.Bold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(devices) { device ->
                    Card {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    device.isGateway -> Icons.Default.Router
                                    device.isCurrentDevice -> Icons.Default.PhoneAndroid
                                    else -> Icons.Default.Devices
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        device.isGateway -> "الراوتر الرئيسي (${device.ip})"
                                        device.isCurrentDevice -> "جهازك الحالي (${device.ip})"
                                        else -> device.ip
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                Text(device.hostName, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModelsDatabaseTab(onOpenIp: (String) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val filtered = remember(searchQuery) {
        if (searchQuery.isBlank()) RouterModelsData.models
        else RouterModelsData.models.filter {
            it.brand.contains(searchQuery, ignoreCase = true) ||
                it.modelName.contains(searchQuery, ignoreCase = true) ||
                it.defaultIp.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("ابحث عن الشركة أو الموديل (مثال: WE, TP-Link)") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered) { item ->
                Card {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("${item.brand} — ${item.modelName}", fontWeight = FontWeight.Bold)
                        Text("الرابط الافتراضي: ${item.defaultIp}")
                        Text("المستخدم: ${item.defaultUser} | كلمة المرور: ${item.defaultPass}")
                        if (item.note.isNotEmpty()) {
                            Text(item.note, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(item.defaultUser))
                                Toast.makeText(context, "تم نسخ اسم المستخدم", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("نسخ المستخدم")
                            }
                            Button(onClick = { onOpenIp(item.defaultIp) }) {
                                Text("فتح ${item.defaultIp}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToolsTab(details: NetworkDetails) {
    val scope = rememberCoroutineScope()
    var targetHost by remember(details.gatewayIp) {
        mutableStateOf(details.gatewayIp.ifEmpty { "8.8.8.8" })
    }
    var pingResult by remember { mutableStateOf("") }
    var isPinging by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اختبار استجابة الشبكة (Ping)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = targetHost,
                    onValueChange = { targetHost = it },
                    label = { Text("العنوان (مثال: 192.168.1.1 أو 8.8.8.8)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        if (details.gatewayIp.isNotEmpty()) targetHost = details.gatewayIp
                    }) {
                        Text("عنوان الراوتر")
                    }
                    OutlinedButton(onClick = { targetHost = "8.8.8.8" }) {
                        Text("Google DNS")
                    }
                }
                Button(
                    onClick = {
                        isPinging = true
                        scope.launch {
                            pingResult = NetworkUtils.measurePing(targetHost)
                            isPinging = false
                        }
                    },
                    enabled = !isPinging && targetHost.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isPinging) "جاري الفحص..." else "بدء الاختبار")
                }
                if (pingResult.isNotEmpty()) {
                    HorizontalDivider()
                    Text(pingResult, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
