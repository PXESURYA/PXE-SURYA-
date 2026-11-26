package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.HabitXTheme
import com.example.ui.theme.HabitxAmbientPink
import com.example.ui.theme.HabitxBackground
import com.example.ui.theme.HabitxRed
import com.example.ui.theme.HabitxTextPrimary
import com.example.ui.theme.HabitxTextSecondary
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
    )
    WindowCompat.getInsetsController(window, window.decorView).apply {
      isAppearanceLightStatusBars = true
      isAppearanceLightNavigationBars = true
    }

    setContent { HabitXTheme { HabitXAppRoot() } }
  }
}

private class NativeStorageBridge(context: Context) {
  private val prefs = context.getSharedPreferences("habitx_v1_store", Context.MODE_PRIVATE)

  @JavascriptInterface
  fun read(): String {
    return prefs.getString("habitx.v1", "") ?: ""
  }

  @JavascriptInterface
  fun write(payload: String) {
    prefs.edit().putString("habitx.v1", payload).apply()
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HabitXAppRoot() {
  val context = LocalContext.current
  val density = LocalDensity.current
  val layoutDirection = LocalLayoutDirection.current

  var pageLoaded by remember { mutableStateOf(false) }
  var minSplashElapsed by remember { mutableStateOf(false) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
  val topDp = with(density) { safeInsets.getTop(density).toDp().value }
  val bottomDp = with(density) { safeInsets.getBottom(density).toDp().value }
  val leftDp = with(density) { safeInsets.getLeft(density, layoutDirection).toDp().value }
  val rightDp = with(density) { safeInsets.getRight(density, layoutDirection).toDp().value }

  val lifecycleOwner = LocalLifecycleOwner.current

  LaunchedEffect(Unit) {
    delay(900)
    minSplashElapsed = true
  }

  LaunchedEffect(Unit) {
    delay(2500)
    pageLoaded = true
  }

  LaunchedEffect(pageLoaded, topDp, bottomDp, leftDp, rightDp) {
    if (pageLoaded) {
      val js =
        "window.setNativeSafeInsets && window.setNativeSafeInsets($topDp, $bottomDp, $leftDp, $rightDp);"
      webViewRef?.evaluateJavascript(js, null)
    }
  }

  // Handle Android back button: close open bottom sheets/dialogs first, otherwise remain on Home.
  BackHandler(enabled = true) {
    webViewRef?.evaluateJavascript("window.handleAndroidBack && window.handleAndroidBack();", null)
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
        Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      webViewRef?.apply {
        stopLoading()
        removeJavascriptInterface("HabitXNative")
        destroy()
      }
      webViewRef = null
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(HabitxBackground)
      .imePadding(),
  ) {
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { ctx ->
        WebView(ctx).apply {
          layoutParams =
            ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          setBackgroundColor(AndroidColor.TRANSPARENT)
          overScrollMode = WebView.OVER_SCROLL_NEVER
          isVerticalScrollBarEnabled = false
          isHorizontalScrollBarEnabled = false

          settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              isAlgorithmicDarkeningAllowed = false
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              @Suppress("DEPRECATION")
              forceDark = WebSettings.FORCE_DARK_OFF
            }
          }

          addJavascriptInterface(NativeStorageBridge(ctx.applicationContext), "HabitXNative")

          webChromeClient = WebChromeClient()
          webViewClient =
            object : WebViewClient() {
              override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
              ): Boolean {
                val url = request?.url?.toString().orEmpty()
                return !url.startsWith("file:///android_asset/")
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                pageLoaded = true
                val js =
                  "window.setNativeSafeInsets && window.setNativeSafeInsets($topDp, $bottomDp, $leftDp, $rightDp);"
                view?.evaluateJavascript(js, null)
              }
            }

          loadUrl("file:///android_asset/index.html")
          webViewRef = this
        }
      },
    )

    AnimatedVisibility(
      visible = !(pageLoaded && minSplashElapsed),
      exit = fadeOut(animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)),
    ) {
      HabitXSplashScreen()
    }
  }
}

@Composable
private fun HabitXSplashScreen() {
  val logoScale = remember { Animatable(0.92f) }
  val logoAlpha = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
  }
  LaunchedEffect(Unit) {
    logoScale.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(HabitxBackground),
  ) {
    // Subtle red and pink ambient liquid glass lighting
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(HabitxRed.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(size.width * 0.15f, size.height * 0.18f),
            radius = size.width * 0.65f,
          ),
        radius = size.width * 0.65f,
        center = Offset(size.width * 0.15f, size.height * 0.18f),
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(HabitxAmbientPink.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.78f),
            radius = size.width * 0.7f,
          ),
        radius = size.width * 0.7f,
        center = Offset(size.width * 0.85f, size.height * 0.78f),
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 32.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Spacer(modifier = Modifier.height(24.dp))

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .scale(logoScale.value)
          .alpha(logoAlpha.value),
      ) {
        Box(
          modifier = Modifier
            .size(132.dp)
            .shadow(
              elevation = 24.dp,
              shape = RoundedCornerShape(32.dp),
              ambientColor = HabitxRed.copy(alpha = 0.18f),
              spotColor = HabitxRed.copy(alpha = 0.18f),
            )
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0xFFFEFFFE))
            .border(
              width = 1.dp,
              color = Color.White.copy(alpha = 0.9f),
              shape = RoundedCornerShape(32.dp),
            )
            .padding(14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.habitx_logo),
            contentDescription = stringResource(id = R.string.splash_logo_description),
            modifier = Modifier
              .fillMaxSize()
              .aspectRatio(1f),
            contentScale = ContentScale.Fit,
          )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
          text = stringResource(id = R.string.app_name),
          style = MaterialTheme.typography.headlineMedium,
          color = HabitxTextPrimary,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.sp,
        )
      }

      Text(
        text = stringResource(id = R.string.creator_credit),
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 8.dp),
        textAlign = TextAlign.Center,
        color = HabitxTextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 2.sp,
      )
    }
  }
}
