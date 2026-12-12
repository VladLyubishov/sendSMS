package com.example.bulksms.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.bulksms.BulkSmsApp
import com.example.bulksms.ui.navigation.AppRoot
import com.example.bulksms.ui.theme.BulkSmsTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as BulkSmsApp).container

        setContent {
            BulkSmsTheme {
                AppRoot(container)
            }
        }
    }
}
