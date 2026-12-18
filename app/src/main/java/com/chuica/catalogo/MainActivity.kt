package com.chuica.catalogo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.chuica.catalogo.ui.navigation.ChuicaApp
import com.chuica.catalogo.ui.theme.ChuicaCatalogoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ChuicaApplication).container
        setContent {
            ChuicaCatalogoTheme {
                ChuicaApp(container)
            }
        }
    }
}
