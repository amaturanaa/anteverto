package cl.anteverto.app.remoto

import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.NivelRiesgo
import cl.anteverto.app.analisis.ResultadoLink
import cl.anteverto.app.analisis.ResultadoMensaje

/**
 * Junta el análisis del celular con lo que respondió el servidor.
 *
 * Regla de oro: el resultado en línea solo puede SUBIR el nivel de riesgo, nunca bajarlo.
 * Si el celular dice PELIGROSO y Google no lo conoce, sigue siendo PELIGROSO.
 */
object CombinadorResultados {

    private const val TITULO_GOOGLE = "Peligroso: Google lo reporta como sitio de estafa"
    private const val CONSEJO_PELIGROSO =
        "No abras el link ni entregues ningún dato. Borra el mensaje y, si quieres, denúncialo."

    /**
     * @param local    el resultado del celular.
     * @param remotos  lo que respondió el servidor, por URL enviada (ver [PreparadorUrls]).
     */
    fun combinar(local: ResultadoMensaje, remotos: Map<String, ResultadoRemoto>): ResultadoMensaje {
        if (remotos.isEmpty() || local.links.isEmpty()) return local

        val links = local.links.map { link ->
            val clave = PreparadorUrls.paraServidor(link.url)
            val remoto = clave?.let { remotos[it] } ?: return@map link
            combinarLink(link, remoto, local)
        }

        val peor = links.maxByOrNull { it.nivel.ordinal }!!
        val nivel = maxOf(local.nivel, peor.nivel)
        return local.copy(
            links = links,
            nivel = nivel,
            titulo = if (nivel == local.nivel) local.titulo else peor.titulo,
            consejo = if (nivel == local.nivel) local.consejo else peor.consejo
        )
    }

    private fun combinarLink(link: ResultadoLink, remoto: ResultadoRemoto, local: ResultadoMensaje): ResultadoLink {
        var resultado = link.copy(
            destinoReal = remoto.destinoReal,
            revisadoEnLinea = remoto.veredicto != VeredictoRemoto.NO_REVISADO,
            motivos = (remoto.motivos + link.motivos).distinct()
        )

        // 1) Google lo conoce como peligroso
        if (remoto.veredicto == VeredictoRemoto.AMENAZA_CONOCIDA) {
            resultado = resultado.copy(
                nivel = NivelRiesgo.PELIGROSO,
                titulo = TITULO_GOOGLE,
                consejo = CONSEJO_PELIGROSO
            )
        }

        // 2) Si era acortado, el destino real también se revisa con las reglas del celular
        //    (ej. un bit.ly que lleva a "bancoestado-seguro.top")
        remoto.destinoReal?.let { destino ->
            val delDestino = MotorAnalisis.analizarLink(destino, local.senalesTexto)
            if (delDestino != null && delDestino.nivel.ordinal > resultado.nivel.ordinal) {
                resultado = resultado.copy(
                    nivel = delDestino.nivel,
                    titulo = delDestino.titulo,
                    consejo = delDestino.consejo,
                    motivos = (resultado.motivos + delDestino.motivos).distinct()
                )
            }
        }
        return resultado
    }
}