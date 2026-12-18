package cl.anteverto.app.analisis

/**
 * Tipos de institución, para agrupar y para los mensajes al usuario.
 */
enum class Categoria {
    BANCO,
    PAGOS,
    ENVIOS,
    ADUANA,
    GOBIERNO,
    BENEFICIOS_SOCIALES,
    SALUD,
    REGULADOR,
    POLICIA,
    TRANSPORTE,
    JUEGOS_DE_AZAR,
    RETAIL,
    TELECOMUNICACIONES,
    PUNTOS_Y_VIAJES,
    STREAMING
}

/**
 * Un dominio oficial de una institución chilena.
 *
 * @param dominio       Dominio registrable oficial, sin "www." (ej. "bancoestado.cl").
 * @param nombre        Nombre que verá el usuario (ej. "BancoEstado").
 * @param categoria     Tipo de institución.
 * @param palabrasClave Palabras que los estafadores usan para imitar a esta marca
 *                      (ej. "bancoestado"). Se usan después para detectar imitaciones.
 */
data class DominioOficial(
    val dominio: String,
    val nombre: String,
    val categoria: Categoria,
    val palabrasClave: List<String>
)