package com.example.espalearn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.espalearn.navigation.AppNavHost
import com.example.espalearn.ui.screens.bienvenida.BienvenidaGate
import com.example.espalearn.ui.screens.conexion.ConexionLocalRoute
import com.example.espalearn.ui.theme.EspaLearn_turco_espaniolTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as EspaLearnApplication).appContainer

        setContent {
            EspaLearn_turco_espaniolTheme {
                val navController = rememberNavController()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Compuerta de entrada: no monta servidor, perfil ni mapa
                    // hasta que la persona pulse «Entrar».
                    BienvenidaGate(modifier = Modifier.padding(innerPadding)) {
                        if (BuildConfig.DEMO_LOCAL) {
                            ConexionLocalRoute(appContainer.conexionLocal, Modifier.padding(innerPadding)) { configurar ->
                                AppNavHost(appContainer, navController, onConfigurarConexion = configurar)
                            }
                        } else {
                            AppNavHost(appContainer, navController, modifier = Modifier.padding(innerPadding))
                        }
                    }
                }
            }
        }
    }
}
