package cl.anteverto.app.seguridad

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Todo lo que tiene que ver con que Anteverto sea el "navegador predeterminado".
 *
 * Idea: si la persona elige Anteverto como navegador, cada link que toque en
 * WhatsApp, SMS o correo llega primero a Anteverto. Si es seguro, Anteverto lo
 * abre en el navegador de verdad (Chrome, Firefox...). Si no, muestra el resultado.
 *
 * Seguridad: Anteverto NUNCA se abre a sí misma un link. Siempre lo entrega a otro
 * navegador por su nombre de paquete; si no, el link volvería a Anteverto en un ciclo.
 */
object NavegadorPredeterminado {

    private const val CHROME = "com.android.chrome"

    /** Paquete que Android muestra cuando nadie es el predeterminado ("Abrir con..."). */
    private const val SELECTOR_DE_ANDROID = "android"

    /** true si Anteverto ya es el navegador predeterminado. */
    fun esPredeterminado(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                return roles.isRoleHeld(RoleManager.ROLE_BROWSER)
            }
        }
        return paquetePredeterminado(context) == context.packageName
    }

    /**
     * La ventana para elegir a Anteverto como navegador.
     * Android 10 o más nuevo: la ventana oficial del sistema.
     * Más antiguo, o si esa ventana no está disponible: los Ajustes de apps predeterminadas.
     */
    fun intentParaPedir(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_BROWSER) &&
                !roles.isRoleHeld(RoleManager.ROLE_BROWSER)
            ) {
                return roles.createRequestRoleIntent(RoleManager.ROLE_BROWSER)
            }
        }
        return intentAjustes()
    }

    /** Ajustes → Apps predeterminadas. Por si la persona dijo "No volver a preguntar". */
    fun intentAjustes(): Intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)

    /**
     * El navegador donde se abren los links seguros. Nunca es Anteverto.
     * Orden: el navegador predeterminado (si no es Anteverto) → Chrome → el primero que haya.
     * @return el nombre del paquete, o null si no hay ningún otro navegador instalado.
     */
    fun otroNavegador(context: Context): String? {
        val propio = context.packageName
        val predeterminado = paquetePredeterminado(context)
        if (predeterminado != null && predeterminado != propio && predeterminado != SELECTOR_DE_ANDROID) {
            return predeterminado
        }
        val instalados = navegadoresInstalados(context).filter { it != propio }
        return instalados.firstOrNull { it == CHROME } ?: instalados.firstOrNull()
    }

    private fun intentWeb(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE)

    private fun paquetePredeterminado(context: Context): String? {
        val pm = context.packageManager
        val info: ResolveInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(
                intentWeb(),
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intentWeb(), PackageManager.MATCH_DEFAULT_ONLY)
        }
        return info?.activityInfo?.packageName
    }

    private fun navegadoresInstalados(context: Context): List<String> {
        val pm = context.packageManager
        val lista: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intentWeb(),
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intentWeb(), PackageManager.MATCH_ALL)
        }
        return lista.map { it.activityInfo.packageName }.distinct()
    }
}