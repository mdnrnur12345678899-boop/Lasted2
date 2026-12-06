package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.Keep
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppProxyEngine
import com.example.data.CheckerProfileManager
import com.example.data.IntegrityGuard
import com.example.data.LinkGuard
import com.example.data.NoticeItem
import com.example.data.NoticeManager
import com.example.data.OtpManager
import com.example.data.Z
import com.example.data.copyToClipboard
import com.example.service.BackgroundPollingEngine
import com.example.ui.components.BackgroundActiveWebView
import com.example.ui.components.ControlPanel
import com.example.ui.components.RcDialogsHost
import com.example.ui.components.RcDrawerContent
import com.example.ui.theme.LocalRcPalette
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ActiveDialog
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WebCommand
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    private var pendingCsvExportData: String? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    private val photoPickerLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val results = if (uri != null) arrayOf(uri) else null
            fileUploadCallback?.onReceiveValue(results)
            fileUploadCallback = null
        }

    private val customPpFolderPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
            if (treeUri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {}
                viewModel.onCustomPpFolderSelected(treeUri.toString())
            }
        }

    private val createCsvLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            val data = pendingCsvExportData
            pendingCsvExportData = null
            if (uri != null && data != null) {
                try {
                    contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(data.toByteArray())
                    }
                    Toast.makeText(this, "🎉 CSV ডাউনলোড সফল!", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "❌ ডাউনলোড ব্যর্থ: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentAction(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.CREATED)
            val otpHistory by OtpManager.records.collectAsStateWithLifecycle()
            val notices by NoticeManager.notices.collectAsStateWithLifecycle()
            val unreadNoticeCount by NoticeManager.unreadCount.collectAsStateWithLifecycle()
            val noticeError by NoticeManager.errorStatus.collectAsStateWithLifecycle()

            MyApplicationTheme(darkTheme = state.isDarkTheme) {
                RcCreateFbApp(
                    viewModel = viewModel,
                    state = state,
                    otpHistory = otpHistory,
                    notices = notices,
                    unreadNoticeCount = unreadNoticeCount,
                    noticeError = noticeError,
                    onRequestFileChooser = { callback ->
                        fileUploadCallback?.onReceiveValue(null)
                        fileUploadCallback = callback
                        try {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                            true
                        } catch (_: Exception) {
                            false
                        }
                    },
                    onExportCsv = { csvData ->
                        exportCsvSafely(csvData)
                    },
                    onPickCustomPpFolder = {
                        try {
                            customPpFolderPickerLauncher.launch(null)
                        } catch (_: Exception) {
                            viewModel.showToast("❌ ফাইল ম্যানেজার খোলা যায়নি!")
                        }
                    }
                )
            }
        }

        Thread {
            IntegrityGuard.verifyOrCrash(applicationContext)
        }.start()
        window.decorView.post {
            requestPostNotificationsIfNeeded()
            startOtpBackgroundService()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentAction(intent)
    }

    override fun onResume() {
        super.onResume()
        startOtpBackgroundService()
        viewModel.refreshAppStatus()
        flushPendingOtpClipboard()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            flushPendingOtpClipboard()
        }
    }

    private fun handleIntentAction(intent: Intent?) {
        if (intent?.getBooleanExtra(BackgroundPollingEngine.EXTRA_OPEN_NOTICES, false) == true) {
            intent.removeExtra(BackgroundPollingEngine.EXTRA_OPEN_NOTICES)
            viewModel.openNoticesDialogFromNotification()
        }
    }

    private fun flushPendingOtpClipboard() {
        val pendingOtp = OtpManager.consumePendingAutoCopyOtp(this)
        if (!pendingOtp.isNullOrEmpty()) {
            copyToClipboard(this, "OTP_CODE", pendingOtp, showToast = false)
            Toast.makeText(this, "✅ OTP Auto-Copied: $pendingOtp", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                try {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Exception) {}
            }
        }
    }

    private fun startOtpBackgroundService() {
        OtpForegroundService.ensureRunning(this)
    }

    private fun exportCsvSafely(csvData: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val resolver = contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "RC_ACCOUNTS_${System.currentTimeMillis()}.csv")
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/RCFILE")
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { it.write(csvData.toByteArray()) }
                    Toast.makeText(
                        this,
                        "🎉 ডাউনলোড সফল!\nপাথ: Downloads/RCFILE/",
                        Toast.LENGTH_LONG
                    ).show()
                    return
                }
            } catch (_: Exception) {}
        }
        pendingCsvExportData = csvData
        createCsvLauncher.launch("RC_ACCOUNTS.csv")
    }
}

private fun applyFacebookLocaleCookies(locale: String) {
    val cm = CookieManager.getInstance()
    cm.setAcceptCookie(true)
    val cookieVal = "locale=$locale; path=/; domain=${Z.FB_COOKIE_DOMAIN}"
    cm.setCookie(Z.FACEBOOK_ROOT_URL, cookieVal)
    cm.setCookie(Z.FACEBOOK_MOBILE_URL, cookieVal)
    cm.setCookie(Z.FACEBOOK_LIMITED_ROOT_URL, cookieVal)
    cm.flush()
}

