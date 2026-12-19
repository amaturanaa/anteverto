package cl.anteverto.app.remoto

import android.util.Log
import cl.anteverto.app.BuildConfig
import kotlin.coroutines.cancellation.CancellationException

/**
 * Revisa una URL con el servidor de Anteverto.
 * La respuesta del servidor también se trata como NO confiable: se valida y se recorta.
 */
class VerificadorBackend(private val api: ApiAnteverto) : VerificadorRemoto {

    override suspend fun verificar(url: String): ResultadoRemoto? = try {
        val r = api.analizar(SolicitudAnalisisDto(url))
        ResultadoRemoto(
            veredicto = VeredictoRemoto.desde(r.veredicto),
            destinoReal = r.destinoReal
                ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?.take(2048),
            motivos = r.motivos.orEmpty().take(10).map { it.take(300) }
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Sin internet, servidor caído, 429 (demasiadas consultas), respuesta rara...
        // La app sigue con su revisión propia.
        // Solo en debug se registra el TIPO de error (nunca la URL) para poder diagnosticar.
        if (BuildConfig.DEBUG) {
            Log.w("Anteverto", "Servidor no disponible: ${e.javaClass.simpleName}: ${e.message?.take(120)}")
        }
        null
    }
}