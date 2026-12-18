package cl.anteverto.app.ui.revisar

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.anteverto.app.analisis.NivelRiesgo
import cl.anteverto.app.analisis.ResultadoMensaje
import cl.anteverto.app.ui.theme.AntevertoTheme
import cl.anteverto.app.ui.theme.FondoPeligro
import cl.anteverto.app.ui.theme.FondoSeguro
import cl.anteverto.app.ui.theme.FondoSospechoso
import cl.anteverto.app.ui.theme.NaranjoSospechoso
import cl.anteverto.app.ui.theme.RojoPeligro
import cl.anteverto.app.ui.theme.TextoOscuro
import cl.anteverto.app.ui.theme.VerdeSeguro

/**
 * Pantalla donde la persona pega el mensaje o link que recibió y lo revisa.
 */
@Composable
fun PantallaRevisar(
    viewModel: RevisarViewModel,
    modifier: Modifier = Modifier
) {
    val portapapeles = LocalClipboardManager.current
    val botonRedondeado = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Revisa un mensaje",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Copia el mensaje o link que recibiste por SMS, correo o WhatsApp, y pégalo aquí.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = viewModel.texto,
            onValueChange = { viewModel.cambiarTexto(it) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
            label = { Text("Mensaje o link") },
            minLines = 5
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.pegar(portapapeles.getText()?.text) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp),
                shape = botonRedondeado
            ) {
                Text("Pegar", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { viewModel.limpiar() },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp),
                shape = botonRedondeado
            ) {
                Text("Borrar", style = MaterialTheme.typography.labelLarge)
            }
        }

        Button(
            onClick = { viewModel.revisar() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            shape = botonRedondeado
        ) {
            Text("Revisar", style = MaterialTheme.typography.labelLarge)
        }

        viewModel.aviso?.let { aviso ->
            Text(
                text = aviso,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error
            )
        }

        viewModel.resultado?.let { resultado ->
            TarjetaResumen(resultado)
        }
    }
}

/**
 * Resumen del resultado: color + símbolo + texto (nunca solo el color).
 * En la siguiente tarjeta se reemplaza por la pantalla de resultado completa.
 */
@Composable
private fun TarjetaResumen(resultado: ResultadoMensaje) {
    val fondo: Color
    val color: Color
    val simbolo: String
    when (resultado.nivel) {
        NivelRiesgo.PELIGROSO -> { fondo = FondoPeligro; color = RojoPeligro; simbolo = "✖" }
        NivelRiesgo.SOSPECHOSO -> { fondo = FondoSospechoso; color = NaranjoSospechoso; simbolo = "⚠" }
        NivelRiesgo.SEGURO -> { fondo = FondoSeguro; color = VerdeSeguro; simbolo = "✔" }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = fondo)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = simbolo, fontSize = 32.sp, color = color)
                Text(
                    text = resultado.titulo,
                    style = MaterialTheme.typography.titleLarge,
                    color = color,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = resultado.consejo,
                style = MaterialTheme.typography.bodyLarge,
                color = TextoOscuro
            )
        }
    }
}

@Preview(name = "Revisar - claro", showBackground = true, heightDp = 900)
@Composable
private fun PantallaRevisarPreview() {
    val viewModel = RevisarViewModel().apply {
        cambiarTexto("Correos Chile: su paquete está retenido. Pague las tasas en https://correoschile-tasas.top/pago")
        revisar()
    }
    AntevertoTheme(darkTheme = false) {
        PantallaRevisar(viewModel = viewModel)
    }
}

@Preview(
    name = "Revisar - oscuro",
    showBackground = true,
    heightDp = 900,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PantallaRevisarOscuroPreview() {
    val viewModel = RevisarViewModel().apply {
        cambiarTexto("Revisa tu Aporte Familiar en https://www.aportefamiliar.cl")
        revisar()
    }
    AntevertoTheme(darkTheme = true) {
        PantallaRevisar(viewModel = viewModel)
    }
}