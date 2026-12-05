package com.proxy.gshttp

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    themeSetting: String,
    onThemeChange: (String) -> Unit,
    isMaterialYou: Boolean,
    onMaterialYouChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val sharedPref = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
    val defaultUserAgent = "GS.HTTP/1.0"
    val appVersion = BuildConfig.VERSION_NAME

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isCompactPhone = screenWidthDp < 380

    val systemLang = Locale.getDefault().language
    val initialLang = if (systemLang == "ru") "ru" else "en"
    var currentLanguage by remember {
        mutableStateOf(sharedPref.getString("app_lang", initialLang) ?: initialLang)
    }

    var selectedTab by remember { mutableStateOf("scan") }
    var isThemeDialogOpen by remember { mutableStateOf(false) }
    var isLanguageDialogOpen by remember { mutableStateOf(false) }
    var isResponseInspectorSheetOpen by remember { mutableStateOf(false) }
    val inspectorSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var followRedirectsSetting by remember { mutableStateOf(sharedPref.getBoolean("redirects_setting", true)) }
    var requestTimeoutSetting by remember {
        mutableIntStateOf(
            try {
                sharedPref.getInt("timeout_setting_int", 10)
            } catch (_: Exception) {
                10
            }
        )
    }
    var verifySslSetting by remember { mutableStateOf(sharedPref.getBoolean("verify_ssl_setting", true)) }
    var ignoreSslErrorsSetting by remember { mutableStateOf(sharedPref.getBoolean("ignore_ssl_setting", false)) }
    var customUserAgentSetting by remember {
        mutableStateOf(sharedPref.getString("user_agent_setting", defaultUserAgent) ?: defaultUserAgent)
    }

    var urlInput by remember { mutableStateOf("") }
    var headersInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }

    var resText by remember { mutableStateOf("") }
    var safeText by remember { mutableStateOf("") }
    var responseTimeText by remember { mutableStateOf("") }
    var responseSizeText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    var responseBodyText by remember { mutableStateOf("") }
    var responseHeadersText by remember { mutableStateOf("") }
    var responseCookiesText by remember { mutableStateOf("") }
    var lastValidUrl by remember { mutableStateOf("") }

    val scanHistoryList = remember {
        val savedHistory = sharedPref.getString("scan_history_items", "") ?: ""
        val list = mutableStateListOf<String>()
        if (savedHistory.isNotEmpty()) {
            list.addAll(savedHistory.split("\n").filter { it.isNotBlank() })
        }
        list
    }

    val saveHistoryToPrefs: () -> Unit = {
        sharedPref.edit {
            putString("scan_history_items", scanHistoryList.take(50).joinToString("\n"))
        }
    }

    val httpMethods = listOf("GET", "POST", "PUT", "HEAD", "DELETE", "PATCH", "OPTIONS", "TRACE", "CONNECT")
    var selectedMethodIndex by remember { mutableIntStateOf(0) }
    val selectedMethod = httpMethods[selectedMethodIndex]

    val isDark = when (themeSetting) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val screenBg = if (isMaterialYou) MaterialTheme.colorScheme.background else if (isDark) Color(0xFF0A0A0A) else Color(0xFFFAFAFA)
    val textColorPrimary = if (isDark) Color.White else Color(0xFF1C1B1F)
    val textColorSecondary = if (isDark) Color.Gray else Color(0xFF5E5E62)
    val cardBgColor = if (isMaterialYou) MaterialTheme.colorScheme.surfaceContainer else if (isDark) Color(0xFF1A1A1A) else Color(0xFFEEEEEE)
    val lineColor = if (isDark) Color(0xFF2E2E35) else Color(0xFFD0D0D8)
    val monochromeAccent = if (isMaterialYou) MaterialTheme.colorScheme.primary else if (isDark) Color.White else Color.Black
    val monochromeOnAccent = if (isMaterialYou) MaterialTheme.colorScheme.onPrimary else if (isDark) Color.Black else Color.White
    val monochromeSecondary = if (isMaterialYou) MaterialTheme.colorScheme.secondary else if (isDark) Color(0xFF888888) else Color(0xFF666666)

    LaunchedEffect(Unit) {
        try {
            trackEvent(context, scope, "app_open")
        } catch (_: Exception) {
        }
    }

    val runScan: () -> Unit = {
        val url = urlInput.trim()
        val hasSpaces = url.contains(" ")
        val isInvalidProtocol = (url.startsWith("https:/") && !url.startsWith("https://")) ||
                (url.startsWith("http:/") && !url.startsWith("http://"))

        if (url.isEmpty() || hasSpaces || isInvalidProtocol) {
            resText = context.getString(R.string.status_error)
            safeText = context.getString(R.string.status_invalid)
            responseTimeText = ""
            responseSizeText = ""
            isLoading = false
        } else {
            try {
                trackEvent(context, scope, "run_scan_action")
            } catch (_: Exception) {
            }

            isLoading = true
            resText = ""
            safeText = ""
            responseTimeText = ""
            responseSizeText = ""
            responseBodyText = ""
            responseHeadersText = ""
            responseCookiesText = ""
            lastValidUrl = ""

            scope.launch(Dispatchers.IO) {
                val fullUrl = if (url.startsWith("http")) url else "https://$url"
                val startTimeNs = System.nanoTime()

                if (selectedMethod == "CONNECT") {
                    try {
                        val uri = URI(fullUrl)
                        val host = uri.host ?: throw IllegalArgumentException("Invalid host")
                        val port = if (uri.port != -1) uri.port else if (uri.scheme == "http") 80 else 443

                        Socket().use { socket ->
                            socket.connect(InetSocketAddress(host, port), requestTimeoutSetting * 1000)
                        }
                        val elapsedMs = (System.nanoTime() - startTimeNs) / 1_000_000

                        withContext(Dispatchers.Main) {
                            resText = "CONNECT 200"
                            safeText = "${context.getString(R.string.status_connected)} ($host:$port)"
                            responseTimeText = "$elapsedMs ms"
                            responseSizeText = "0 B"
                            lastValidUrl = fullUrl
                            responseBodyText = "TCP connection established successfully to $host:$port in $elapsedMs ms."
                            responseHeadersText = "Host: $host\nPort: $port\nProtocol: TCP"
                            responseCookiesText = context.getString(R.string.cookies_empty)
                            scanHistoryList.add(0, "[CONNECT] $host:$port -> 200 OK ($elapsedMs ms)")
                            saveHistoryToPrefs()
                        }
                    } catch (_: IllegalArgumentException) {
                        withContext(Dispatchers.Main) {
                            resText = context.getString(R.string.status_error)
                            safeText = context.getString(R.string.status_invalid)
                        }
                    } catch (_: IOException) {
                        withContext(Dispatchers.Main) {
                            resText = context.getString(R.string.status_error)
                            safeText = context.getString(R.string.status_no_server)
                        }
                    } finally {
                        withContext(Dispatchers.Main) {
                            isLoading = false
                        }
                    }

                } else {
                    try {
                        val timeoutLong = requestTimeoutSetting.toLong().coerceAtLeast(1L)
                        val clientBuilder = OkHttpClient.Builder()
                            .connectTimeout(timeoutLong, TimeUnit.SECONDS)
                            .readTimeout(timeoutLong, TimeUnit.SECONDS)
                            .followRedirects(followRedirectsSetting)
                        if (ignoreSslErrorsSetting && !verifySslSetting) {
                            try {
                                val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
                                    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
                                    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
                                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                                })
                                val sslContext = SSLContext.getInstance("TLS")
                                sslContext.init(null, trustAllCerts, SecureRandom())
                                clientBuilder.sslSocketFactory(
                                    sslContext.socketFactory,
                                    trustAllCerts[0] as X509TrustManager
                                )
                                clientBuilder.hostnameVerifier { _, _ -> true }
                            } catch (_: Exception) {
                            }
                        }

                        val activeUserAgent = customUserAgentSetting.ifBlank { defaultUserAgent }
                        val client = clientBuilder.build()
                        val requestBuilder = Request.Builder()
                            .url(fullUrl)
                            .header("User-Agent", activeUserAgent)
                        if (headersInput.isNotBlank()) {
                            headersInput.lines().forEach { line ->
                                val colonIndex = line.indexOf(':')
                                if (colonIndex > 0) {
                                    val key = line.substring(0, colonIndex).trim()
                                    val value = line.substring(colonIndex + 1).trim()
                                    if (key.isNotEmpty()) {
                                        requestBuilder.header(key, value)
                                    }
                                }
                            }
                        }
                        val trimmedBody = bodyInput.trim()
                        val isJson = trimmedBody.startsWith("{") || trimmedBody.startsWith("[")
                        val mediaType = if (isJson) {
                            "application/json; charset=utf-8".toMediaType()
                        } else {
                            "text/plain; charset=utf-8".toMediaType()
                        }
                        val requestBody = bodyInput.toByteArray(Charsets.UTF_8).toRequestBody(mediaType)
                        when (selectedMethod) {
                            "GET" -> requestBuilder.get()
                            "POST" -> requestBuilder.post(requestBody)
                            "PUT" -> requestBuilder.put(requestBody)
                            "HEAD" -> requestBuilder.head()
                            "DELETE" -> requestBuilder.delete(requestBody)
                            "PATCH" -> requestBuilder.patch(requestBody)
                            "OPTIONS" -> requestBuilder.method("OPTIONS", null)
                            "TRACE" -> requestBuilder.method("TRACE", null)
                        }
                        client.newCall(requestBuilder.build()).execute().use { response ->
                            val code = response.code
                            val bodyBytes = response.body?.bytes() ?: ByteArray(0)
                            val elapsedMs = (System.nanoTime() - startTimeNs) / 1_000_000
                            val isHttps = response.request.url.isHttps
                            val protocolLine = "${response.protocol.toString().uppercase()} $code ${response.message}"
                            val headersStr = protocolLine + "\n" + response.headers.joinToString("\n") { "${it.first}: ${it.second}" }
                            val cookiesList = response.headers("Set-Cookie")
                            val cookiesStr = if (cookiesList.isNotEmpty()) {
                                cookiesList.joinToString("\n")
                            } else {
                                context.getString(R.string.cookies_empty)
                            }
                            withContext(Dispatchers.Main) {
                                resText = "HTTP $code"
                                safeText = if (isHttps) {
                                    context.getString(R.string.status_ssl)
                                } else {
                                    context.getString(R.string.status_http)
                                }
                                responseTimeText = "$elapsedMs ms"
                                responseSizeText = formatBytesSize(bodyBytes.size.toLong())
                                lastValidUrl = fullUrl
                                responseBodyText = bodyBytes.toString(Charsets.UTF_8)
                                responseHeadersText = headersStr
                                responseCookiesText = cookiesStr
                                scanHistoryList.add(0, "[$selectedMethod] $fullUrl -> HTTP $code ($elapsedMs ms)")
                                saveHistoryToPrefs()
                            }
                        }
                    } catch (_: IllegalArgumentException) {
                        withContext(Dispatchers.Main) {
                            resText = context.getString(R.string.status_error)
                            safeText = context.getString(R.string.status_invalid)
                        }
                    } catch (_: IOException) {
                        withContext(Dispatchers.Main) {
                            resText = context.getString(R.string.status_error)
                            safeText = context.getString(R.string.status_no_server)
                        }
                    } catch (_: Exception) {
                        withContext(Dispatchers.Main) {
                            resText = context.getString(R.string.status_error)
                            safeText = context.getString(R.string.status_error)
                        }
                    } finally {
                        withContext(Dispatchers.Main) {
                            isLoading = false
                        }
                    }

                }
            }
        }
    }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }
    val exitSwipeText = stringResource(id = R.string.exit_swipe)
    BackHandler(enabled = !isThemeDialogOpen && !isLanguageDialogOpen) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastBackPressTime < 2000) {
            (context as? Activity)?.finish()
        } else {
            Toast.makeText(context, exitSwipeText, Toast.LENGTH_SHORT).show()
            lastBackPressTime = currentTime
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        AnimatedContent(
            targetState = selectedTab,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                        fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            },
            label = "main_tabs"
        ) { tab ->
            when (tab) {
                "scan" -> {
                    AndroidScanTabContent(
                        isDark = isDark,
                        isMaterialYou = isMaterialYou,
                        isCompactPhone = isCompactPhone,
                        screenBg = screenBg,
                        monochromeAccent = monochromeAccent,
                        monochromeOnAccent = monochromeOnAccent,
                        monochromeSecondary = monochromeSecondary,
                        cardBgColor = cardBgColor,
                        httpMethods = httpMethods,
                        selectedMethodIndex = selectedMethodIndex,
                        onMethodIndexChange = { selectedMethodIndex = it },
                        urlInput = urlInput,
                        onUrlInputChange = { urlInput = it },
                        headersInput = headersInput,
                        onHeadersInputChange = { headersInput = it },
                        bodyInput = bodyInput,
                        onBodyInputChange = { bodyInput = it },
                        onClearFields = {
                            urlInput = ""
                            headersInput = ""
                            bodyInput = ""
                            resText = ""
                            safeText = ""
                            responseTimeText = ""
                            responseSizeText = ""
                            lastValidUrl = ""
                        },
                        resText = resText,
                        safeText = safeText,
                        responseTimeText = responseTimeText,
                        responseSizeText = responseSizeText,
                        isLoading = isLoading,
                        lastValidUrl = lastValidUrl,
                        onOpenInspector = { isResponseInspectorSheetOpen = true },
                        onRunScan = runScan,
                        onOpenBrowser = {
                            try {
                                val browserIntent = Intent(Intent.ACTION_VIEW, lastValidUrl.toUri())
                                context.startActivity(browserIntent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    )
                }
                "history" -> {
                    HistoryScreen(
                        isDark = isDark,
                        isMaterialYou = isMaterialYou,
                        scanHistoryList = scanHistoryList,
                        cardBgColor = cardBgColor,
                        textColorPrimary = textColorPrimary,
                        monochromeAccent = monochromeAccent,
                        onClearHistory = {
                            scanHistoryList.clear()
                            saveHistoryToPrefs()
                        }
                    )
                }
                "settings" -> {
                    SettingsScreen(
                        isDark = isDark,
                        isMaterialYou = isMaterialYou,
                        onMaterialYouChange = onMaterialYouChange,
                        cardBgColor = cardBgColor,
                        textColorPrimary = textColorPrimary,
                        monochromeAccent = monochromeAccent,
                        monochromeSecondary = monochromeSecondary,
                        followRedirectsSetting = followRedirectsSetting,
                        onFollowRedirectsChange = {
                            followRedirectsSetting = it
                            sharedPref.edit { putBoolean("redirects_setting", it) }
                        },
                        requestTimeoutSetting = requestTimeoutSetting,
                        onRequestTimeoutChange = {
                            requestTimeoutSetting = it
                            sharedPref.edit { putInt("timeout_setting_int", it) }
                        },
                        verifySslSetting = verifySslSetting,
                        onVerifySslChange = {
                            verifySslSetting = it
                            sharedPref.edit { putBoolean("verify_ssl_setting", it) }
                            if (it) {
                                ignoreSslErrorsSetting = false
                                sharedPref.edit { putBoolean("ignore_ssl_setting", false) }
                            }
                        },
                        ignoreSslErrorsSetting = ignoreSslErrorsSetting,
                        onIgnoreSslChange = {
                            ignoreSslErrorsSetting = it
                            sharedPref.edit { putBoolean("ignore_ssl_setting", it) }
                            if (it) {
                                verifySslSetting = false
                                sharedPref.edit { putBoolean("verify_ssl_setting", false) }
                            }
                        },
                        customUserAgentSetting = customUserAgentSetting,
                        defaultUserAgent = defaultUserAgent,
                        onUserAgentChange = {
                            customUserAgentSetting = it
                            sharedPref.edit { putString("user_agent_setting", it) }
                        },
                        onOpenThemeScreen = { isThemeDialogOpen = true },
                        onOpenLanguageScreen = { isLanguageDialogOpen = true },
                        onClearData = {
                            scanHistoryList.clear()
                            saveHistoryToPrefs()
                            urlInput = ""
                            headersInput = ""
                            bodyInput = ""
                            resText = ""
                            safeText = ""
                            responseTimeText = ""
                            responseSizeText = ""
                            responseBodyText = ""
                            responseHeadersText = ""
                            responseCookiesText = ""
                            lastValidUrl = ""
                        }
                    )
                }
                "info" -> {
                    InfoScreen(
                        isDark = isDark,
                        isMaterialYou = isMaterialYou,
                        version = appVersion,
                        cardBgColor = cardBgColor,
                        textColorPrimary = textColorPrimary,
                        monochromeAccent = monochromeAccent,
                        uriHandler = uriHandler
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp, start = 12.dp, end = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .shadow(elevation = 10.dp, shape = CircleShape)
                    .background(color = cardBgColor, shape = CircleShape)
                    .border(1.dp, lineColor, CircleShape)
                    .padding(horizontal = if (isCompactPhone) 4.dp else 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactPhone) 2.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CapsuleNavItem(
                    icon = Icons.Default.Search,
                    label = stringResource(R.string.nav_scanner),
                    isSelected = selectedTab == "scan",
                    isMaterialYou = isMaterialYou,
                    isCompactPhone = isCompactPhone,
                    isDark = isDark,
                    textColorPrimary = textColorPrimary,
                    textColorSecondary = textColorSecondary,
                    onClick = { selectedTab = "scan" }
                )
                CapsuleNavItem(
                    icon = Icons.Default.History,
                    label = stringResource(R.string.nav_history),
                    isSelected = selectedTab == "history",
                    isMaterialYou = isMaterialYou,
                    isCompactPhone = isCompactPhone,
                    isDark = isDark,
                    textColorPrimary = textColorPrimary,
                    textColorSecondary = textColorSecondary,
                    onClick = { selectedTab = "history" }
                )
                CapsuleNavItem(
                    icon = Icons.Default.Settings,
                    label = stringResource(R.string.nav_settings),
                    isSelected = selectedTab == "settings",
                    isMaterialYou = isMaterialYou,
                    isCompactPhone = isCompactPhone,
                    isDark = isDark,
                    textColorPrimary = textColorPrimary,
                    textColorSecondary = textColorSecondary,
                    onClick = { selectedTab = "settings" }
                )
                CapsuleNavItem(
                    icon = Icons.Default.Info,
                    label = stringResource(R.string.nav_info),
                    isSelected = selectedTab == "info",
                    isMaterialYou = isMaterialYou,
                    isCompactPhone = isCompactPhone,
                    isDark = isDark,
                    textColorPrimary = textColorPrimary,
                    textColorSecondary = textColorSecondary,
                    onClick = { selectedTab = "info" }
                )
            }
        }
        if (isResponseInspectorSheetOpen) {
            ResponseInspectorSheet(
                version = appVersion,
                sheetState = inspectorSheetState,
                isDark = isDark,
                isMaterialYou = isMaterialYou,
                bgColor = cardBgColor,
                textColorPrimary = textColorPrimary,
                textColorSecondary = textColorSecondary,
                lineColor = lineColor,
                monochromeAccent = monochromeAccent,
                monochromeOnAccent = monochromeOnAccent,
                lastValidUrl = lastValidUrl,
                responseBodyText = responseBodyText,
                responseHeadersText = responseHeadersText,
                responseCookiesText = responseCookiesText,
                onDismiss = { isResponseInspectorSheetOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isThemeDialogOpen,
            enter = fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it },
            exit = fadeOut(tween(250)) + slideOutHorizontally(tween(250)) { it }
        ) {
            BackHandler(enabled = isThemeDialogOpen) { isThemeDialogOpen = false }
            ThemeSelectionScreen(
                themeSetting = themeSetting,
                isDark = isDark,
                isMaterialYou = isMaterialYou,
                cardBgColor = cardBgColor,
                textColorPrimary = textColorPrimary,
                monochromeAccent = monochromeAccent,
                containerColor = screenBg,
                onThemeSelected = {
                    onThemeChange(it)
                    isThemeDialogOpen = false
                },
                onBackClick = { isThemeDialogOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isLanguageDialogOpen,
            enter = fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it },
            exit = fadeOut(tween(250)) + slideOutHorizontally(tween(250)) { it }
        ) {
            BackHandler(enabled = isLanguageDialogOpen) { isLanguageDialogOpen = false }
            LanguageSelectionScreen(
                isDark = isDark,
                isMaterialYou = isMaterialYou,
                cardBgColor = cardBgColor,
                textColorPrimary = textColorPrimary,
                monochromeAccent = monochromeAccent,
                containerColor = screenBg,
                currentLanguage = currentLanguage,
                onLanguageSelected = { selectedLang ->
                    sharedPref.edit { putString("app_lang", selectedLang) }
                    currentLanguage = selectedLang
                    isLanguageDialogOpen = false
                    (context as? Activity)?.recreate()
                },
                onBackClick = { isLanguageDialogOpen = false }
            )
        }
    }
}
@Composable
private fun CapsuleNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    isMaterialYou: Boolean,
    isCompactPhone: Boolean,
    isDark: Boolean,
    textColorPrimary: Color,
    textColorSecondary: Color,
    onClick: () -> Unit
) {
    val activeBg = when {
        isMaterialYou -> MaterialTheme.colorScheme.secondaryContainer
        isDark -> Color.White.copy(alpha = 0.14f)
        else -> Color.Black.copy(alpha = 0.08f)
    }
    val activeContent = when {
        isMaterialYou -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> textColorPrimary
    }
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) activeBg else Color.Transparent,
            contentColor = if (isSelected) activeContent else textColorSecondary
        ),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = if (isCompactPhone) 9.dp else 13.dp, vertical = 6.dp),
        elevation = null
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(if (isCompactPhone) 18.dp else 20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = if (isCompactPhone) 9.sp else 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
@Composable
private fun AndroidScanTabContent(
    isDark: Boolean,
    isMaterialYou: Boolean,
    isCompactPhone: Boolean,
    screenBg: Color,
    monochromeAccent: Color,
    monochromeOnAccent: Color,
    monochromeSecondary: Color,
    cardBgColor: Color,
    httpMethods: List<String>,
    selectedMethodIndex: Int,
    onMethodIndexChange: (Int) -> Unit,
    urlInput: String,
    onUrlInputChange: (String) -> Unit,
    headersInput: String,
    onHeadersInputChange: (String) -> Unit,
    bodyInput: String,
    onBodyInputChange: (String) -> Unit,
    onClearFields: () -> Unit,
    resText: String,
    safeText: String,
    responseTimeText: String,
    responseSizeText: String,
    isLoading: Boolean,
    lastValidUrl: String,
    onOpenInspector: () -> Unit,
    onRunScan: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    val selectedMethod = httpMethods[selectedMethodIndex]
    val showHeadersField = selectedMethod != "CONNECT"
    val showBodyField = selectedMethod in listOf("POST", "PUT", "DELETE", "PATCH")
    val hasAnyInput = urlInput.isNotEmpty() || headersInput.isNotEmpty() || bodyInput.isNotEmpty()
    val sidePadding = if (isCompactPhone) 14.dp else 20.dp
    val fieldShape = if (isMaterialYou) RoundedCornerShape(18.dp) else RoundedCornerShape(12.dp)
    val buttonShape = if (isMaterialYou) CircleShape else RoundedCornerShape(14.dp)
    var isScanPressed by remember { mutableStateOf(false) }
    val scanScale by animateFloatAsState(
        targetValue = if (isScanPressed) 0.94f else 1.0f,
        animationSpec = spring(stiffness = 450f, dampingRatio = 0.75f),
        label = "scan_scale"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (lastValidUrl.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = sidePadding, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenInspector,
                    shape = buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMaterialYou) MaterialTheme.colorScheme.secondaryContainer else monochromeAccent,
                        contentColor = if (isMaterialYou) MaterialTheme.colorScheme.onSecondaryContainer else monochromeOnAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_search_data),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = sidePadding, end = sidePadding, bottom = 215.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedMethodIndex,
                containerColor = Color.Transparent,
                contentColor = monochromeAccent,
                edgePadding = 0.dp,
                divider = {},
                indicator = { tabPositions ->
                    if (selectedMethodIndex < tabPositions.size) {
                        Box(
                            modifier = Modifier
                                .tabIndicatorOffset(tabPositions[selectedMethodIndex])
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(monochromeAccent)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                httpMethods.forEachIndexed { index, method ->
                    val isSelected = selectedMethodIndex == index
                    val tabTextColor = when {
                        isSelected -> monochromeAccent
                        else -> Color.Gray.copy(alpha = 0.6f)
                    }
                    Tab(
                        selected = isSelected,
                        onClick = { onMethodIndexChange(index) },
                        text = {
                            Text(
                                text = method,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tabTextColor
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlInputChange,
                label = { Text("URL") },
                placeholder = {
                    Text(
                        text = stringResource(R.string.placeholder_url),
                        color = Color.Gray.copy(alpha = 0.6f)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = fieldShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = if (isDark) Color.White else Color.Black,
                    unfocusedTextColor = if (isDark) Color.White else Color.Black,
                    focusedBorderColor = monochromeAccent,
                    unfocusedBorderColor = monochromeSecondary.copy(alpha = 0.5f),
                    focusedLabelColor = monochromeAccent
                ),
                textStyle = TextStyle(fontSize = 15.sp)
            )
            if (showHeadersField) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = headersInput,
                    onValueChange = onHeadersInputChange,
                    label = { Text("Headers") },
                    placeholder = {
                        Text(
                            text = "Key: Value",
                            color = Color.Gray.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    shape = fieldShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = if (isDark) Color.White else Color.Black,
                        unfocusedTextColor = if (isDark) Color.White else Color.Black,
                        focusedBorderColor = monochromeAccent,
                        unfocusedBorderColor = monochromeSecondary.copy(alpha = 0.5f),
                        focusedLabelColor = monochromeAccent
                    ),
                    textStyle = TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                )
            }
            if (showBodyField) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = bodyInput,
                    onValueChange = onBodyInputChange,
                    label = { Text("Request Body (JSON / Text)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    shape = fieldShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = if (isDark) Color.White else Color.Black,
                        unfocusedTextColor = if (isDark) Color.White else Color.Black,
                        focusedBorderColor = monochromeAccent,
                        unfocusedBorderColor = monochromeSecondary.copy(alpha = 0.5f),
                        focusedLabelColor = monochromeAccent
                    ),
                    textStyle = TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                )
            }
            if (hasAnyInput) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onClearFields, shape = buttonShape) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = stringResource(R.string.btn_clear_fields),
                            tint = monochromeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_clear_fields),
                            color = monochromeAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (resText.isNotEmpty()) {
                val badgeShape = if (isMaterialYou) CircleShape else RoundedCornerShape(8.dp)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = if (isMaterialYou) RoundedCornerShape(24.dp) else RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(badgeShape)
                                    .background(monochromeAccent.copy(alpha = 0.15f))
                                    .border(1.dp, monochromeAccent.copy(alpha = 0.4f), badgeShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = resText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = monochromeAccent
                                )
                            }
                            if (safeText.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(badgeShape)
                                        .background(monochromeSecondary.copy(alpha = 0.15f))
                                        .border(1.dp, monochromeSecondary.copy(alpha = 0.4f), badgeShape)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = safeText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = monochromeSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (responseTimeText.isNotEmpty() || responseSizeText.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (responseTimeText.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(badgeShape)
                                            .background(monochromeSecondary.copy(alpha = 0.12f))
                                            .border(1.dp, monochromeSecondary.copy(alpha = 0.3f), badgeShape)
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = responseTimeText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = monochromeSecondary
                                        )
                                    }
                                }
                                if (responseSizeText.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(badgeShape)
                                            .background(monochromeSecondary.copy(alpha = 0.12f))
                                            .border(1.dp, monochromeSecondary.copy(alpha = 0.3f), badgeShape)
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = responseSizeText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = monochromeSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp, start = sidePadding, end = sidePadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (resText.isNotEmpty() && lastValidUrl.isNotEmpty()) {
                Button(
                    onClick = onOpenBrowser,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cardBgColor,
                        contentColor = monochromeAccent
                    ),
                    shape = buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_open_browser),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = monochromeAccent,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(32.dp)
                    )
                }
            } else {
                AnimatedButton(
                    text = stringResource(R.string.btn_scan),
                    textColor = monochromeOnAccent,
                    bgColor = monochromeAccent,
                    scale = scanScale,
                    onPressDown = { isScanPressed = true },
                    onPressUp = { isScanPressed = false },
                    onClick = onRunScan
                )
            }
        }
    }
}
private fun formatBytesSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}