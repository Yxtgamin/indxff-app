package com.indxff.user

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.core.ui.theme.IndTheme
import com.indxff.user.ads.AdManager
import com.indxff.user.ads.ConsentManager

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onStart() { super.onStart(); vm.setOnline(true) }
    override fun onStop() { super.onStop(); vm.setOnline(false) }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        ConsentManager.gather(this) { AdManager.init(applicationContext) }
        setContent {
            val dark by vm.dark.collectAsStateWithLifecycle()
            IndTheme(darkTheme = dark) {
                Surface(Modifier.fillMaxSize()) { UserRoot(vm) }
            }
        }
    }
}
