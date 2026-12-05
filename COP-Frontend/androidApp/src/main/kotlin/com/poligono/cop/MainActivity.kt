package com.poligono.cop

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.poligono.cop.plataforma.ContextoAndroid

/**
 * Punto de entrada en Android. Muestra App(), que vive en el módulo shared.
 * Extiende FragmentActivity (y no ComponentActivity) porque BiometricPrompt lo necesita.
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Todas las pantallas empiezan con la franja guinda: íconos claros en la barra de estado
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)

        // Almacenamiento local, notificaciones, recordatorios y GPS necesitan el contexto de la app
        ContextoAndroid.iniciar(applicationContext)

        val acceso = AccesoBiometricoAndroid(this)

        setContent {
            App(acceso)
        }
    }
}
