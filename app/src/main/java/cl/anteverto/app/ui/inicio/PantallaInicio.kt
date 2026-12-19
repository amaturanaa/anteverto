package cl.anteverto.app.ui.inicio

import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.anteverto.app.R
import cl.anteverto.app.ui.theme.AntevertoTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pantalla de bienvenida: el logo se llena de color desde abajo (como un líquido),
 * y después aparecen el nombre, el eslogan y el botón para empezar.
 *
 * @param animar false para mostrarlo todo de inmediato (vistas previas).
 */
@Composable
fun PantallaInicio(
    onComenzar: () -> Unit,
    modifier: Modifier = Modifier,
    animar: Boolean = true
) {
    // rememberSaveable: si se gira el celular, la animación no se repite
    var logoListo by rememberSaveable { mutableStateOf(!animar) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LogoQueSeLlena(
            yaLleno = logoListo,
            alTerminar = { logoListo = true },
            modifier = Modifier.size(200.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        AnimatedVisibility(
            visible = logoListo,
            enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 6 }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ANTEVERTO",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Anticípate a la amenaza",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Te avisa antes de que abras un link peligroso.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(48.dp))

                // Botón grande: mínimo 64 dp de alto para que sea fácil de tocar
                Button(
                    onClick = onComenzar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(text = "Comenzar", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * El logo apagado (solo el contorno tenue) y el color subiendo desde abajo,
 * con una ola suave arriba, como espuma.
 *
 * Accesibilidad: si la persona desactivó las animaciones del celular,
 * el logo aparece lleno de inmediato.
 */
@Composable
private fun LogoQueSeLlena(
    yaLleno: Boolean,
    alTerminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val sinAnimaciones = remember {
        Settings.Global.getFloat(
            contexto.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }

    val llenado = remember { Animatable(if (yaLleno || sinAnimaciones) 1f else 0f) }

    // La ola se mueve de lado a lado mientras el color sube
    val ola = rememberInfiniteTransition(label = "ola")
    val fase by ola.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "fase"
    )

    LaunchedEffect(Unit) {
        if (llenado.value < 1f) {
            llenado.animateTo(1f, tween(durationMillis = 2200, easing = FastOutSlowInEasing))
        }
        alTerminar()
    }

    val logo = painterResource(id = R.drawable.logo_anteverto)

    Box(modifier = modifier) {
        // 1) El contorno apagado
        Image(
            painter = logo,
            contentDescription = null,
            alpha = 0.18f,
            modifier = Modifier.fillMaxSize()
        )

        // 2) El color, recortado por un "líquido" que sube con una ola arriba
        Image(
            painter = logo,
            contentDescription = "Logo de Anteverto",
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val progreso = llenado.value
                    if (progreso >= 1f) {
                        drawContent()
                        return@drawWithContent
                    }
                    val nivel = size.height * (1f - progreso)
                    // La ola es más alta a la mitad y queda plana al llenarse
                    val amplitud = size.height * 0.04f * sin(PI * progreso).toFloat()
                    val liquido = Path().apply {
                        moveTo(0f, nivel)
                        val pasos = 32
                        for (i in 0..pasos) {
                            val x = size.width * i / pasos
                            val y = nivel + amplitud * sin(fase + (3f * PI.toFloat() * i / pasos))
                            lineTo(x, y)
                        }
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    clipPath(liquido) {
                        this@drawWithContent.drawContent()
                    }
                }
        )
    }
}

@Preview(name = "Modo claro", showBackground = true, heightDp = 800)
@Composable
private fun PantallaInicioClaroPreview() {
    AntevertoTheme(darkTheme = false) {
        PantallaInicio(onComenzar = {}, animar = false)
    }
}

@Preview(
    name = "Modo oscuro",
    showBackground = true,
    heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PantallaInicioOscuroPreview() {
    AntevertoTheme(darkTheme = true) {
        PantallaInicio(onComenzar = {}, animar = false)
    }
}