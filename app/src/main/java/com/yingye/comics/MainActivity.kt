package com.yingye.comics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yingye.comics.data.AppUpdateManager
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

    override fun onResume() {
        super.onResume()
        // 用户从「安装未知应用」授权页返回后自动继续安装已下载的更新
        runCatching { AppUpdateManager.onActivityResume(applicationContext) }
    }
}
