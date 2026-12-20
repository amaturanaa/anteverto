package cl.anteverto.app.ui.resultado

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.anteverto.app.analisis.ExtractorUrl
import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.ResultadoLink
import cl.anteverto.app.analisis.ResultadoMensaje
import cl.anteverto.app.remoto.EstadoEnLinea
import cl.anteverto.app.remoto.EstadoReporte
import cl.anteverto.app.seguridad.AbridorLinks
import cl.anteverto.app.seguridad.DecisionApertura
import cl.anteverto.app.seguridad.PoliticaApertura
import cl.anteverto.app.seguridad.PoliticaReporte
import cl.anteverto.app.ui.componentes.estiloDe
import cl.anteverto.app.ui.theme.AntevertoTheme
import cl.anteverto.app.ui.theme.TextoOscuro

/**
 * Muestra el resultado del análisis: el veredicto grande, a dónde lleva
 * realmente cada link, por qué, (solo si es seguro hacerlo) un botón para abrirlo
 * y, si el link es de estafa, un botón para reportarlo.
 */
@Composable
fun PantallaResultado(
    resultado: ResultadoMensaje,
    onVolver: () -> Unit,
    onRevisarOtro: () -> Unit,
    modifier: Modifier = Modifier,
    estadoEnLinea: EstadoEnLinea = EstadoEnLinea.NO_APLICA,
    estadoReportes: Map<String, EstadoReporte> = emptyMap(),
    onReportar: ((String) -> Unit)? = null
) {
    val contexto = LocalContext.current
    val abrir: (String) -> Unit = { url ->
        if (!AbridorLinks.abrir(contexto, url)) {
            Toast.makeText(contexto, "No pudimos abrir el link en este celular.", Toast.LENGTH_LONG).show()
        }
    }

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
        AvisoEnLinea(estadoEnLinea)

        if (resultado.tieneLinks) {
            val varios = resultado.links.size > 1
            resultado.links.forEachIndexed { indice, link ->
                val urlReporte = if (onReportar != null) PoliticaReporte.urlAReportar(link) else null
                TarjetaLink(
                    link = link,
                    numero = if (varios) indice + 1 else null,
                    decision = PoliticaApertura.decidir(link, resultado.nivel),
                    onAbrir = abrir,
                    urlReporte = urlReporte,
                    estadoReporte = urlReporte?.let { estadoReportes[it] },
                    onReportar = { url -> onReportar?.invoke(url) }
                )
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

/** Cuenta si el resultado también se revisó en línea (o por qué no). */
@Composable
private fun AvisoEnLinea(estado: EstadoEnLinea) {
    val texto = when (estado) {
        EstadoEnLinea.NO_APLICA -> return
        EstadoEnLinea.REVISANDO -> "Consultando también a Google…"
        EstadoEnLinea.LISTO -> "Revisado también con Google Safe Browsing."
        EstadoEnLinea.NO_DISPONIBLE ->
            "No se pudo revisar en línea. Este resultado es solo con la revisión del celular."
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (estado == EstadoEnLinea.REVISANDO) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
        }
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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

/** Detalle de un link: a qué sitio lleva de verdad, los motivos y si se puede abrir. */
@Composable
private fun TarjetaLink(
    link: ResultadoLink,
    numero: Int?,
    decision: DecisionApertura,
    onAbrir: (String) -> Unit,
    urlReporte: String? = null,
    estadoReporte: EstadoReporte? = null,
    onReportar: (String) -> Unit = {}
) {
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

            if (link.url.host.removePrefix("www.") != link.url.dominioRegistrable) {
                Text(
                    text = "El sitio real es: ${link.url.dominioRegistrable}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorTexto
                )
            }

            // Si era un link acortado, el servidor descubrió a dónde lleva realmente
            link.destinoReal?.let { destino ->
                Text("Este link acortado lleva realmente a:", style = MaterialTheme.typography.bodyMedium, color = colorSuave)
                Text(
                    text = ExtractorUrl.analizar(destino)?.host ?: destino,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorTexto
                )
            }

            if (link.motivos.isNotEmpty()) {
                Text("Por qué:", style = MaterialTheme.typography.titleMedium, color = colorTexto)
                link.motivos.forEach { FilaMotivo(it) }
            }

            when (decision) {
                is DecisionApertura.Bloqueada -> AvisoBloqueado(decision.motivo)
                is DecisionApertura.Permitida -> BotonAbrirConConfirmacion(decision, onAbrir)
            }

            urlReporte?.let { url ->
                SeccionReportar(
                    url = url,
                    estado = estadoReporte,
                    onReportar = onReportar,
                    onAbrir = onAbrir
                )
            }
        }
    }
}

/**
 * Reportar un sitio de estafa.
 * Siempre con confirmación: la persona ve qué se envía antes de enviarlo.
 * Privacidad: solo se envía el sitio, nunca el mensaje ni el número.
 */
@Composable
private fun SeccionReportar(
    url: String,
    estado: EstadoReporte?,
    onReportar: (String) -> Unit,
    onAbrir: (String) -> Unit
) {
    var confirmar by rememberSaveable { mutableStateOf(false) }
    val sitio = PoliticaReporte.sitioVisible(url)
    val colorSuave = MaterialTheme.colorScheme.onSurfaceVariant

    when (estado) {
        EstadoReporte.ENVIANDO -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
            Text("Enviando reporte…", style = MaterialTheme.typography.bodyLarge, color = colorSuave)
        }

        EstadoReporte.ENVIADO -> Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "✅ Gracias. Recibimos tu reporte.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Si ya escribiste tus datos o claves en ese sitio, llama a tu banco de inmediato.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = { onAbrir(PoliticaReporte.paginaGoogle(url)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Avisar también a Google", style = MaterialTheme.typography.labelLarge) }
            }
        }

        else -> {
            OutlinedButton(
                onClick = { confirmar = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("🚩 Reportar este sitio", style = MaterialTheme.typography.labelLarge)
            }
            when (estado) {
                EstadoReporte.ERROR -> Text(
                    "No pudimos enviar el reporte. Revisa tu internet e intenta de nuevo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorSuave
                )
                EstadoReporte.DEMASIADOS -> Text(
                    "Enviaste varios reportes seguidos. Espera un minuto e intenta de nuevo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorSuave
                )
                else -> {}
            }
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("¿Reportar este sitio como estafa?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = sitio,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Solo enviamos el nombre del sitio. Tu mensaje y tu número no se envían.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmar = false
                        onReportar(url)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Sí, reportar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmar = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancelar") }
            }
        )
    }
}

