package cl.anteverto.app.ui.revisar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.NivelRiesgo
import cl.anteverto.app.analisis.ResultadoMensaje
import cl.anteverto.app.datos.RepositorioHistorial
import cl.anteverto.app.remoto.CombinadorResultados
import cl.anteverto.app.remoto.EstadoEnLinea
import cl.anteverto.app.remoto.EstadoReporte
import cl.anteverto.app.remoto.PreparadorUrls
import cl.anteverto.app.remoto.ReportadorRemoto
import cl.anteverto.app.remoto.VeredictoRemoto
import cl.anteverto.app.remoto.VerificadorRemoto
import cl.anteverto.app.seguridad.DecisionApertura
import cl.anteverto.app.seguridad.PoliticaApertura
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Guarda el estado de la pantalla "Revisar":
 * el texto que pegó la persona, el resultado del análisis y los avisos.
 * Al estar en un ViewModel, no se pierde si se gira el celular.
 *
 * Flujo: primero se muestra al instante la revisión del celular, y después
 * (si hay internet) se mejora con la revisión en línea del servidor.
 * Si la persona quiere, puede reportar los sitios de estafa.
 */
class RevisarViewModel(
    private val historial: RepositorioHistorial? = null,
    private val verificador: VerificadorRemoto? = null,
    private val reportador: ReportadorRemoto? = null
) : ViewModel() {

    companion object {
        /**
         * Seguridad: un texto gigante armado a propósito podría hacer que las
         * expresiones regulares demoren muchísimo (ataque ReDoS). Un SMS real
         * nunca pasa de unos cientos de caracteres.
         */
        const val LIMITE_CARACTERES = 5000
    }

    var texto by mutableStateOf("")
        private set

    var resultado by mutableStateOf<ResultadoMensaje?>(null)
        private set

    var aviso by mutableStateOf<String?>(null)
        private set

    var estadoEnLinea by mutableStateOf(EstadoEnLinea.NO_APLICA)
        private set

    /**
     * Cuántas veces llegó algo compartido desde otra app.
     * La pantalla lo usa para saltarse el inicio e ir directo al resultado.
     */
    var compartidos by mutableIntStateOf(0)
        private set

    /**
     * Cómo va el reporte de cada URL. Se mantiene mientras la app está abierta,
     * así no se reporta dos veces el mismo sitio.
     */
    var reportes by mutableStateOf<Map<String, EstadoReporte>>(emptyMap())
        private set

    /**
     * Link que se puede abrir solo, sin preguntar (cuando Anteverto es el navegador).
     * Solo se llena con sitios OFICIALES y seguros; todo lo demás muestra el resultado.
     * La pantalla lo abre en el navegador de verdad y llama a [linkAbierto].
     */
    var linkParaAbrirSolo by mutableStateOf<String?>(null)
        private set

    /** Cambia cada vez que se revisa o se edita, para descartar respuestas viejas del servidor. */
    private var revision = 0
    private var trabajoEnLinea: Job? = null

    fun cambiarTexto(nuevo: String) {
        if (nuevo.length > LIMITE_CARACTERES) {
            texto = nuevo.take(LIMITE_CARACTERES)
            aviso = "El texto es muy largo. Solo se revisarán los primeros 5.000 caracteres."
        } else {
            texto = nuevo
            aviso = null
        }
        resultado = null
        linkParaAbrirSolo = null
        cancelarEnLinea()
    }

    fun pegar(textoCopiado: String?) {
        if (textoCopiado.isNullOrBlank()) {
            aviso = "No hay nada copiado. Primero mantén presionado el mensaje y elige \"Copiar\"."
            return
        }
        cambiarTexto(textoCopiado)
    }

    /**
     * Texto que llegó al compartir desde otra app (WhatsApp, SMS, correo, navegador).
     * Seguridad: se trata igual que lo pegado, como texto NO confiable
     * (mismo límite de caracteres y mismo análisis). Nunca se abre nada solo.
     */
    fun recibirCompartido(textoCompartido: String?) {
        compartidos++
        if (textoCompartido.isNullOrBlank()) {
            limpiar()
            aviso = "No llegó ningún texto. Copia el mensaje y usa el botón \"Pegar\"."
            return
        }
        cambiarTexto(textoCompartido)
        revisar()
    }

    /**
     * Link que la persona tocó en otra app, cuando Anteverto es el navegador predeterminado.
     * Seguridad: se trata igual que un mensaje compartido (texto NO confiable).
     * Solo un sitio oficial y seguro se abre sin preguntar; un link acortado, sospechoso,
     * peligroso o simplemente desconocido siempre muestra el resultado primero.
     */
    fun recibirLink(url: String?) {
        compartidos++
        if (url.isNullOrBlank()) {
            limpiar()
            aviso = "No llegó ningún link. Copia el mensaje y usa el botón \"Pegar\"."
            return
        }
        cambiarTexto(url)
        revisar()
        linkParaAbrirSolo = linkOficialSeguro(resultado)
    }

    /** La pantalla ya abrió el link en el navegador: no se vuelve a abrir. */
    fun linkAbierto() {
        linkParaAbrirSolo = null
    }

    private fun linkOficialSeguro(r: ResultadoMensaje?): String? {
        if (r == null) return null
        val link = r.links.singleOrNull() ?: return null
        if (r.nivel != NivelRiesgo.SEGURO || !link.esOficial) return null
        val decision = PoliticaApertura.decidir(link, r.nivel) as? DecisionApertura.Permitida
            ?: return null
        if (decision.dobleConfirmacion || decision.advertencia != null) return null
        return decision.url
    }

    fun revisar() {
        if (texto.isBlank()) {
            aviso = "Primero pega el mensaje o link que recibiste."
            return
        }
        aviso = null
        cancelarEnLinea()

        // 1) Revisión del celular: inmediata y sin internet
        val local = MotorAnalisis.analizarMensaje(texto)
        resultado = local

        val urls = PreparadorUrls.urlsARevisar(local)
        val remoto = verificador
        if (remoto == null || urls.isEmpty()) {
            estadoEnLinea = EstadoEnLinea.NO_APLICA
            guardarEnHistorial(local)
            return
        }

        // 2) Revisión en línea: solo se envían las URLs limpias, nunca el mensaje
        estadoEnLinea = EstadoEnLinea.REVISANDO
        val miRevision = revision
        trabajoEnLinea = viewModelScope.launch {
            val respuestas = coroutineScope {
                urls.map { url -> async { url to remoto.verificar(url) } }.awaitAll()
            }
            if (miRevision != revision) return@launch   // la persona ya cambió el texto

            val remotos = respuestas.mapNotNull { (url, r) -> r?.let { url to it } }.toMap()
            val final = CombinadorResultados.combinar(local, remotos)

            // Si la persona ya volvió atrás, no se le abre de nuevo la pantalla de resultado
            if (resultado != null) resultado = final

            estadoEnLinea = if (remotos.values.any { it.veredicto != VeredictoRemoto.NO_REVISADO }) {
                EstadoEnLinea.LISTO
            } else {
                EstadoEnLinea.NO_DISPONIBLE
            }
            guardarEnHistorial(final)
        }
    }

    /**
     * Envía el reporte. Solo se llama después de que la persona confirma.
     * Si ya se envió (o se está enviando), no se repite.
     */
    fun reportar(url: String) {
        val r = reportador ?: return
        val actual = reportes[url]
        if (actual == EstadoReporte.ENVIANDO || actual == EstadoReporte.ENVIADO) return

        reportes = reportes + (url to EstadoReporte.ENVIANDO)
        viewModelScope.launch {
            val estado = r.reportar(url)
            reportes = reportes + (url to estado)
        }
    }

    fun volver() {
        resultado = null
    }

    fun limpiar() {
        texto = ""
        resultado = null
        aviso = null
        linkParaAbrirSolo = null
        cancelarEnLinea()
    }

    private fun cancelarEnLinea() {
        revision++
        trabajoEnLinea?.cancel()
        trabajoEnLinea = null
        estadoEnLinea = EstadoEnLinea.NO_APLICA
    }

    private fun guardarEnHistorial(r: ResultadoMensaje) {
        historial?.let { repo ->
            viewModelScope.launch { repo.guardar(r) }
        }
    }
}