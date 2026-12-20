package cl.anteverto.app.remoto

import android.util.Log
import cl.anteverto.app.BuildConfig
import kotlin.coroutines.cancellation.CancellationException

/**
 * Envía un reporte al servidor de Anteverto.
 * Privacidad: la URL NO se escribe en el Logcat (ni en debug).
 */
class ReportadorBackend(private val api: ApiAnteverto) : ReportadorRemoto {

    override suspend fun reportar(url: String): EstadoReporte = try {
        EstadoReporte.desdeCodigo(api.reportar(SolicitudReporteDto(url)).code())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (BuildConfig.DEBUG) {
            Log.w("Anteverto", "No se pudo enviar el reporte: ${e.javaClass.simpleName}")
        }
        EstadoReporte.ERROR
    }
}