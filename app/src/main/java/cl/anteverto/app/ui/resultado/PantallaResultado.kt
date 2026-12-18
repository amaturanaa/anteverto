package cl.anteverto.app.ui.resultado

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.ResultadoLink
import cl.anteverto.app.analisis.ResultadoMensaje
import cl.anteverto.app.ui.componentes.estiloDe
import cl.anteverto.app.ui.theme.AntevertoTheme
import cl.anteverto.app.ui.theme.TextoOscuro

/**
 * Muestra el resultado del análisis: el veredicto grande, a dónde lleva
 * realmente cada link y por qué lo consideramos seguro, sospechoso o peligroso.
 */
@Composable
fun PantallaResultado(
    resultado: ResultadoMensaje,
    onVolver: () -> Unit,
    onRevisarOtro: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        TextButton(
            onClick = onVolver,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text("← Volver", style = MaterialTheme.typography.labelLarge)
        }

        TarjetaVeredicto(resultado)

        if (resultado.tieneLinks) {
            val varios = resultado.links.size > 1
            resultado.links.forEachIndexed { indice, link ->
                TarjetaLink(link = link, numero = if (varios) indice + 1 else null)
            }
        } else if (resultado.senalesTexto.isNotEmpty()) {
            TarjetaMotivos(
                titulo = "Por qué lo decimos",
                motivos = resultado.senalesTexto.map { it.motivo }
            )
        }

        Button(
            onClick = onRevisarOtro,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Revisar otro mensaje", style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** El veredicto grande: símbolo, palabra, título y consejo. */
@Composable
private fun TarjetaVeredicto(resultado: ResultadoMensaje) {
    val estilo = estiloDe(resultado.nivel)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = estilo.fondo)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // El símbolo es decorativo: el lector de pantalla lee la palabra de abajo
            Text(
                text = estilo.simbolo,
                fontSize = 56.sp,
                color = estilo.color,
                modifier = Modifier.clearAndSetSemantics { }
            )
            Text(
                text = estilo.etiqueta,
                style = MaterialTheme.typography.headlineMedium,
                color = estilo.color
            )
            Text(
                text = resultado.titulo,
                style = MaterialTheme.typography.titleLarge,
                color = TextoOscuro,
                textAlign = TextAlign.Center
            )
            Text(
                text = resultado.consejo,
                style = MaterialTheme.typography.bodyLarge,
                color = TextoOscuro,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Detalle de un link: a qué sitio lleva de verdad y los motivos. */
@Composable
private fun TarjetaLink(link: ResultadoLink, numero: Int?) {
    val estilo = estiloDe(link.nivel)
    val colorTexto = MaterialTheme.colorScheme.onSurface
    val colorSuave = MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = estilo.simbolo,
                    fontSize = 24.sp,
                    color = estilo.color,
                    modifier = Modifier.clearAndSetSemantics { }
                )
                Text(
                    text = if (numero != null) "Link $numero: ${estilo.etiqueta}" else "El link: ${estilo.etiqueta}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorTexto
                )
            }

            Text("Te lleva a:", style = MaterialTheme.typography.bodyMedium, color = colorSuave)
            Text(
                text = link.url.host,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorTexto
            )

            // Si el nombre largo esconde otro sitio, lo decimos claro
            if (link.url.host != link.url.dominioRegistrable && !link.url.host.removePrefix("www.").equals(link.url.dominioRegistrable)) {
                Text(
                    text = "El sitio real es: ${link.url.dominioRegistrable}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorTexto
                )
            }

            if (link.motivos.isNotEmpty()) {
                Text(
                    text = "Por qué:",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorTexto
                )
                link.motivos.forEach { motivo ->
                    FilaMotivo(motivo)
                }
            }
        }
    }
}

/** Lista de motivos cuando el mensaje no tiene links. */
@Composable
private fun TarjetaMotivos(titulo: String, motivos: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            motivos.forEach { FilaMotivo(it) }
        }
    }
}

@Composable
private fun FilaMotivo(motivo: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = motivo,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Preview(name = "Resultado peligroso", showBackground = true, heightDp = 1100)
@Composable
private fun PantallaResultadoPeligrosoPreview() {
    val resultado = MotorAnalisis.analizarMensaje(
        "BancoEstado: su cuenta fue bloqueada. Ingrese a https://bancoestado.cl.verificar.xyz/login"
    )
    AntevertoTheme(darkTheme = false) {
        PantallaResultado(resultado = resultado, onVolver = {}, onRevisarOtro = {})
    }
}

@Preview(
    name = "Resultado seguro (oscuro)",
    showBackground = true,
    heightDp = 900,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PantallaResultadoSeguroPreview() {
    val resultado = MotorAnalisis.analizarMensaje("Revisa tu Aporte Familiar en https://www.aportefamiliar.cl")
    AntevertoTheme(darkTheme = true) {
        PantallaResultado(resultado = resultado, onVolver = {}, onRevisarOtro = {})
    }
}