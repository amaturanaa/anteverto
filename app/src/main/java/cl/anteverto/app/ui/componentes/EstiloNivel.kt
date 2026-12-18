package cl.anteverto.app.ui.componentes

import androidx.compose.ui.graphics.Color
import cl.anteverto.app.analisis.NivelRiesgo
import cl.anteverto.app.ui.theme.FondoPeligro
import cl.anteverto.app.ui.theme.FondoSeguro
import cl.anteverto.app.ui.theme.FondoSospechoso
import cl.anteverto.app.ui.theme.NaranjoSospechoso
import cl.anteverto.app.ui.theme.RojoPeligro
import cl.anteverto.app.ui.theme.VerdeSeguro

/**
 * Cómo se ve cada nivel de riesgo.
 * Siempre se usan juntos color + símbolo + palabra, nunca solo el color
 * (así lo entienden también personas con daltonismo o que usan lector de pantalla).
 */
data class EstiloNivel(
    val fondo: Color,
    val color: Color,
    val simbolo: String,
    val etiqueta: String
)

fun estiloDe(nivel: NivelRiesgo): EstiloNivel = when (nivel) {
    NivelRiesgo.PELIGROSO -> EstiloNivel(FondoPeligro, RojoPeligro, "✖", "PELIGROSO")
    NivelRiesgo.SOSPECHOSO -> EstiloNivel(FondoSospechoso, NaranjoSospechoso, "⚠", "SOSPECHOSO")
    NivelRiesgo.SEGURO -> EstiloNivel(FondoSeguro, VerdeSeguro, "✔", "SEGURO")
}