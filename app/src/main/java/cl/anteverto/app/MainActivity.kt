package cl.anteverto.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cl.anteverto.app.ui.inicio.PantallaInicio
import cl.anteverto.app.ui.revisar.PantallaRevisar
import cl.anteverto.app.ui.revisar.RevisarViewModel
import cl.anteverto.app.ui.theme.AntevertoTheme

class MainActivity : ComponentActivity() {

    private val revisarViewModel: RevisarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AntevertoTheme {
                AppAnteverto(revisarViewModel = revisarViewModel)
            }
        }
    }
}

/**
 * Controla qué pantalla se muestra.
 * (Más adelante esto se reemplaza por navegación entre varias pantallas.)
 */
@Composable
fun AppAnteverto(revisarViewModel: RevisarViewModel) {
    var mostrarInicio by rememberSaveable { mutableStateOf(true) }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        if (mostrarInicio) {
            PantallaInicio(
                onComenzar = { mostrarInicio = false },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            PantallaRevisar(
                viewModel = revisarViewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}