private fun readMergedFacebookCookies(): String? {
    val cm = CookieManager.getInstance()
    val merged = LinkedHashMap<String, String>()
    listOf(Z.FACEBOOK_ROOT_URL, Z.FACEBOOK_MOBILE_URL, Z.FACEBOOK_LIMITED_ROOT_URL).forEach { url ->
        val raw = cm.getCookie(url)
        if (!raw.isNullOrBlank()) {
            raw.split(";").forEach { part ->
                val trimmed = part.trim()
                val eq = trimmed.indexOf('=')
                if (eq > 0) {
                    val key = trimmed.substring(0, eq).trim()
                    val value = trimmed.substring(eq + 1).trim()
                    if (key.isNotEmpty() && (!merged.containsKey(key) || value.isNotEmpty())) {
                        merged[key] = "$key=$value"
                    }
                }
            }
        }
    }
    return if (merged.isEmpty()) null else merged.values.joinToString("; ")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RcCreateFbApp(
    viewModel: MainViewModel,
    state: com.example.viewmodel.MainUiState,
    otpHistory: List<com.example.data.OtpRecord>,
    notices: List<NoticeItem>,
    unreadNoticeCount: Int,
    noticeError: String,
    onRequestFileChooser: (ValueCallback<Array<Uri>>?) -> Boolean,
    onExportCsv: (String) -> Unit,
    onPickCustomPpFolder: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalRcPalette.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var mainWebView by remember { mutableStateOf<BackgroundActiveWebView?>(null) }
    val bgWebViews = remember { arrayOf<BackgroundActiveWebView?>(null, null, null) }
    var twoFaWebView by remember { mutableStateOf<BackgroundActiveWebView?>(null) }
    var autoPpWebView by remember { mutableStateOf<BackgroundActiveWebView?>(null) }
    var mountMainWebView by remember { mutableStateOf(false) }
    var isMainWebLoading by remember { mutableStateOf(true) }
    var hasMainWebCommitted by remember { mutableStateOf(false) }
    var mountAuxWebViews by remember { mutableStateOf(false) }
    var mountBgSlot0 by remember { mutableStateOf(false) }
    var mountBgSlot1 by remember { mutableStateOf(false) }
    var mountBgSlot2 by remember { mutableStateOf(false) }
    var mainWebViewGen by remember { mutableIntStateOf(0) }
    var bgWebView0Gen by remember { mutableIntStateOf(0) }
    var bgWebView1Gen by remember { mutableIntStateOf(0) }
    var bgWebView2Gen by remember { mutableIntStateOf(0) }
    var twoFaWebViewGen by remember { mutableIntStateOf(0) }
    var autoPpWebViewGen by remember { mutableIntStateOf(0) }
    var mainCrashCount by remember { mutableIntStateOf(0) }
    val bgCrashCounts = remember { intArrayOf(0, 0, 0) }
    var lastMainUrl by remember { mutableStateOf<String?>(null) }
    var pendingMainUrl by remember { mutableStateOf<String?>(null) }
    val pendingBgUrls = remember { arrayOf<String?>(null, null, null) }
    val bgSlotCmdTokens = remember { longArrayOf(0L, 0L, 0L) }
    val bgSlotFormReady = remember { booleanArrayOf(false, false, false) }
    var pendingTwoFaUrl by remember { mutableStateOf<String?>(null) }
    var pendingAutoPpUrl by remember { mutableStateOf<String?>(null) }
    var autoPpActiveLoadUrl by remember { mutableStateOf<String?>(null) }
    var isAppInBackground by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun wakeAllActiveAutomations(uiState: com.example.viewmodel.MainUiState) {
        if (uiState.isFbAutomationFlowActive) {
            mainWebView?.apply {
                wakeForBackground()
                evaluateJavascript("if(window.fbAutoPulse){window.fbAutoPulse();}", null)
            }
        }
        if (uiState.isTwoFaTabOpen) {
            twoFaWebView?.apply {
                wakeForBackground()
                evaluateJavascript("if(window.twoFaPulse){window.twoFaPulse();}", null)
            }
        }
        if (uiState.isAutoPpTabOpen) {
            autoPpWebView?.apply {
                wakeForBackground()
                evaluateJavascript("if(window.autoPpPulse){window.autoPpPulse();}", null)
            }
        }
        if (uiState.isVerifyingNumber) {
            for (slot in 0..2) {
                bgWebViews[slot]?.apply {
                    wakeForBackground()
                    evaluateJavascript("if(window.bgCheckPulse){window.bgCheckPulse();}", null)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        // Wait 1 frame + mark drawn so ControlPanel renders immediately without any black pause
        androidx.compose.runtime.withFrameNanos { }
        try { (context as? ComponentActivity)?.reportFullyDrawn() } catch (_: Throwable) {}
        while (!viewModel.uiState.value.isInitialPrefsLoaded) {
            kotlinx.coroutines.yield()
        }
        kotlinx.coroutines.delay(90L)
        mountMainWebView = true
        kotlinx.coroutines.delay(320L)
        mountAuxWebViews = true
        kotlinx.coroutines.delay(220L)
        mountBgSlot0 = true
        kotlinx.coroutines.delay(220L)
        mountBgSlot1 = true
        kotlinx.coroutines.delay(220L)
        mountBgSlot2 = true
    }

    LaunchedEffect(twoFaWebView, state.isDarkTheme) {
        twoFaWebView?.setBackgroundColor(
            if (state.isDarkTheme) android.graphics.Color.parseColor("#0F172A")
            else android.graphics.Color.WHITE
        )
    }

    LaunchedEffect(mainWebView, state.isDarkTheme) {
        mainWebView?.setBackgroundColor(
            if (state.isDarkTheme) android.graphics.Color.parseColor("#0F172A")
            else android.graphics.Color.WHITE
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppInBackground = false
                    wakeAllActiveAutomations(viewModel.uiState.value)
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppInBackground = true
                    val snapshot = viewModel.uiState.value
                    wakeAllActiveAutomations(snapshot)
                    val hasAnyActive = snapshot.isFbAutomationFlowActive ||
                        snapshot.isTwoFaTabOpen ||
                        snapshot.isAutoPpTabOpen ||
                        snapshot.isVerifyingNumber ||
                        AppProxyEngine.runtimeState.value.isConnected
                    if (hasAnyActive) {
                        OtpForegroundService.ensureRunning(context)
                        val handler = android.os.Handler(android.os.Looper.getMainLooper())
                        handler.postDelayed({
                            wakeAllActiveAutomations(viewModel.uiState.value)
                        }, 140L)
                        handler.postDelayed({
                            wakeAllActiveAutomations(viewModel.uiState.value)
                        }, 450L)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(
        enabled = drawerState.isOpen ||
            state.isTwoFaTabOpen ||
            (mainWebView?.canGoBack() == true)
    ) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            state.isTwoFaTabOpen -> viewModel.closeTwoFaTab()
            mainWebView?.canGoBack() == true -> mainWebView?.goBack()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.webCommands.collect { cmd ->
            when (cmd) {
                is WebCommand.LoadMainUrl -> {
                    val wv = mainWebView
                    if (wv != null) {
                        pendingMainUrl = null
                        isMainWebLoading = true
                        wv.wakeForBackground()
                        wv.loadUrl(cmd.url)
                    } else {
                        pendingMainUrl = cmd.url
                    }
                }
                WebCommand.ReloadMain -> {
                    mainWebView?.reload()
                    viewModel.showToast("Refreshed")
                }
                WebCommand.GoBackMain -> {
                    val wv = mainWebView
                    if (wv != null && wv.canGoBack()) {
                        wv.goBack()
                    } else {
                        wv?.reload()
                    }
                }
                is WebCommand.EvalMainJs -> mainWebView?.apply {
                    if (isAppInBackground) wakeForBackground()
                    evaluateJavascript(cmd.script, null)
                }
                is WebCommand.SetUserAgent -> mainWebView?.settings?.userAgentString = cmd.ua
                is WebCommand.ApplyFbLocale -> {
                    applyFacebookLocaleCookies(cmd.locale)
                    if (cmd.reloadCurrent) {
                        val current = mainWebView?.url
                        if (current != null && current.contains(Z.FB_LIMITED_REG_PATH)) {
                            mainWebView?.loadUrl("${Z.FACEBOOK_REG_URL}locale=${cmd.locale}")
                        } else {
                            mainWebView?.reload()
                        }
                    }
                }
                is WebCommand.ClearSession -> {
                    for (slot in 0..2) {
                        bgSlotFormReady[slot] = false
                        pendingBgUrls[slot] = null
                        bgWebViews[slot]?.apply {
                            stopLoading()
                            clearCache(true)
                            clearFormData()
                            clearHistory()
                            loadUrl("about:blank")
                        }
                    }
                    twoFaWebView?.apply {
                        stopLoading()
                        clearCache(true)
                        clearFormData()
                        clearHistory()
                        loadUrl("about:blank")
                    }
                    pendingAutoPpUrl = null
                    autoPpActiveLoadUrl = null
                    autoPpWebView?.apply {
                        stopLoading()
                        clearCache(true)
                        clearFormData()
                        clearHistory()
                        loadUrl("about:blank")
                    }
                    try {
                        WebStorage.getInstance().deleteAllData()
                    } catch (_: Exception) {}
                    val cm = CookieManager.getInstance()
                    cm.removeAllCookies {
                        cm.flush()
                        applyFacebookLocaleCookies(state.fbLocale)
                        mainWebView?.apply {
                            stopLoading()
                            settings.userAgentString = cmd.newUserAgent
                            clearCache(true)
                            clearFormData()
                            clearHistory()
                            val freshUrl = "${Z.FACEBOOK_MOBILE_URL}?locale=${state.fbLocale}"
                            lastMainUrl = freshUrl
                            loadUrl(freshUrl)
                        }
                    }
                }
                is WebCommand.PrewarmBgSlot -> {
                    val idx = cmd.slotIndex.coerceIn(0, 2)
                    val token = ++bgSlotCmdTokens[idx]
                    bgSlotFormReady[idx] = false
                    pendingBgUrls[idx] = null
                    when (idx) {
                        0 -> mountBgSlot0 = true
                        1 -> mountBgSlot1 = true
                        else -> mountBgSlot2 = true
                    }
                    val target = bgWebViews[idx]
                    if (target != null) {
                        target.wakeForBackground()
                        CheckerProfileManager.clearBrowserSlotData(target, idx, clearDiskCache = false) {
                            if (bgSlotCmdTokens[idx] == token) {
                                target.loadUrl(cmd.url)
                            }
                        }
                    } else {
                        pendingBgUrls[idx] = cmd.url
                    }
                }
                is WebCommand.ClearAndLoadBgCheck -> {
                    val idx = cmd.slotIndex.coerceIn(0, 2)
                    val token = ++bgSlotCmdTokens[idx]
                    when (idx) {
                        0 -> mountBgSlot0 = true
                        1 -> mountBgSlot1 = true
                        else -> mountBgSlot2 = true
                    }
                    val target = bgWebViews[idx]
                    if (target != null) {
                        target.wakeForBackground()
                        pendingBgUrls[idx] = null
                        if (!cmd.clearCache && bgSlotFormReady[idx]) {
                            // Standby identify form is already clean & loaded -> submit immediately (0ms load)
                            bgSlotFormReady[idx] = false
                            viewModel.onBgSlotPrewarmedReady(idx)
                        } else {
                            bgSlotFormReady[idx] = false
                            CheckerProfileManager.clearBrowserSlotData(target, idx, clearDiskCache = cmd.clearCache) {
                                if (bgSlotCmdTokens[idx] == token) {
                                    target.loadUrl(cmd.url)
                                }
                            }
                        }
                    } else {
                        bgSlotFormReady[idx] = false
                        pendingBgUrls[idx] = cmd.url
                    }
                }
                is WebCommand.EvalBgJs -> {
                    val idx = cmd.slotIndex.coerceIn(0, 2)
                    bgWebViews[idx]?.apply {
                        if (isAppInBackground) wakeForBackground()
                        evaluateJavascript(cmd.script, null)
                    }
                }
                is WebCommand.StopBgCheck -> {
                    val idx = cmd.slotIndex.coerceIn(0, 2)
                    val token = ++bgSlotCmdTokens[idx]
                    bgSlotFormReady[idx] = false
                    pendingBgUrls[idx] = null
                    val target = bgWebViews[idx]
                    if (target != null) {
                        CheckerProfileManager.clearBrowserSlotData(target, idx, clearDiskCache = false) {
                            if (bgSlotCmdTokens[idx] == token) {
                                target.loadUrl("about:blank")
                            }
                        }
                    }
                }
                WebCommand.StopAllBgChecks -> {
                    for (slot in 0..2) {
                        val token = ++bgSlotCmdTokens[slot]
                        bgSlotFormReady[slot] = false
                        pendingBgUrls[slot] = null
                        bgWebViews[slot]?.let { bg ->
                            CheckerProfileManager.clearBrowserSlotData(bg, slot, clearDiskCache = false) {
                                if (bgSlotCmdTokens[slot] == token) {
                                    if (viewModel.uiState.value.isCheckEnabled) {
                                        bg.loadUrl(Z.FACEBOOK_IDENTIFY_URL)
                                    } else {
                                        bg.loadUrl("about:blank")
                                    }
                                }
                            }
                        }
                    }
                }
                is WebCommand.OpenTwoFaTab -> {
                    try { CookieManager.getInstance().flush() } catch (_: Exception) {}
                    val wv = twoFaWebView
                    if (wv != null) {
                        pendingTwoFaUrl = null
                        wv.apply {
                            wakeForBackground()
                            stopLoading()
                            loadUrl(cmd.url)
                        }
                    } else {
                        pendingTwoFaUrl = cmd.url
                    }
                }
                is WebCommand.EvalTwoFaJs -> twoFaWebView?.apply {
                    if (isAppInBackground) wakeForBackground()
                    evaluateJavascript(cmd.script, null)
                }
                WebCommand.CloseTwoFaTab -> {
                    pendingTwoFaUrl = null
                    twoFaWebView?.stopLoading()
                    twoFaWebView?.loadUrl("about:blank")
                }
                is WebCommand.PreloadAutoPpTab -> {
                    try { CookieManager.getInstance().flush() } catch (_: Exception) {}
                    val wv = autoPpWebView
                    if (wv != null) {
                        val cur = wv.url.orEmpty()
                        if ((cur.isBlank() || cur == "about:blank") && autoPpActiveLoadUrl != cmd.url) {
                            pendingAutoPpUrl = null
                            autoPpActiveLoadUrl = cmd.url
                            wv.apply {
                                wakeForBackground()
                                loadUrl(cmd.url)
                            }
                        }
                    } else {
                        pendingAutoPpUrl = cmd.url
                    }
                }
                is WebCommand.OpenAutoPpTab -> {
                    try { CookieManager.getInstance().flush() } catch (_: Exception) {}
                    val wv = autoPpWebView
                    if (wv != null) {
                        pendingAutoPpUrl = null
                        wv.wakeForBackground()
                        val cur = wv.url.orEmpty()
                        val alreadyOnFb = cur.isNotBlank() &&
                            cur != "about:blank" &&
                            cur.contains(Z.FB_DOMAIN) &&
                            !cur.contains("/login")
                        if (alreadyOnFb) {
                            viewModel.onAutoPpPageFinished(cur)
                        } else if (autoPpActiveLoadUrl == cmd.url) {
                            // Preload is still connecting/loading — let it continue without restarting
                        } else {
                            autoPpActiveLoadUrl = cmd.url
                            wv.stopLoading()
                            wv.loadUrl(cmd.url)
                        }
                    } else {
                        pendingAutoPpUrl = cmd.url
                    }
                }
                is WebCommand.EvalAutoPpJs -> {
                    autoPpWebView?.apply {
                        if (isAppInBackground) wakeForBackground()
                        evaluateJavascript(cmd.script, null)
                    }
                }
                is WebCommand.NativeTapAutoPp -> performNativeTap(autoPpWebView, cmd.xRatio, cmd.yRatio)
                WebCommand.CloseAutoPpTab -> {
                    pendingAutoPpUrl = null
                    autoPpActiveLoadUrl = null
                    autoPpWebView?.stopLoading()
                    autoPpWebView?.loadUrl("about:blank")
                }
                is WebCommand.OpenUidCheckTab,
                is WebCommand.EvalUidCheckJs,
                WebCommand.CloseUidCheckTab -> Unit
                WebCommand.SyncCookiesForUid -> {
                    viewModel.checkCookiesForFirstUid(readMergedFacebookCookies())
                }
                is WebCommand.ExportCsv -> onExportCsv(cmd.csvData)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            val proxyState by AppProxyEngine.runtimeState.collectAsStateWithLifecycle()
            RcDrawerContent(
                state = state,
                proxyState = proxyState,
                onSetApiKey = {
                    scope.launch { drawerState.close() }
                    viewModel.openDialog(ActiveDialog.RcApiKey)
                },
                onOpenSpeed = {
                    scope.launch { drawerState.close() }
                    viewModel.openDialog(ActiveDialog.SpeedSelector)
                },
                onToggleCheck = {
                    viewModel.toggleCheckVerification()
                    scope.launch { drawerState.close() }
                },
                onOpenTelegram = {
                    LinkGuard.openTelegram(context)
                    scope.launch { drawerState.close() }
                },
                onOpenLoginCookie = {
                    scope.launch { drawerState.close() }
                    viewModel.openLoginCookieDialog()
                },
                onOpenProxySettings = {
                    scope.launch { drawerState.close() }
                    viewModel.openProxySettingsDialog()
                },
                onToggleProxy = {
                    viewModel.toggleAppProxyQuick()
                },
                onSelectSheetMode = { mode ->
                    viewModel.setSheetMode(mode)
                    scope.launch { drawerState.close() }
                },
                onOpenNamesManager = {
                    scope.launch { drawerState.close() }
                    viewModel.openDialog(ActiveDialog.NamesManager)
                },
                onOpenMailMod = {
                    scope.launch { drawerState.close() }
                    viewModel.openDialog(ActiveDialog.MailMod)
                },
                onOpenOtpHistory = {
                    scope.launch { drawerState.close() }
                    viewModel.openDialog(ActiveDialog.OtpHistory)
                },
                onClearSheet = {
                    scope.launch { drawerState.close() }
                    viewModel.openDialog(ActiveDialog.ConfirmClearSheet)
                },
                onOpenLanguagePicker = {
                    scope.launch { drawerState.close() }
                    viewModel.openDialog(ActiveDialog.LanguagePicker)
                },
                onOpenUserAgent = {
                    scope.launch { drawerState.close() }
                    viewModel.openUserAgentDialog()
                },
                onRotateDeviceId = {
                    scope.launch { drawerState.close() }
                    viewModel.rotateDeviceIdentityManually()
                },
                onUploadPpFolder = {
                    scope.launch { drawerState.close() }
                    onPickCustomPpFolder()
                },
                onToggleCustomPpMode = { enabled ->
                    viewModel.setCustomPpMode(enabled)
                },
                onSelectAutoCreateGender = { gender ->
                    viewModel.setAutoCreateGender(gender)
                },
                onToggleTheme = {
                    viewModel.toggleTheme()
                },
                onOpenCountrySelector = {
                    scope.launch { drawerState.close() }
                    viewModel.openCountryNameSelectorDialog()
                },
                onOpenCountryNameSelector = {
                    scope.launch { drawerState.close() }
                    viewModel.openCountryNameSelectorDialog()
                },
                onOpenCountryPhotoSelector = {
                    scope.launch { drawerState.close() }
                    viewModel.openCountryPhotoSelectorDialog()
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.panelBackground)
                .navigationBarsPadding()
        ) {
            ControlPanel(
                state = state,
                unreadNoticeCount = unreadNoticeCount,
                onBackOrRefresh = { viewModel.onBackOrReloadWeb() },
                onOpenNoticesDialog = { viewModel.openDialog(ActiveDialog.Notices) },
                onOpenSpeedDialog = { viewModel.openDialog(ActiveDialog.SpeedSelector) },
                onRangeButtonClick = { viewModel.openDialog(ActiveDialog.RangePicker) },
                onFbClick = { viewModel.onFbButtonClick() },
                onMbasicClick = { viewModel.onMbasicClick() },
                onUidClick = {
                    viewModel.onUidClick(readMergedFacebookCookies())
                },
                onCookiesClick = {
                    viewModel.onCookiesClick(readMergedFacebookCookies())
                },
                onDeleteClick = { viewModel.onDeleteSessionClick() },
                onMenuClick = { scope.launch { drawerState.open() } },
                onPassTap = { viewModel.onPassTap() },
                onPassLongPress = { viewModel.openDialog(ActiveDialog.PasswordManager) },
                on2FaClick = { viewModel.on2FaTabClick() },
                on2FaGenClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val clipText = if (clipboard?.hasPrimaryClip() == true) {
                        clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                    } else ""
                    viewModel.on2FaGenFromClipboard(clipText)
                },
                onAutoPpClick = { viewModel.onAutoPpClick() },
                onDesktopClick = { viewModel.toggleDesktopMode() },
                onRangeInputChange = { viewModel.updateRangeInput(it) },
                onGetManualClick = { viewModel.onGetManualClick() },
                onOtpStatusClick = {
                    val text = state.otpStatus.substringAfter(":").trim()
                    if (text.isNotEmpty() && text != "-") {
                        copyToClipboard(context, "Status", text)
                    }
                },
                onSaveClick = {
                    viewModel.onSaveSheetClick(readMergedFacebookCookies())
                },
                onViewSheetClick = { viewModel.openDialog(ActiveDialog.SheetPreview) },
                onToggleTheme = { viewModel.toggleTheme() },
                onHubLabelClick = { LinkGuard.openTelegram(context) }
            )

            // Embedded WebView Area + Hidden Background Checker Browsers + 2FA Overlay Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(palette.panelBackground)
            ) {
                // Hidden 3x Pre-warmed Background Checker WebViews (staggered mount so UI never stutters or flashes black)
                for (slotIndex in 0..2) {
                    val isSlotMounted = when (slotIndex) {
                        0 -> mountBgSlot0
                        1 -> mountBgSlot1
                        else -> mountBgSlot2
                    }
                    val slotGen = when (slotIndex) {
                        0 -> bgWebView0Gen
                        1 -> bgWebView1Gen
                        else -> bgWebView2Gen
                    }
                    if (isSlotMounted) {
                        key(slotIndex, slotGen) {
                            AndroidView(
                                factory = { ctx ->
                                    createBgCheckWebView(
                                        context = ctx,
                                        slotIndex = slotIndex,
                                        viewModel = viewModel,
                                        onIdentifyFormReady = { ready ->
                                            if (ready && !viewModel.isBgSlotWebViewActive(slotIndex)) {
                                                bgSlotFormReady[slotIndex] = true
                                            }
                                        },
                                        onRendererGone = { deadView ->
                                            bgSlotFormReady[slotIndex] = false
                                            try {
                                                (deadView?.parent as? ViewGroup)?.removeView(deadView)
                                                deadView?.destroy()
                                            } catch (_: Exception) {}
                                            if (bgWebViews[slotIndex] === deadView) bgWebViews[slotIndex] = null
                                            if (bgCrashCounts[slotIndex] < 2) {
                                                bgCrashCounts[slotIndex]++
                                                when (slotIndex) {
                                                    0 -> bgWebView0Gen++
                                                    1 -> bgWebView1Gen++
                                                    else -> bgWebView2Gen++
                                                }
                                            } else {
                                                when (slotIndex) {
                                                    0 -> mountBgSlot0 = false
                                                    1 -> mountBgSlot1 = false
                                                    else -> mountBgSlot2 = false
                                                }
                                            }
                                        }
                                    ).also { created ->
                                        bgWebViews[slotIndex] = created
                                        val pending = pendingBgUrls[slotIndex]
                                        val targetUrl = pending ?: if (viewModel.uiState.value.isCheckEnabled) {
                                            Z.FACEBOOK_IDENTIFY_URL
                                        } else {
                                            null
                                        }
                                        if (targetUrl != null) {
                                            pendingBgUrls[slotIndex] = null
                                            bgSlotFormReady[slotIndex] = false
                                            val token = bgSlotCmdTokens[slotIndex]
                                            CheckerProfileManager.clearBrowserSlotData(created, slotIndex, clearDiskCache = false) {
                                                if (bgSlotCmdTokens[slotIndex] == token) {
                                                    created.loadUrl(targetUrl)
                                                }
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0f)
                            )
                        }
                    }
                }

                // Pre-warmed Hidden Auto PP Desktop WebView (deferred until after frame 2 so app opens instantly)
                if (mountAuxWebViews || state.isAutoPpTabOpen) {
                    key(autoPpWebViewGen) {
                        AndroidView(
                            factory = { ctx ->
                                BackgroundActiveWebView(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                                }
                                isFocusable = false
                                isFocusableInTouchMode = false
                                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    userAgentString = MainViewModel.DESKTOP_UA
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        offscreenPreRaster = true
                                    }
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    allowFileAccess = true
                                    allowContentAccess = true
                                    loadsImagesAutomatically = true
                                }
                                val wv = this
                                CookieManager.getInstance().apply {
                                    setAcceptCookie(true)
                                    setAcceptThirdPartyCookies(wv, true)
                                }
                                addJavascriptInterface(AutoPpBridge(viewModel), "AutoPpBridge")
                                webViewClient = object : WebViewClient() {
                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): WebResourceResponse? {
                                        val reqUrl = request?.url?.toString()?.lowercase()
                                            ?: return super.shouldInterceptRequest(view, request)
                                        val pathOnly = reqUrl.substringBefore('?')
                                        if (pathOnly.endsWith(".mp4") || pathOnly.endsWith(".webm") ||
                                            pathOnly.endsWith(".m3u8") || pathOnly.endsWith(".mov") ||
                                            pathOnly.endsWith(".m4v")
                                        ) {
                                            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                                        }
                                        return super.shouldInterceptRequest(view, request)
                                    }

                                    override fun onPageCommitVisible(view: WebView?, url: String?) {
                                        super.onPageCommitVisible(view, url)
                                        if (!url.isNullOrBlank() && url != "about:blank") {
                                            viewModel.onAutoPpPageFinished(url)
                                        }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        if (!url.isNullOrBlank() && url != "about:blank") {
                                            viewModel.onAutoPpPageFinished(url)
                                        }
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        autoPpActiveLoadUrl = null
                                        (view?.parent as? ViewGroup)?.removeView(view)
                                        view?.destroy()
                                        if (autoPpWebView === view) autoPpWebView = null
                                        autoPpWebViewGen++
                                        return true
                                    }
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onShowFileChooser(
                                        webView: WebView?,
                                        filePathCallback: ValueCallback<Array<Uri>>?,
                                        fileChooserParams: FileChooserParams?
                                    ): Boolean {
                                        val autoPath = viewModel.getCurrentAutoPpFilePath()
                                        if (autoPath.isNotEmpty()) {
                                            val file = File(autoPath)
                                            if (file.exists()) {
                                                val fileUri = try {
                                                    FileProvider.getUriForFile(
                                                        ctx,
                                                        "${ctx.packageName}.fileprovider",
                                                        file
                                                    )
                                                } catch (_: Exception) {
                                                    Uri.fromFile(file)
                                                }
                                                filePathCallback?.onReceiveValue(arrayOf(fileUri))
                                                webView?.post {
                                                    webView.evaluateJavascript(
                                                        "window.autoPpFileChosen = true; if(window.autoPpPulse){window.autoPpPulse();}",
                                                        null
                                                    )
                                                }
                                                return true
                                            }
                                        }
                                        return onRequestFileChooser(filePathCallback)
                                    }
                                }
                                val initialAutoUrl = pendingAutoPpUrl ?: if (viewModel.uiState.value.isAutoPpTabOpen) {
                                    Z.FACEBOOK_PROFILE_DESKTOP_URL
                                } else {
                                    "about:blank"
                                }
                                pendingAutoPpUrl = null
                                autoPpActiveLoadUrl = initialAutoUrl.takeIf { it != "about:blank" }
                                loadUrl(initialAutoUrl)
                                autoPpWebView = this
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0f)
                    )
                    }
                }

                // Main Facebook WebView (mounted after Frame 2 renders so app UI opens instantly)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                        .background(palette.panelBackground)
                ) {
                    if (mountMainWebView) {
                        key(mainWebViewGen) {
                            AndroidView(
                                factory = { ctx ->
                                    BackgroundActiveWebView(ctx).apply {
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                                        }
                                        setBackgroundColor(
                                            if (state.isDarkTheme) android.graphics.Color.parseColor("#0F172A")
                                            else android.graphics.Color.WHITE
                                        )
                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            databaseEnabled = true
                                            setSupportZoom(true)
                                            builtInZoomControls = true
                                            displayZoomControls = false
                                            allowFileAccess = true
                                            allowContentAccess = true
                                            cacheMode = WebSettings.LOAD_DEFAULT
                                            loadsImagesAutomatically = true
                                            useWideViewPort = true
                                            loadWithOverviewMode = true
                                        }
                                        val defaultUa = viewModel.mobileUserAgent.ifEmpty { settings.userAgentString }
                                        viewModel.mobileUserAgent = defaultUa
                                        settings.userAgentString = when {
                                            state.isDesktopMode -> MainViewModel.DESKTOP_UA
                                            state.currentUserAgent.isNotEmpty() -> state.currentUserAgent
                                            else -> defaultUa
                                        }
                                        addJavascriptInterface(WebAppInterface(viewModel), "AndroidBridge")
                                        val wv = this
                                        CookieManager.getInstance().apply {
                                            setAcceptCookie(true)
                                            setAcceptThirdPartyCookies(wv, true)
                                        }
                                        applyFacebookLocaleCookies(state.fbLocale)
                                        webViewClient = object : WebViewClient() {
                                            override fun onPageCommitVisible(view: WebView?, url: String?) {
                                                super.onPageCommitVisible(view, url)
                                                isMainWebLoading = false
                                                hasMainWebCommitted = true
                                                viewModel.checkCookiesForFirstUid(readMergedFacebookCookies())
                                                if (!url.isNullOrBlank() && url != "about:blank") {
                                                    view?.evaluateJavascript(viewModel.getCurrentDeviceSpoofScript(), null)
                                                }
                                            }

                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                super.onPageFinished(view, url)
                                                isMainWebLoading = false
                                                hasMainWebCommitted = true
                                                viewModel.checkCookiesForFirstUid(readMergedFacebookCookies())
                                                if (!url.isNullOrBlank() && url != "about:blank") {
                                                    lastMainUrl = url
                                                    mainCrashCount = 0
                                                    view?.evaluateJavascript(viewModel.getCurrentDeviceSpoofScript(), null)
                                                }
                                                viewModel.onMainWebPageFinished(url)
                                            }

                                            override fun onRenderProcessGone(
                                                view: WebView?,
                                                detail: RenderProcessGoneDetail?
                                            ): Boolean {
                                                val currentUrl = view?.url?.takeIf { it.isNotBlank() && it != "about:blank" }
                                                if (currentUrl != null) {
                                                    lastMainUrl = currentUrl
                                                }
                                                try {
                                                    (view?.parent as? ViewGroup)?.removeView(view)
                                                    view?.destroy()
                                                } catch (_: Exception) {}
                                                if (mainWebView === view) mainWebView = null
                                                mainCrashCount++
                                                if (mainCrashCount > 2) {
                                                    lastMainUrl = "about:blank"
                                                    viewModel.showToast("⚠️ WebView রেন্ডারার রিস্টার্ট হয়েছে, রিফ্রেশ করুন")
                                                }
                                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                                    mainWebViewGen++
                                                }, 250L)
                                                return true
                                            }
                                        }
                                        webChromeClient = object : WebChromeClient() {
                                            override fun onShowFileChooser(
                                                webView: WebView?,
                                                filePathCallback: ValueCallback<Array<Uri>>?,
                                                fileChooserParams: FileChooserParams?
                                            ): Boolean {
                                                return onRequestFileChooser(filePathCallback)
                                            }
                                        }
                                        AppProxyEngine.reapplyWebViewOverrideIfActive(ctx)
                                        val initialUrl = pendingMainUrl?.takeIf { it.isNotBlank() }
                                            ?: lastMainUrl?.takeIf { it.isNotBlank() }
                                            ?: "${Z.FACEBOOK_MOBILE_URL}?locale=${state.fbLocale}"
                                        pendingMainUrl = null
                                        loadUrl(initialUrl)
                                        mainWebView = this
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (hasMainWebCommitted) 1f else 0f)
                            )
                        }
                    }
                    if (!mountMainWebView || isMainWebLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .align(Alignment.TopCenter),
                            color = Color(0xFF38BDF8),
                            trackColor = Color.Transparent
                        )
                    }
                }

                // Pre-warmed 2FA Auto-Setup Overlay Tab (no 3-4s black surface init delay on open)
                if (mountAuxWebViews || state.isTwoFaTabOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (state.isTwoFaTabOpen) {
                                    Modifier
                                        .zIndex(10f)
                                        .background(if (state.isDarkTheme) Color(0xFF0F172A) else Color.White)
                                } else {
                                    Modifier
                                        .zIndex(-1f)
                                        .alpha(0f)
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1E293B))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🛡️ 2FA Auto-Setup Tab",
                                color = Color(0xFF38BDF8),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "✕ Close Tab",
                                color = Color(0xFFEF4444),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable(enabled = state.isTwoFaTabOpen) { viewModel.closeTwoFaTab() }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (state.isTwoFaTabOpen && state.isTwoFaLoading) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp),
                                color = Color(0xFF38BDF8),
                                trackColor = Color(0xFF1E293B)
                            )
                        }
                        key(twoFaWebViewGen) {
                            AndroidView(
                                factory = { ctx ->
                                    BackgroundActiveWebView(ctx).apply {
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                                        }
                                        setBackgroundColor(
                                            if (state.isDarkTheme) android.graphics.Color.parseColor("#0F172A")
                                            else android.graphics.Color.WHITE
                                        )
                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            databaseEnabled = true
                                            if (viewModel.mobileUserAgent.isNotEmpty()) {
                                                userAgentString = viewModel.mobileUserAgent
                                            }
                                            cacheMode = WebSettings.LOAD_DEFAULT
                                            loadsImagesAutomatically = true
                                            useWideViewPort = true
                                            loadWithOverviewMode = true
                                            setSupportZoom(true)
                                            builtInZoomControls = true
                                            displayZoomControls = false
                                        }
                                        val wv = this
                                        CookieManager.getInstance().apply {
                                            setAcceptCookie(true)
                                            setAcceptThirdPartyCookies(wv, true)
                                        }
                                        addJavascriptInterface(TwoFaBridge(viewModel), "TwoFaBridge")
                                        webViewClient = object : WebViewClient() {
                                            override fun onPageCommitVisible(view: WebView?, url: String?) {
                                                super.onPageCommitVisible(view, url)
                                                if (!url.isNullOrBlank() && url != "about:blank") {
                                                    viewModel.onTwoFaPageCommitVisible()
                                                }
                                            }

                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                super.onPageFinished(view, url)
                                                if (!url.isNullOrBlank() && url != "about:blank") {
                                                    viewModel.onTwoFaPageFinished()
                                                }
                                            }

                                            override fun onRenderProcessGone(
                                                view: WebView?,
                                                detail: RenderProcessGoneDetail?
                                            ): Boolean {
                                                (view?.parent as? ViewGroup)?.removeView(view)
                                                view?.destroy()
                                                if (twoFaWebView === view) twoFaWebView = null
                                                twoFaWebViewGen++
                                                return true
                                            }
                                        }
                                        val initialTwoFaUrl = pendingTwoFaUrl ?: if (viewModel.uiState.value.isTwoFaTabOpen) {
                                            Z.FACEBOOK_2FA_URL
                                        } else {
                                            "about:blank"
                                        }
                                        pendingTwoFaUrl = null
                                        loadUrl(initialTwoFaUrl)
                                        twoFaWebView = this
                                    }
                                },
                                update = { wv ->
                                    val targetVis = if (state.isTwoFaTabOpen) View.VISIBLE else View.INVISIBLE
                                    if (wv.visibility != targetVis) wv.visibility = targetVis
                                    if (wv.isFocusable != state.isTwoFaTabOpen) wv.isFocusable = state.isTwoFaTabOpen
                                    if (wv.isFocusableInTouchMode != state.isTwoFaTabOpen) wv.isFocusableInTouchMode = state.isTwoFaTabOpen
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mainWebView?.destroy()
            bgWebViews.forEach { it?.destroy() }
            twoFaWebView?.destroy()
            autoPpWebView?.destroy()
        }
    }

    val dialogProxyState by AppProxyEngine.runtimeState.collectAsStateWithLifecycle()
    RcDialogsHost(
        state = state,
        proxyState = dialogProxyState,
        otpHistory = otpHistory,
        notices = notices,
        noticeError = noticeError,
        onDismiss = { viewModel.dismissDialog() },
        onSelectRangeTab = { viewModel.loadRangesForTab(it) },
        onRangeSearchChange = { viewModel.onRangeSearchQueryChange(it) },
        onSelectRange = { viewModel.onRangeSelected(it) },
        onSaveRcApi = { key -> viewModel.saveRcApiConfig(key) },
        onSelectSpeed = { viewModel.setSpeedMultiplier(it) },
        onRefreshNotices = { viewModel.refreshNotices() },
        onOpenNoticeCenter = { viewModel.openNoticesDialogFromNotification() },
        onDismissStartupNotice = { viewModel.dismissStartupNoticePopup() },
        onSavePassword = { viewModel.savePassword(it) },
        onSaveCustomNames = { viewModel.saveCustomNames(it) },
        onClearCustomNames = { viewModel.clearCustomNames() },
        onSaveMailMod = { list, key -> viewModel.saveMailMod(list, key) },
        onExportCsv = { viewModel.exportSheetCsv() },
        onCopyAllSheet = { viewModel.copyAllSheetExcelFormat() },
        onCheckSheetUids = { viewModel.startSheetUidCheck() },
        onClearSheet = { viewModel.clearSheetData() },
        onSaveTwoFaPrompt = { uid, cookies, mode, secret ->
            viewModel.saveTwoFaPromptRow(uid, cookies, mode, secret)
        },
        onClearOtpHistory = {
            OtpManager.clearAll(context)
            viewModel.showToast("OTP History Cleared!")
        },
        onSelectFbLanguage = { option ->
            viewModel.selectFacebookLanguage(option)
        },
        onSelectPpCategory = { category ->
            viewModel.startAutoPpUpload(category)
        },
        onToggleCustomPpMode = { enabled ->
            viewModel.setCustomPpMode(enabled)
        },
        onPickCustomPpFolder = {
            onPickCustomPpFolder()
        },
        onUseCustomPp = {
            viewModel.startAutoPpCustomUpload()
        },
        onSetUserAgent = { ua ->
            viewModel.setCustomUserAgent(ua)
        },
        onLoginCookie = { cookie ->
            viewModel.loginWithCookie(cookie)
        },
        onConnectProxy = { profile ->
            viewModel.connectAppProxy(profile)
        },
        onDisconnectProxy = {
            viewModel.disconnectAppProxy()
        },
        onSaveProxyProfile = { profile ->
            viewModel.saveAppProxyProfile(profile)
        },
        onDeleteProxyProfile = { id ->
            viewModel.deleteAppProxyProfile(id)
        },
        onTestProxy = { profile, onResult ->
            viewModel.testAppProxy(profile, onResult)
        },
        onToggleAutoCountryProxy = { enabled ->
            viewModel.toggleAutoCountryProxy(enabled)
        },
        onSelectCountry = { iso, name ->
            viewModel.setSelectedCountry(iso, name)
        },
        onSelectNameCountry = { iso, name ->
            viewModel.setSelectedNameCountry(iso, name)
        },
        onSelectPhotoCountry = { iso, name ->
            viewModel.setSelectedPhotoCountry(iso, name)
        }
    )

    // Full-Screen App OFF Maintenance / Telegram Join Overlay
    if (!state.isAppEnabled) {
        val exitAppAction = {
            try {
                context.stopService(Intent(context, OtpForegroundService::class.java))
            } catch (_: Exception) {}
            val act = context as? android.app.Activity
            act?.finishAndRemoveTask() ?: act?.finishAffinity()
            Unit
        }

        BackHandler(enabled = true) {
            exitAppAction()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF5020617))
                .clickable(enabled = true, onClick = {})
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF7F1D1D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "App Locked",
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Text(
                        text = "অ্যাপটি সাময়িকভাবে বন্ধ আছে",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = state.offNoticeMessage,
                        fontSize = 14.sp,
                        color = Color(0xFFCBD5E1),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    Button(
                        onClick = {
                            try {
                                val tgIntent = Intent(Intent.ACTION_VIEW, Uri.parse(state.telegramChannelUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(tgIntent)
                            } catch (_: Exception) {
                                LinkGuard.openTelegram(context)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_off_telegram_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "@rciasin চ্যানেলে Join থাকুন",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Button(
                        onClick = exitAppAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_off_ok_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text(
                            text = "OK",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createBgCheckWebView(
    context: Context,
    slotIndex: Int,
    viewModel: MainViewModel,
    onIdentifyFormReady: (Boolean) -> Unit,
    onRendererGone: (WebView?) -> Unit
): BackgroundActiveWebView {
    val slotUa = when (slotIndex) {
        0 -> viewModel.mobileUserAgent.ifEmpty {
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
        }
        1 -> "Mozilla/5.0 (Linux; Android 14; SM-S918B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
        else -> "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }

    return BackgroundActiveWebView(context).apply {
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
        }
        isFocusable = false
        isFocusableInTouchMode = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        CheckerProfileManager.attachIsolatedProfile(this, slotIndex)
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            userAgentString = slotUa
            loadsImagesAutomatically = false
            blockNetworkImage = true
            cacheMode = WebSettings.LOAD_DEFAULT
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        addJavascriptInterface(BgCheckBridge(viewModel), "BgCheckBridge")
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val reqUrl = request?.url?.toString()?.lowercase()
                    ?: return super.shouldInterceptRequest(view, request)
                val pathOnly = reqUrl.substringBefore('?')
                val isHeavyAsset = pathOnly.endsWith(".png") ||
                    pathOnly.endsWith(".jpg") ||
                    pathOnly.endsWith(".jpeg") ||
                    pathOnly.endsWith(".webp") ||
                    pathOnly.endsWith(".gif") ||
                    pathOnly.endsWith(".svg") ||
                    pathOnly.endsWith(".ico") ||
                    pathOnly.endsWith(".bmp") ||
                    pathOnly.endsWith(".css") ||
                    pathOnly.endsWith(".woff") ||
                    pathOnly.endsWith(".woff2") ||
                    pathOnly.endsWith(".ttf") ||
                    pathOnly.endsWith(".otf") ||
                    pathOnly.endsWith(".eot") ||
                    pathOnly.endsWith(".mp4") ||
                    pathOnly.endsWith(".webm") ||
                    pathOnly.endsWith(".m3u8") ||
                    pathOnly.endsWith(".mov") ||
                    reqUrl.contains("/ajax/bz") ||
                    reqUrl.contains("falco") ||
                    reqUrl.contains("connect.facebook.net")
                if (isHeavyAsset) {
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                super.onPageCommitVisible(view, url)
                viewModel.onBgPageCommitVisible(slotIndex, url)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val isIdentifyStandby = !url.isNullOrBlank() && url.contains("/login/identify", ignoreCase = true)
                onIdentifyFormReady(isIdentifyStandby)
                viewModel.onBgPageFinished(slotIndex, url)
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                onRendererGone(view)
                return true
            }
        }
    }
}

@Keep
class WebAppInterface(private val viewModel: MainViewModel) {
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    @JavascriptInterface
    fun requestAutoNumber() {
        mainHandler.post { viewModel.requestAutoNumberFromJs() }
    }

    @JavascriptInterface
    fun submit2FaSecret(secretKey: String) {
        mainHandler.post { viewModel.handleAuto2FaGeneration(secretKey) }
    }

    @JavascriptInterface
    fun notifyMissingPassword() {
        mainHandler.post {
            viewModel.showToast("⚠️ স্থায়ী পাসওয়ার্ড সেট করা নেই! দয়া করে পাসওয়ার্ড সেট করুন।")
            viewModel.openDialog(ActiveDialog.PasswordManager)
        }
    }
}

@Keep
class BgCheckBridge(private val viewModel: MainViewModel) {
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    @JavascriptInterface
    fun onSubmitted(slotIndex: Int, phoneNumber: String) {
        mainHandler.post { viewModel.onBgSubmitted(slotIndex, phoneNumber) }
    }

    @JavascriptInterface
    fun onSomethingWrong(slotIndex: Int, phoneNumber: String) {
        mainHandler.post { viewModel.handleBgSomethingWrong(slotIndex, phoneNumber) }
    }

    @JavascriptInterface
    fun onCheckResult(slotIndex: Int, isFresh: Boolean, number: String) {
        mainHandler.post { viewModel.handleBgVerificationResult(slotIndex, isFresh, number) }
    }
}

@Keep
class TwoFaBridge(private val viewModel: MainViewModel) {
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    @JavascriptInterface
    fun onKeyFound(secretKey: String) {
        mainHandler.post { viewModel.handleTwoFaKeyExtracted(secretKey) }
    }

    @JavascriptInterface
    fun on2FaFinished() {
        mainHandler.post { viewModel.onTwoFaAutomationFinished() }
    }

    @JavascriptInterface
    fun onMissingPassword() {
        mainHandler.post {
            viewModel.showToast("⚠️ স্থায়ী পাসওয়ার্ড সেট করা নেই! দয়া করে পাসওয়ার্ড সেট করুন।")
            viewModel.openDialog(ActiveDialog.PasswordManager)
        }
    }
}

private fun performNativeTap(webView: WebView?, xRatio: Float, yRatio: Float) {
    val wv = webView ?: return
    if (wv.width <= 0 || wv.height <= 0) return
    val px = xRatio.coerceIn(0.02f, 0.98f) * wv.width
    val py = yRatio.coerceIn(0.02f, 0.98f) * wv.height
    val downTime = SystemClock.uptimeMillis()
    val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, px, py, 0).apply {
        source = android.view.InputDevice.SOURCE_TOUCHSCREEN
    }
    wv.dispatchTouchEvent(down)
    wv.postDelayed({
        val upTime = SystemClock.uptimeMillis()
        val up = MotionEvent.obtain(downTime, upTime, MotionEvent.ACTION_UP, px, py, 0).apply {
            source = android.view.InputDevice.SOURCE_TOUCHSCREEN
        }
        wv.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }, 20L)
}

@Keep
class AutoPpBridge(private val viewModel: MainViewModel) {
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    @JavascriptInterface
    fun onStatus(status: String) {
        mainHandler.post { viewModel.onAutoPpStatusUpdate(status) }
    }

    @JavascriptInterface
    fun onCompleted() {
        mainHandler.post { viewModel.onAutoPpCompleted() }
    }

    @JavascriptInterface
    fun onFailed(reason: String) {
        mainHandler.post { viewModel.onAutoPpFailed(reason) }
    }

    @JavascriptInterface
    fun tapAtRatio(xRatio: Float, yRatio: Float) {
        mainHandler.post { viewModel.requestAutoPpNativeTap(xRatio, yRatio) }
    }
}

@Keep
class UidCheckBridge(private val viewModel: MainViewModel) {
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    @JavascriptInterface
    fun onStatus(status: String) {
        mainHandler.post { viewModel.onUidCheckProgress(status) }
    }

    @JavascriptInterface
    fun onResults(liveRaw: String, deadRaw: String, isFinished: Boolean) {
        mainHandler.post { viewModel.onUidCheckResultsUpdated(liveRaw, deadRaw, isFinished) }
    }
}
