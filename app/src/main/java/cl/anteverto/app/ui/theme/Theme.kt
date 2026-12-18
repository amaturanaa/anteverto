package cl.anteverto.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/** Modo claro: fondo pergamino, púrpura imperial y oro viejo. */
private val EsquemaClaro = lightColorScheme(
    primary = PurpuraImperial,
    onPrimary = Blanco,
    primaryContainer = PurpuraSuave,
    onPrimaryContainer = PurpuraProfundo,
    secondary = OroViejo,
    onSecondary = Blanco,
    background = Pergamino,
    onBackground = TextoOscuro,
    surface = Pergamino,
    onSurface = TextoOscuro,
    surfaceVariant = PergaminoOscuro,
    onSurfaceVariant = TextoGris,
    outline = TextoGris,
    error = RojoPeligro,
    onError = Blanco
)

/** Modo oscuro: fondo grafito, púrpura imperial y dorado. */
private val EsquemaOscuro = darkColorScheme(
    primary = PurpuraImperialClaro,
    onPrimary = Blanco,
    primaryContainer = PurpuraProfundo,
    onPrimaryContainer = PurpuraSuave,
    secondary = Dorado,
    onSecondary = Grafito,
    background = Grafito,
    onBackground = TextoClaro,
    surface = Grafito,
    onSurface = TextoClaro,
    surfaceVariant = GrafitoClaro,
    onSurfaceVariant = TextoGrisClaro,
    outline = TextoGrisClaro,
    error = RojoPeligro,
    onError = Blanco
)

/**
 * Tema de Anteverto. Usa modo claro u oscuro según la configuración del celular.
 */
@Composable
fun AntevertoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Typography,
        content = content
    )
}