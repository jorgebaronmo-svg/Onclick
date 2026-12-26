package com.onclick.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.onclick.app.ui.navigation.OnclickNavGraph
import com.onclick.app.ui.theme.OnclickTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as OnclickApp).container
        setContent {
            OnclickTheme {
                OnclickNavGraph(container = container)
            }
        }
    }
}
