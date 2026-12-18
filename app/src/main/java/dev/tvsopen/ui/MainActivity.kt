package dev.tvsopen.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.navigation.NavHostController
import dev.tvsopen.ui.navigation.AppNavHost
import dev.tvsopen.ui.navigation.RememberAppNavController
import dev.tvsopen.ui.theme.MaddyBike

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaddyBike {
                Surface {
                    val navController = RememberAppNavController()
                    AppNavHost(navController)
                }
            }
        }
    }
}