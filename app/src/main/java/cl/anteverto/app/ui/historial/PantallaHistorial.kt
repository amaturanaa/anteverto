package cl.anteverto.app.ui.historial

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.anteverto.app.datos.EntradaHistorial
import cl.anteverto.app.ui.componentes.estiloDe
import cl.anteverto.app.ui.theme.AntevertoTheme
import cl.anteverto.app.ui.theme.TextoOscuro
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Lista de los mensajes revisados, guardados solo en este celular. */
@Composable
fun PantallaHistorial(
    entradas: List<EntradaHistorial>,
    onBorrarTodo: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onVolver, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("← Volver", style = MaterialTheme.typography.labelLarge)
        }

        Text(
            text = "Mensajes revisados",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Se guardan solo en este celular. No guardamos el mensaje completo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (entradas.isEmpty()) {
            Text(
                text = "Todavía no has revisado ningún mensaje.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            entradas.forEach { TarjetaEntrada(it) }

            OutlinedButton(
                onClick = { confirmarBorrado = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Borrar historial", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Borrar el historial?") },
            text = { Text("Se borrarán todos los mensajes revisados. Esto no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    onBorrarTodo()
                    confirmarBorrado = false
                }) { Text("Sí, borrar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun TarjetaEntrada(entrada: EntradaHistorial) {
    val estilo = estiloDe(entrada.nivelRiesgo())

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = estilo.fondo)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    text = estilo.etiqueta,
                    style = MaterialTheme.typography.titleMedium,
                    color = estilo.color
                )
            }
            Text(
                text = entrada.sitio,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextoOscuro
            )
            Text(entrada.titulo, style = MaterialTheme.typography.bodyLarge, color = TextoOscuro)
            Text(formatearFecha(entrada.fecha), style = MaterialTheme.typography.bodyMedium, color = TextoOscuro)
        }
    }
}

private fun formatearFecha(milisegundos: Long): String =
    SimpleDateFormat("d 'de' MMMM yyyy, HH:mm", Locale.forLanguageTag("es-CL"))
        .format(Date(milisegundos))

private val ejemplos = listOf(
    EntradaHistorial(1, 1_766_090_000_000, "PELIGROSO", "bit.ly", "Este mensaje es una estafa", 1),
    EntradaHistorial(2, 1_766_000_000_000, "SEGURO", "tgr.cl", "El link es del sitio oficial", 1),
    EntradaHistorial(3, 1_765_900_000_000, "SOSPECHOSO", "Mensaje sin links", "Ten cuidado con este mensaje", 0)
)

@Preview(name = "Historial", showBackground = true, heightDp = 1000)
@Composable
private fun PantallaHistorialPreview() {
    AntevertoTheme(darkTheme = false) {
        PantallaHistorial(entradas = ejemplos, onBorrarTodo = {}, onVolver = {})
    }
}

@Preview(name = "Historial vacío (oscuro)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PantallaHistorialVacioPreview() {
    AntevertoTheme(darkTheme = true) {
        PantallaHistorial(entradas = emptyList(), onBorrarTodo = {}, onVolver = {})
    }
}