package com.browserbro.app

import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.browserbro.app.browser.BrowserTab
import com.browserbro.app.ui.BrowserScreen
import com.browserbro.app.ui.BrowserBroTheme
import com.browserbro.app.ui.ChromeColors

class MainActivity : ComponentActivity() {

    private var backHandler: (() -> Boolean)? = null
    private var viewModelRef: BrowserViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = ChromeColors.Surface.toArgb()
            window.navigationBarColor = ChromeColors.Background.toArgb()
            window.decorView.systemUiVisibility = 0 // light icons on dark bars
        }

        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val handled = backHandler?.invoke() ?: false
                if (!handled) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, callback)

        setContent {
            BrowserBroTheme {
                val viewModel: BrowserViewModel = viewModel()
                viewModelRef = viewModel
                backHandler = { viewModel.handleBack() }
                BrowserScreen(viewModel = viewModel)
            }
        }
    }

    override fun onDestroy() {
        // Keep tab state across rotation: only unplug the WebViews from the
        // dying view tree. WebContentView re-attaches them afterwards.
        if (isChangingConfigurations) {
            viewModelRef?.browser?.detachAll()
        }
        super.onDestroy()
    }
}

/**
 * Renders the WebView belonging to the active tab. Each tab owns a persistent
 * WebView instance, so switching tabs keeps scroll position, forms, and
 * history — exactly like Chrome. Only the active tab's view is attached to the
 * Compose hierarchy; the rest stay detached and retain their state.
 */
@Composable
fun WebContentView(
    tab: BrowserTab,
    onPageFinished: (BrowserTab, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    key(tab.id) {
        AndroidView(
            factory = { context ->
                FrameLayout(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(Color.parseColor("#202124"))
                }
            },
            modifier = modifier.fillMaxSize(),
            update = { container ->
                val webView: WebView? = tab.webView
                if (webView != null && (container.childCount == 0 || container.getChildAt(0) !== webView)) {
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    container.removeAllViews()
                    container.addView(
                        webView,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            }
        )
    }
}

/** Fills a box with Chrome's dark page background. */
@Composable
fun ChromeBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxSize().background(ChromeColors.Background)) {
        content()
    }
}

/** Kept for source compatibility with older call sites. */
@Composable
fun WebViewHost(
    tab: BrowserTab,
    controller: com.browserbro.app.browser.BrowserController,
    onPageFinished: (BrowserTab, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    WebContentView(tab = tab, onPageFinished = onPageFinished, modifier = modifier)
}
