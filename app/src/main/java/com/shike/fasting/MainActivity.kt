package com.shike.fasting

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import com.shike.fasting.navigation.ShikeApp

class MainActivity : FragmentActivity() {

    private val shortcutTargetState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        shortcutTargetState.value = intent?.getStringExtra("shortcut_target")

        val container = (application as ShikeApplication).container

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            ShikeApp(
                container = container,
                windowSizeClass = windowSizeClass,
                hostActivity = this,
                initialShortcutTarget = shortcutTargetState.value,
                onConsumeShortcut = { shortcutTargetState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcutTargetState.value = intent.getStringExtra("shortcut_target")
    }
}
