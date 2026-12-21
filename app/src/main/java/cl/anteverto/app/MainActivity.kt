package cl.anteverto.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.anteverto.app.datos.BaseDatosAnteverto
import cl.anteverto.app.datos.RepositorioHistorialRoom
import cl.anteverto.app.remoto.ClienteApi
import cl.anteverto.app.remoto.ReportadorBackend
import cl.anteverto.app.remoto.VerificadorBackend
import cl.anteverto.app.ui.historial.HistorialViewModel
import cl.anteverto.app.ui.historial.PantallaHistorial
import cl.anteverto.app.ui.inicio.PantallaInicio
import cl.anteverto.app.ui.resultado.PantallaResultado
import cl.anteverto.app.ui.revisar.PantallaRevisar
import cl.anteverto.app.ui.revisar.RevisarViewModel
import cl.anteverto.app.ui.theme.AntevertoTheme

class MainActivity : ComponentActivity() {

    private val repositorio by lazy {
        RepositorioHistorialRoom(BaseDatosAnteverto.obtener(applicationContext).historialDao())
    }

    /** El servidor de Anteverto. La dirección cambia según la versión (ver build.gradle.kts). */
    private val api by lazy { ClienteApi.crear(BuildConfig.URL_BACKEND) }
    private val verificador by lazy { VerificadorBackend(api) }
    private val reportador by lazy { ReportadorBackend(api) }

    private val revisarViewModel: RevisarViewModel by viewModels {
        viewModelFactory { initializer { RevisarViewModel(repositorio, verificador, reportador) } }
    }

    private val historialViewModel: HistorialViewModel by viewModels {
        viewModelFactory { initializer { HistorialViewModel(repositorio) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Tiene que ir ANTES de super.onCreate: muestra la pantalla de carga con el logo
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Solo la primera vez: al girar el celular no se vuelve a revisar lo mismo
        if (savedInstanceState == null) {
            recibirCompartido(intent)
        }
        enableEdgeToEdge()
        setContent {
            AntevertoTheme {
                AppAnteverto(
                    revisarViewModel = revisarViewModel,
                    historialViewModel = historialViewModel
                )
            }
        }
    }

    /** Si Anteverto ya estaba abierta y la persona comparte otro mensaje. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recibirCompartido(intent)
    }

    /**
     * Lo que llega al compartir desde otra app.
     * Seguridad: solo se acepta la acción "compartir" con texto; cualquier otra cosa se ignora.
     * Privacidad: el texto no se escribe en el Logcat.
     */
    private fun recibirCompartido(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        if (intent.type?.startsWith("text/") != true) return
        val texto = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        revisarViewModel.recibirCompartido(texto)
    }
}

/**
 * Controla qué pantalla se muestra:
 * Inicio → Revisar → Resultado, y Revisar → Historial.
 * Al compartir desde otra app se va directo al Resultado.
 */
@Composable
fun AppAnteverto(
    revisarViewModel: RevisarViewModel,
    historialViewModel: HistorialViewModel
) {
    var mostrarInicio by rememberSaveable { mutableStateOf(true) }
    var mostrarHistorial by rememberSaveable { mutableStateOf(false) }
    val resultado = revisarViewModel.resultado

    // Si llegó algo compartido, se va directo a revisar (sin la pantalla de inicio)
    LaunchedEffect(revisarViewModel.compartidos) {
        if (revisarViewModel.compartidos > 0) {
            mostrarInicio = false
            mostrarHistorial = false
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        val modificador = Modifier.padding(innerPadding)

        when {
            mostrarInicio -> PantallaInicio(
                onComenzar = { mostrarInicio = false },
                modifier = modificador
            )

            mostrarHistorial -> {
                BackHandler { mostrarHistorial = false }
                val entradas by historialViewModel.entradas.collectAsState()
                PantallaHistorial(
                    entradas = entradas,
                    onBorrarTodo = { historialViewModel.borrarTodo() },
                    onVolver = { mostrarHistorial = false },
                    modifier = modificador
                )
            }

            resultado != null -> {
                BackHandler { revisarViewModel.volver() }
                PantallaResultado(
                    resultado = resultado,
                    onVolver = { revisarViewModel.volver() },
                    onRevisarOtro = { revisarViewModel.limpiar() },
                    modifier = modificador,
                    estadoEnLinea = revisarViewModel.estadoEnLinea,
                    estadoReportes = revisarViewModel.reportes,
                    onReportar = { url -> revisarViewModel.reportar(url) }
                )
            }

            else -> PantallaRevisar(
                viewModel = revisarViewModel,
                modifier = modificador,
                onVerHistorial = { mostrarHistorial = true }
            )
        }
    }
}