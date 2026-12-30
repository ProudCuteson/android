package top.role.android.feature.browse

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppBrowserScreen(
    title: String,
    url: String,
    onBack: () -> Unit,
    interactive: Boolean = false,
) {
    var webView by remember(url, interactive) {
        mutableStateOf<WebView?>(null)
    }

    var loading by remember(url, interactive) {
        mutableStateOf(true)
    }

    var loadError by remember(url, interactive) {
        mutableStateOf<String?>(null)
    }

    val allowInteractive = interactive && isTrustedWebUrl(url)
    val canLoad = !interactive || allowInteractive

    BackHandler {
        val currentWebView = webView

        if (currentWebView?.canGoBack() == true) {
            currentWebView.goBack()
        } else {
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(title)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {

            if (canLoad) {
                key(url, interactive) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),

                        factory = { context ->
                            WebView(context).apply {

                                // WebView settings

                                settings.javaScriptEnabled = allowInteractive
                                settings.domStorageEnabled = allowInteractive

                                settings.allowFileAccess = false
                                settings.allowContentAccess = false

                                settings.mixedContentMode =
                                    WebSettings.MIXED_CONTENT_NEVER_ALLOW

                                // Navigation and loading state

                                webViewClient = object : WebViewClient() {

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        if (
                                            !interactive ||
                                            request?.isForMainFrame != true
                                        ) {
                                            return false
                                        }

                                        return !isTrustedWebUrl(
                                            request.url.toString()
                                        )
                                    }

                                    override fun onPageStarted(
                                        view: WebView?,
                                        url: String?,
                                        favicon: Bitmap?,
                                    ) {
                                        if (
                                            interactive &&
                                            !isTrustedWebUrl(url.orEmpty())
                                        ) {
                                            view?.stopLoading()
                                            loading = false
                                            loadError = "不支持访问该页面"
                                            return
                                        }

                                        loading = true
                                        loadError = null
                                    }

                                    override fun onPageFinished(
                                        view: WebView?,
                                        url: String?,
                                    ) {
                                        loading = false
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?,
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            loading = false
                                            loadError = "页面加载失败"
                                        }
                                    }
                                }

                                webView = this

                                loadUrl(url)
                            }
                        },

                        onReset = null,

                        onRelease = { view ->
                            if (webView === view) {
                                webView = null
                            }

                            view.stopLoading()
                            view.webViewClient = WebViewClient()
                            view.removeAllViews()
                            view.destroy()
                        },
                    )
                }
            }

            // Loading

            if (canLoad && loading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            // Error

            val errorMessage = if (canLoad) {
                loadError
            } else {
                "不支持访问该页面"
            }

            errorMessage?.let { message ->
                Text(
                    text = message,
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

// Trusted Web Origin

private fun isTrustedWebUrl(url: String): Boolean {
    val uri = Uri.parse(url)

    return uri.scheme == "https" &&
            uri.host == "role.top" &&
            (uri.port == -1 || uri.port == 443)
}