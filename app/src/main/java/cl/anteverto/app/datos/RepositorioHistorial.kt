package cl.anteverto.app.datos

import cl.anteverto.app.analisis.ResultadoMensaje
import kotlinx.coroutines.flow.Flow

/** Lo que la app necesita del historial, sin saber que por dentro es Room. */
interface RepositorioHistorial {
    fun entradas(): Flow<List<EntradaHistorial>>
    suspend fun guardar(resultado: ResultadoMensaje)
    suspend fun borrarTodo()
}

class RepositorioHistorialRoom(
    private val dao: HistorialDao,
    private val reloj: () -> Long = System::currentTimeMillis
) : RepositorioHistorial {

    companion object {
        const val MAXIMO = 100
    }

    override fun entradas(): Flow<List<EntradaHistorial>> = dao.todas()

    override suspend fun guardar(resultado: ResultadoMensaje) {
        dao.insertar(ConvertidorHistorial.aEntrada(resultado, reloj()))
        dao.dejarSoloLasUltimas(MAXIMO)
    }

    override suspend fun borrarTodo() = dao.borrarTodo()
}

/** Convierte un resultado del análisis en una fila del historial (sin datos personales). */
object ConvertidorHistorial {

    const val SIN_LINK = "Mensaje sin links"

    fun aEntrada(resultado: ResultadoMensaje, fecha: Long): EntradaHistorial {
        // Se guarda el link más riesgoso del mensaje
        val principal = resultado.links.maxByOrNull { it.nivel.ordinal * 1000 + it.puntos }
        return EntradaHistorial(
            fecha = fecha,
            nivel = resultado.nivel.name,
            sitio = principal?.url?.dominioRegistrable ?: SIN_LINK,
            titulo = resultado.titulo,
            cantidadLinks = resultado.links.size
        )
    }
}