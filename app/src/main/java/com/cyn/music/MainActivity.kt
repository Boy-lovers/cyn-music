package com.cyn.music

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cyn.music.ui.CynApp

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        com.cyn.music.media.IslandState.appVisible = true
    }

    override fun onStop() {
        super.onStop()
        com.cyn.music.media.IslandState.appVisible = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        com.cyn.music.data.Prefs.init(this)
        com.cyn.music.data.Library.init(this)
        setContent { CynApp() }
    }
}
