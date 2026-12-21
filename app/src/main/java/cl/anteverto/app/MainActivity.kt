package cl.anteverto.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.anteverto.app.datos.BaseDatosAnteverto
import cl.anteverto.app.datos.RepositorioHistorialRoom
import cl.anteverto.app.remoto.ClienteApi
import cl.anteverto.app.remoto.ReportadorBackend
import cl.anteverto.app.remoto.VerificadorBackend
import cl.anteverto.app.seguridad.AbridorLinks
import cl.anteverto.app.seguridad.NavegadorPredeterminado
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

    /** true si Anteverto ya es el navegador predeterminado (se revisa cada vez que se vuelve a la app). */
    private var esNavegador by mutableStateOf(false)

    /** Si la persona dijo que no (o "No volver a preguntar"), la próxima vez se abren los Ajustes. */
    private var abrirAjustesLaProxima = false

    private val pedirNavegador =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            esNavegador = NavegadorPredeterminado.esPredeterminado(this)
            if (!esNavegador) abrirAjustesLaProxima = true
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Tiene que ir ANTES de super.onCreate: muestra la pantalla de carga con el logo
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Solo la primera vez: al girar el celular no se vuelve a revisar lo mismo
        if (savedInstanceState == null) {
            recibir(intent)
        }
        enableEdgeToEdge()
        setContent {
            AntevertoTheme {
                AppAnteverto(
                    revisarViewModel = revisarViewModel,
                    historialViewModel = historialViewModel,
                    esNavegador = esNavegador,
                    onUsarComoNavegador = { usarComoNavegador() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // La persona pudo cambiar el navegador en Ajustes mientras la app estaba en segundo plano
        esNavegador = NavegadorPredeterminado.esPredeterminado(this)
    }

    /** Si Anteverto ya estaba abierta y la persona comparte otro mensaje o toca otro link. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recibir(intent)
    }

    private fun recibir(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> recibirCompartido(intent)
            Intent.ACTION_VIEW -> recibirLink(intent)
        }
    }

    /**
     * Link tocado en otra app (Anteverto como navegador).
     * Seguridad: otra app puede enviar cualquier cosa directo a esta pantalla,
     * así que se vuelve a revisar que sea http o https. Lo demás (intent:, file:,
     * content:, javascript:...) se ignora.
     * Privacidad: el link no se escribe en el Logcat.
     */
    private fun recibirLink(intent: Intent) {
        val uri = intent.data ?: return
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return
        revisarViewModel.recibirLink(uri.toString())
    }

    private fun usarComoNavegador() {
        val intent = if (abrirAjustesLaProxima) {
            NavegadorPredeterminado.intentAjustes()
        } else {
            NavegadorPredeterminado.intentParaPedir(this)
        }
        try {
            pedirNavegador.launch(intent)
        } catch (e: ActivityNotFoundException) {
            abrirAjustesLaProxima = true
        }
    }

    /**
     * Lo que llega al compartir desde otra app.
     * Seguridad: solo se acepta la acción "compartir" con texto; cualquier otra cosa se ignora.
     * Privacidad: el texto no se escribe en el Logcat.
     */
    private fun recibirCompartido(intent: Intent) {
        if (intent.type?.startsWith("text/") != true) return
        val texto = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        revisarViewModel.recibirCompartido(texto)
    }
}

/**
 * Controla qué pantalla se muestra:
 * Inicio → Revisar → Resultado, y Revisar → Historial.
 * Al compartir desde otra app, o al tocar un link, se va directo al Resultado.
 */
@Composable
fun AppAnteverto(
    revisarViewModel: RevisarViewModel,
    historialViewModel: HistorialViewModel,
    esNavegador: Boolean = false,
    onUsarComoNavegador: () -> Unit = {}
) {
    val contexto = LocalContext.current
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

    // Sitio oficial y seguro tocado en otra app: se abre al tiro en el navegador de verdad
    LaunchedEffect(revisarViewModel.linkParaAbrirSolo) {
        revisarViewModel.linkParaAbrirSolo?.let { url ->
            AbridorLinks.abrir(contexto, url)
            revisarViewModel.linkAbierto()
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
                onVerHistorial = { mostrarHistorial = true },
                mostrarOfertaNavegador = !esNavegador,
                onUsarComoNavegador = onUsarComoNavegador
            )
        }
    }
}