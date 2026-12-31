package com.yingye.comics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yingye.comics.ui.ManXiaApp
import com.yingye.comics.ui.theme.ManXiaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ManXiaTheme {
                ManXiaApp()
            }
        }
    }
}
