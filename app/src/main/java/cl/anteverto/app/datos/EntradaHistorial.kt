package cl.anteverto.app.datos

import androidx.room.Entity
import androidx.room.PrimaryKey
import cl.anteverto.app.analisis.NivelRiesgo

/**
 * Una fila del historial.
 * Privacidad: NO se guarda el mensaje ni el link completo, solo el sitio,
 * el nivel, el título y la fecha.
 */
@Entity(tableName = "historial")
data class EntradaHistorial(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val nivel: String,
    val sitio: String,
    val titulo: String,
    val cantidadLinks: Int
) {
    fun nivelRiesgo(): NivelRiesgo =
        runCatching { NivelRiesgo.valueOf(nivel) }.getOrDefault(NivelRiesgo.SOSPECHOSO)
}