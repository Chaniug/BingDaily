package io.github.chaniug.bingdaily

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.chaniug.bingdaily.ui.BingDailyApp
import io.github.chaniug.bingdaily.ui.theme.BingDailyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BingDailyTheme {
                BingDailyApp()
            }
        }
    }
}
