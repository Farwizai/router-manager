package com.myname.routermanager

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.HttpAuthHandler
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RouterWebViewScreen(
    initialUrl: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var isLoading by remember { mutableStateOf(true) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var sslWarningShown by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var pendingAuthHandler by remember { mutableStateOf<HttpAuthHandler?>(null) }
    var authUser by remember { mutableStateOf("") }
    var authPass by remember { mutableStateOf("") }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("لوحة تحكم الراوتر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(currentUrl, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث")
                    }
                    IconButton(onClick = {
                        NetworkUtils.openInCustomTab(context, currentUrl)
                    }) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = "فتح في المتصفح الآمن")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                errorMessage = null
                                if (url != null) currentUrl = url
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                            }

                            override fun onReceivedHttpAuthRequest(
                                view: WebView?,
                                handler: HttpAuthHandler?,
                                host: String?,
                                realm: String?
                            ) {
                                pendingAuthHandler = handler
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.cancel()
                                isLoading = false
                                sslWarningShown = true
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    errorMessage = "تعذر تحميل الصفحة داخل التطبيق. يمكنك تجربة الفتح عبر المتصفح الآمن."
                                }
                            }
                        }
                        loadUrl(initialUrl)
                        webViewRef = this
                    }
                }
            )

            if (isLoading && loadProgress < 100) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (sslWarningShown || errorMessage != null) {
                Card(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (sslWarningShown) "الراوتر يستخدم شهادة HTTPS محلية" else "تعذر فتح الصفحة مباشرة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (sslWarningShown)
                                "لحماية بياناتك ووفق معايير الأمان، يمكنك فتح لوحة تحكم هذا الراوتر بأمان عبر نافذة المتصفح الآمن داخل التطبيق."
                            else errorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = { NetworkUtils.openInCustomTab(context, currentUrl) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("فتح عبر المتصفح الآمن")
                        }
                        if (currentUrl.startsWith("https://")) {
                            OutlinedButton(
                                onClick = {
                                    sslWarningShown = false
                                    errorMessage = null
                                    val httpUrl = currentUrl.replaceFirst("https://", "http://")
                                    currentUrl = httpUrl
                                    webViewRef?.loadUrl(httpUrl)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("تجربة الاتصال عبر HTTP")
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingAuthHandler != null) {
        AlertDialog(
            onDismissRequest = {
                pendingAuthHandler?.cancel()
                pendingAuthHandler = null
            },
            title = { Text("تسجيل الدخول للراوتر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = authUser,
                        onValueChange = { authUser = it },
                        label = { Text("اسم المستخدم") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = authPass,
                        onValueChange = { authPass = it },
                        label = { Text("كلمة المرور") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    pendingAuthHandler?.proceed(authUser, authPass)
                    pendingAuthHandler = null
                }) {
                    Text("دخول")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingAuthHandler?.cancel()
                    pendingAuthHandler = null
                }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
