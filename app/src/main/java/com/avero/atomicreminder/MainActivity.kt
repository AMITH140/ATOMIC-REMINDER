package com.avero.atomicreminder

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.avero.atomicreminder.ui.AtomicApp
import com.avero.atomicreminder.ui.theme.AtomicTheme

class MainActivity : ComponentActivity() {
    private var notificationGranted by mutableStateOf(true)
    private var openFocus by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationGranted = granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshPermission()
        openFocus = intent.getBooleanExtra(EXTRA_OPEN_FOCUS, false)
        val app = application as AtomicReminderApplication
        app.container.adsConsent.gatherConsent(this)
        setContent {
            AtomicTheme {
                AtomicApp(
                    notificationGranted = notificationGranted,
                    onRequestNotifications = { requestNotifications() },
                    openFocus = openFocus,
                    onOpenFocusConsumed = { openFocus = false },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_FOCUS, false)) {
            openFocus = true
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermission()
        (application as AtomicReminderApplication).container.adsConsent.gatherConsent(this)
    }

    private fun refreshPermission() {
        notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        const val EXTRA_OPEN_FOCUS = "open_focus"
    }
}
