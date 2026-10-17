package com.aajli.pdfreader

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.aajli.pdfreader.core.AppState
import com.aajli.pdfreader.core.PdfItem
import com.aajli.pdfreader.ui.AppTheme
import com.aajli.pdfreader.ui.Root

class MainActivity : ComponentActivity() {
    private val app: AppState by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Launch screen: keep it visible for a short branded moment (remove the 2 lines to show it only as long as needed).
        val start = SystemClock.uptimeMillis()
        installSplashScreen().setKeepOnScreenCondition { SystemClock.uptimeMillis() - start < 700 }
        super.onCreate(savedInstanceState)
        // Draw behind the system bars; status bar icons stay light because every top bar is a dark gradient.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        handleIntent(intent)
        setContent { AppTheme { Root(app) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        val uri = i?.data ?: return
        if (i.action == Intent.ACTION_VIEW) app.open(this, PdfItem.fromUri(this, uri))
    }
}