/** Cuando el link no se puede abrir: no hay botón, solo la explicación. */
@Composable
private fun AvisoBloqueado(motivo: String) {
    val estilo = estiloDe(cl.anteverto.app.analisis.NivelRiesgo.PELIGROSO)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = estilo.fondo)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "🔒",
                fontSize = 22.sp,
                modifier = Modifier.clearAndSetSemantics { }
            )
            Text(
                text = "No se puede abrir. $motivo",
                style = MaterialTheme.typography.bodyLarge,
                color = TextoOscuro,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Botón para abrir con confirmación.
 * paso 0 = nada abierto, 1 = primera confirmación, 2 = segunda (solo sospechosos).
 */
@Composable
private fun BotonAbrirConConfirmacion(
    decision: DecisionApertura.Permitida,
    onAbrir: (String) -> Unit
) {
    var paso by rememberSaveable { mutableIntStateOf(0) }

    OutlinedButton(
        onClick = { paso = 1 },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = if (decision.dobleConfirmacion) "Abrir de todas formas" else "Abrir sitio",
            style = MaterialTheme.typography.labelLarge
        )
    }

    // Primera confirmación: muestra el sitio real en grande
    if (paso == 1) {
        AlertDialog(
            onDismissRequest = { paso = 0 },
            title = { Text("¿Abrir este sitio?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Vas a entrar a:", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = decision.sitio,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    decision.advertencia?.let {
                        Text(it, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (decision.dobleConfirmacion) {
                            paso = 2
                        } else {
                            paso = 0
                            onAbrir(decision.url)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Sí, abrir") }
            },
            dismissButton = {
                TextButton(
                    onClick = { paso = 0 },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("No, volver") }
            }
        )
    }

    // Segunda confirmación (sospechosos): lo seguro es el botón destacado
    if (paso == 2) {
        AlertDialog(
            onDismissRequest = { paso = 0 },
            title = { Text("¿Estás seguro?") },
            text = {
                Text(
                    "Este sitio podría intentar robar tus datos. Si te pide claves, tu RUT o datos " +
                            "de tarjeta, ciérralo de inmediato.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = { paso = 0 },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("No abrir") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        paso = 0
                        onAbrir(decision.url)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Abrir igual") }
            }
        )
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
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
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

@Preview(name = "Resultado peligroso (bloqueado)", showBackground = true, heightDp = 1200)
@Composable
private fun PantallaResultadoPeligrosoPreview() {
    val resultado = MotorAnalisis.analizarMensaje(
        "BancoEstado: su cuenta fue bloqueada. Ingrese a https://bancoestado.cl.verificar.xyz/login"
    )
    AntevertoTheme(darkTheme = false) {
        PantallaResultado(
            resultado = resultado,
            onVolver = {},
            onRevisarOtro = {},
            estadoEnLinea = EstadoEnLinea.LISTO,
            onReportar = {}
        )
    }
}

@Preview(name = "Resultado sospechoso (revisando)", showBackground = true, heightDp = 1100)
@Composable
private fun PantallaResultadoSospechosoPreview() {
    val resultado = MotorAnalisis.analizarMensaje("Mira esta receta http://recetas-abuela.xyz/pan")
    AntevertoTheme(darkTheme = false) {
        PantallaResultado(
            resultado = resultado,
            onVolver = {},
            onRevisarOtro = {},
            estadoEnLinea = EstadoEnLinea.REVISANDO
        )
    }
}

@Preview(
    name = "Resultado seguro (oscuro)",
    showBackground = true,
    heightDp = 1000,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PantallaResultadoSeguroPreview() {
    val resultado = MotorAnalisis.analizarMensaje("Revisa tu Aporte Familiar en https://www.aportefamiliar.cl")
    AntevertoTheme(darkTheme = true) {
        PantallaResultado(resultado = resultado, onVolver = {}, onRevisarOtro = {})
    }
}