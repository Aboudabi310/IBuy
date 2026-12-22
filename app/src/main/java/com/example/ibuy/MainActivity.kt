package com.example.ibuy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.ibuy.ui.navigation.NavigazioneIBuy
import com.example.ibuy.ui.theme.IBuyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()//puoi usare lo schermo da lato a lato
        setContent {// accende ul motore su cui poi gira il progetto
            IBuyTheme {//passa colori e font
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->//soluzione al problema orologio
                    NavigazioneIBuy(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}