package com.kalamebaz.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.View
import android.view.WindowManager

class MainActivity : Activity() {
    private lateinit var game: WebView

    @Suppress("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(198, 166, 108)
        window.navigationBarColor = Color.rgb(198, 166, 108)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)

        game = WebView(this)
        game.setBackgroundColor(Color.rgb(233, 214, 168))
        game.settings.javaScriptEnabled = true
        game.settings.domStorageEnabled = true
        game.settings.allowFileAccess = true
        game.settings.allowContentAccess = true
        game.settings.databaseEnabled = true
        game.webViewClient = WebViewClient()
        game.webChromeClient = WebChromeClient()
        setContentView(game)

        if (savedInstanceState == null) {
            game.loadUrl("file:///android_asset/index.html")
        } else {
            game.restoreState(savedInstanceState)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        game.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android API 33")
    override fun onBackPressed() {
        if (game.canGoBack()) game.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        game.destroy()
        super.onDestroy()
    }
}
