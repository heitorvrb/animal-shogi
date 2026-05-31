package com.heitorvrb.animalshogi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.heitorvrb.animalshogi.ui.AppRoot
import com.heitorvrb.animalshogi.ui.theme.AnimalShogiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnimalShogiTheme {
                AppRoot()
            }
        }
    }
}
