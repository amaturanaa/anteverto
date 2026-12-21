package cl.anteverto.app.ui.revisar

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.anteverto.app.ui.theme.AntevertoTheme
import kotlinx.coroutines.launch

/**
 * Pantalla donde la persona pega el mensaje o link que recibió y lo revisa.
 */
@Composable
fun PantallaRevisar(
    viewModel: RevisarViewModel,
    modifier: Modifier = Modifier,
    onVerHistorial: () -> Unit = {}
) {
    // Privacidad: el portapapeles se lee SOLO cuando la persona presiona "Pegar"
    val portapapeles = LocalClipboard.current
    val alcance = rememberCoroutineScope()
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
            supportingText = {
                Text("${viewModel.texto.length} de ${RevisarViewModel.LIMITE_CARACTERES} caracteres")
            },
            minLines = 5
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    alcance.launch {
                        val texto = portapapeles.getClipEntry()?.clipData
                            ?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)?.text?.toString()
                        viewModel.pegar(texto)
                    }
                },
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

        // Botón al historial: con borde y ancho completo, para que se note que se puede tocar
        OutlinedButton(
            onClick = onVerHistorial,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = botonRedondeado
        ) {
            // El reloj es decorativo: el lector de pantalla solo lee el texto
            Text(
                text = "🕘",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clearAndSetSemantics { }
            )
            Spacer(Modifier.width(10.dp))
            Text("Mensajes revisados", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview(name = "Revisar - claro", showBackground = true, heightDp = 900)
@Composable
private fun PantallaRevisarPreview() {
    val viewModel = RevisarViewModel().apply {
        cambiarTexto("Correos Chile: su paquete está retenido. Pague las tasas en https://correoschile-tasas.top/pago")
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
    AntevertoTheme(darkTheme = true) {
        PantallaRevisar(viewModel = RevisarViewModel())
    }
}