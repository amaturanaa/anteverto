package cl.anteverto.app.seguridad

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Abre un link en el navegador del celular.
 * Solo recibe links que ya pasaron por [PoliticaApertura].
 *
 * Privacidad: el link NO se escribe en Log ni se envía a ningún lado.
 */
object AbridorLinks {

    /** @return true si se pudo abrir, false si no hay navegador o el link no es http/https. */
    fun abrir(context: Context, url: String): Boolean {
        val uri = Uri.parse(url)

        // Última revisión antes de salir de la app (defensa en profundidad)
        if (uri.scheme !in setOf("http", "https") || uri.host.isNullOrBlank()) return false

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)   // solo apps que abren páginas web
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}