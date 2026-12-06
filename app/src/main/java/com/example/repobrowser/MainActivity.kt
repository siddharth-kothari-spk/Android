package com.example.repobrowser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.repobrowser.navigation.AppNavHost
import com.example.repobrowser.ui.theme.RepoBrowserTheme

/**
 * The app has exactly one Activity. Everything the user sees is a @Composable
 * destination inside [AppNavHost] -- this is the equivalent of a single
 * UIHostingController / NavigationStack root in SwiftUI.
 *
 * There is no view controller lifecycle to manage here: no viewDidLoad, no
 * deinit, no viewWillAppear. Compose re-renders functions as state changes.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RepoBrowserTheme {
                AppNavHost()
            }
        }
    }
}
