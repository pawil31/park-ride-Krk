package com.pawil31.parkridekrk

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.pawil31.parkridekrk.core.AVAILABILITY_URL

/**
 * Phone screen: the ZTP availability page with header, footer and menus hidden, reloaded every minute.
 * The car screen lives in [com.pawil31.parkridekrk.car.ParkingCarAppService].
 *
 * Each load goes into a hidden WebView and is shown only after `clean_page.js` has run, so the
 * uncleaned page never appears. Until the first page is ready a loader is shown; later refreshes
 * keep the current page on screen with a thin progress bar at the top. A failed load shows an
 * error with a Retry button.
 */
class MainActivity : Activity() {

    private enum class State { LOADING, PAGE, ERROR }

    private lateinit var front: WebView // the page on screen
    private lateinit var back: WebView // the page being loaded, never visible
    private lateinit var pages: FrameLayout
    private lateinit var loaderView: View
    private lateinit var errorView: View
    private lateinit var refreshBar: ProgressBar

    private var state = State.LOADING
    private var backLoading = false
    private var backFailed = false

    private val handler = Handler(Looper.getMainLooper())
    private val cleanPageScript by lazy { assets.open("clean_page.js").bufferedReader().use { it.readText() } }

    private val reload = object : Runnable {
        override fun run() {
            load()
            handler.postDelayed(this, REFRESH_INTERVAL_MS)
        }
    }

    private val clean = Runnable { front.evaluateJavascript(cleanPageScript, null) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pages = FrameLayout(this)
        back = createWebView()
        front = createWebView()
        pages.addView(back, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        pages.addView(front, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        loaderView = column(
            ProgressBar(this),
            TextView(this).apply {
                setText(R.string.loading_page)
                setPadding(0, dp(16), 0, 0)
            },
        )
        errorView = column(
            TextView(this).apply {
                setText(R.string.page_load_failed)
                gravity = Gravity.CENTER
            },
            Button(this).apply {
                setText(R.string.retry)
                setOnClickListener { retry() }
            },
        )
        refreshBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            visibility = View.GONE
        }

        val root = FrameLayout(this)
        root.addView(pages, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(loaderView, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(errorView, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(refreshBar, FrameLayout.LayoutParams(MATCH_PARENT, dp(4), Gravity.TOP))
        setContentView(root)
        show(State.LOADING)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView() = WebView(this).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        alpha = 0f
        webViewClient = object : WebViewClient() {
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) onLoadFailed(view)
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame && response.statusCode >= 400) onLoadFailed(view)
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (view !== back || !backLoading || backFailed) return
                backLoading = false
                view.evaluateJavascript(cleanPageScript) { if (!isDestroyed) reveal(view) }
            }
        }
    }

    /** Loads the page into the hidden WebView, unless a load is still running. */
    private fun load() {
        if (backLoading) return
        backLoading = true
        backFailed = false
        if (state == State.PAGE) refreshBar.visibility = View.VISIBLE else show(State.LOADING)
        back.loadUrl(AVAILABILITY_URL)
    }

    private fun retry() {
        handler.removeCallbacks(reload)
        handler.post(reload)
    }

    private fun onLoadFailed(view: WebView) {
        if (view !== back || !backLoading) return
        backLoading = false
        backFailed = true
        show(State.ERROR)
    }

    /** Puts the freshly loaded and cleaned page on screen. */
    private fun reveal(view: WebView) {
        if (view !== back || backLoading) return
        back = front
        front = view
        front.bringToFront()
        back.alpha = 0f
        show(State.PAGE)
        // Run again after scripts that build the page late have had a chance to finish.
        handler.removeCallbacks(clean)
        for (delay in CLEAN_RETRY_DELAYS_MS) handler.postDelayed(clean, delay)
    }

    private fun show(newState: State) {
        state = newState
        front.alpha = if (newState == State.PAGE) 1f else 0f
        loaderView.visibility = if (newState == State.LOADING) View.VISIBLE else View.GONE
        errorView.visibility = if (newState == State.ERROR) View.VISIBLE else View.GONE
        refreshBar.visibility = View.GONE
    }

    /** A centred column that covers the page and swallows touches meant for the hidden WebViews. */
    private fun column(vararg children: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        isClickable = true
        setPadding(dp(32), dp(32), dp(32), dp(32))
        for (child in children) {
            addView(child, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(8)
            })
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onResume() {
        super.onResume()
        handler.post(reload)
    }

    override fun onPause() {
        handler.removeCallbacksAndMessages(null)
        super.onPause()
    }

    override fun onDestroy() {
        front.destroy()
        back.destroy()
        super.onDestroy()
    }

    private companion object {
        const val REFRESH_INTERVAL_MS = 60_000L
        val CLEAN_RETRY_DELAYS_MS = longArrayOf(1_000L, 3_000L)
    }
}
