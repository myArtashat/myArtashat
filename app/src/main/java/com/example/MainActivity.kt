package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.AppDatabase
import com.example.data.NotificationEntity
import com.example.data.NotificationRepository
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ArtashatBlue
import com.example.ui.theme.ArtashatOrange
import com.example.ui.theme.ArtashatWhite
import com.example.ui.theme.ArtashatLightGray
import com.example.ui.theme.ArtashatDarkGray
import com.example.ui.theme.ArtashatLightBlueSelected
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {

    private lateinit var db: AppDatabase
    private lateinit var repository: NotificationRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Local Database and Repository (left for system compatibility)
        db = AppDatabase.getDatabase(this)
        repository = NotificationRepository(this, db.notificationDao)

        val initialUrl = "https://myartashat.am/"

        setContent {
            MyApplicationTheme {
                AppScreenFlow(
                    repository = repository,
                    initialUrl = initialUrl
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val targetUrl = intent.getStringExtra("notification_url") ?: "https://myartashat.am/"
        setContent {
            MyApplicationTheme {
                AppScreenFlow(
                    repository = repository,
                    initialUrl = targetUrl
                )
            }
        }
    }
}

@Composable
fun AppScreenFlow(
    repository: NotificationRepository,
    initialUrl: String
) {
    var isSplashActive by remember { mutableStateOf(true) }

    AnimatedContent(
        targetState = isSplashActive,
        transitionSpec = {
            fadeIn(animationSpec = tween(600)) togetherWith fadeOut(animationSpec = tween(500))
        },
        label = "SplashToMainTransition"
    ) { showSplash ->
        if (showSplash) {
            SplashScreen(
                onSplashFinished = { isSplashActive = false }
            )
        } else {
            MainContainerScreen(
                repository = repository,
                initialUrl = initialUrl
            )
        }
    }
}

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    val context = LocalContext.current
    var progress by remember { mutableStateOf(0.0f) }

    // Smoothly animate progress bar and proceed to Main screen
    LaunchedEffect(Unit) {
        val animationTime = 2000L // 2.0 seconds splash duration
        val steps = 40
        val delayTime = animationTime / steps
        for (i in 1..steps) {
            delay(delayTime)
            progress = i.toFloat() / steps
        }
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Elegant brand logo
            Image(
                painter = painterResource(id = R.drawable.img_app_icon),
                contentDescription = "MyArtashat Logo",
                modifier = Modifier.size(220.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Text "ԻՄ ԱՐՏԱՇԱՏ"
            Text(
                text = "ԻՄ ԱՐՏԱՇԱՏ",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ArtashatBlue,
                letterSpacing = 4.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = "myartashat.am",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ArtashatOrange,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Standard elegant Material 3 indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(180.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = ArtashatBlue,
                    trackColor = ArtashatLightGray,
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "Բեռնվում է...",
                    color = ArtashatDarkGray.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MainContainerScreen(
    repository: NotificationRepository,
    initialUrl: String
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // State parameters for WebView controlling
    var webView: WebView? by remember { mutableStateOf(null) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableStateOf(0) }
    var isWebLoading by remember { mutableStateOf(true) }
    var isWebRefreshing by remember { mutableStateOf(false) }

    // Intercept hardware/gesture back click to navigate Web History instead of app exit
    BackHandler(enabled = canGoBack) {
        webView?.let {
            if (it.canGoBack()) {
                it.goBack()
            }
        }
    }

    // Setup network listener for checking internet connection
    var isOnline by remember { mutableStateOf(isNetworkAvailable(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            isOnline = isNetworkAvailable(context)
            delay(3000) // Check state every 3 seconds
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_icon),
                            contentDescription = "Logo",
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Իմ Արտաշատ",
                            color = ArtashatBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = ArtashatDarkGray
                ),
                modifier = Modifier.border(width = 0.5.dp, color = Color(0xFFE2E6EC))
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .border(width = 0.5.dp, color = Color(0xFFE2E6EC))
                    .testTag("bottom_nav_bar")
            ) {
                // Return Back Button (Հետ)
                NavigationBarItem(
                    selected = false,
                    onClick = {
                        webView?.let {
                            if (it.canGoBack()) {
                                it.goBack()
                            }
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Հետ",
                            tint = if (canGoBack) ArtashatBlue else ArtashatDarkGray.copy(alpha = 0.25f)
                        )
                    },
                    label = {
                        Text(
                            "Հետ",
                            color = if (canGoBack) ArtashatBlue else ArtashatDarkGray.copy(alpha = 0.25f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    enabled = canGoBack,
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = ArtashatLightBlueSelected
                    )
                )

                // Home Button (Գլխավոր)
                val isAtHome = currentUrl == "https://myartashat.am/" || currentUrl == "http://myartashat.am/"
                NavigationBarItem(
                    selected = isAtHome,
                    onClick = {
                        webView?.loadUrl("https://myartashat.am/")
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Գլխավոր",
                            tint = if (isAtHome) ArtashatOrange else ArtashatBlue
                        )
                    },
                    label = {
                        Text(
                            "Գլխավոր",
                            color = if (isAtHome) ArtashatOrange else ArtashatBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = if (isAtHome) ArtashatOrange.copy(alpha = 0.12f) else ArtashatLightBlueSelected
                    )
                )

                // Forward Button (Առաջ)
                NavigationBarItem(
                    selected = false,
                    onClick = {
                        webView?.let {
                            if (it.canGoForward()) {
                                it.goForward()
                            }
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Առաջ",
                            tint = if (canGoForward) ArtashatBlue else ArtashatDarkGray.copy(alpha = 0.25f)
                        )
                    },
                    label = {
                        Text(
                            "Առաջ",
                            color = if (canGoForward) ArtashatBlue else ArtashatDarkGray.copy(alpha = 0.25f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    enabled = canGoForward,
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = ArtashatLightBlueSelected
                    )
                )

                // Refresh Webview Button (Թարմացնել կայքը)
                NavigationBarItem(
                    selected = false,
                    onClick = {
                        webView?.reload()
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Թարմացնել",
                            tint = ArtashatBlue
                        )
                    },
                    label = {
                        Text(
                            "Թարմացնել",
                            color = ArtashatBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = ArtashatLightBlueSelected
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.White)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Safe Internet Status Banner
                if (!isOnline) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFC70039))
                            .padding(vertical = 4.dp, horizontal = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Անցանց",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Ինտերնետ կապը բացակայում է: Կայքը կարող է չբեռնվել:",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Smooth linear progress showing page loading status
                if (isWebLoading) {
                    LinearProgressIndicator(
                        progress = { loadProgress.toFloat() / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = ArtashatOrange,
                        trackColor = ArtashatLightGray
                    )
                }

                // Beautiful pull-to-refresh container for the webpage itself!
                PullToRefreshBox(
                    isRefreshing = isWebRefreshing,
                    onRefresh = {
                        isWebRefreshing = true
                        webView?.reload()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    // Android Embedded WebView
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = android.view.ViewGroup.LayoutParams(
                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                
                                // WebSettings configuration
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    supportZoom()
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        isWebLoading = true
                                        url?.let { currentUrl = it }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        isWebLoading = false
                                        isWebRefreshing = false
                                        canGoBack = view?.canGoBack() ?: false
                                        canGoForward = view?.canGoForward() ?: false
                                        url?.let { currentUrl = it }
                                    }

                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                        val urlPath = request?.url?.toString() ?: ""
                                        if (urlPath.startsWith("https://myartashat.am") || urlPath.startsWith("http://myartashat.am")) {
                                            return false // Load in our app webview
                                        }
                                        return false // General fallback
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        super.onProgressChanged(view, newProgress)
                                        loadProgress = newProgress
                                        if (newProgress >= 100) {
                                            isWebLoading = false
                                            isWebRefreshing = false
                                        }
                                    }
                                }

                                loadUrl(currentUrl)
                                webView = this
                            }
                        },
                        update = { /* No-op: WebView manages its own state */ },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

// Function to check internet availability in real-time
fun isNetworkAvailable(context: Context): Boolean {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivityManager.activeNetwork ?: return false
    val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
    return when {
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
        else -> false
    }
}

// Format Unix Timestamp
fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
