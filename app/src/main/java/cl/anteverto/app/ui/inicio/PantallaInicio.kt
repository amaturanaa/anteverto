package cl.anteverto.app.ui.inicio

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.anteverto.app.R
import cl.anteverto.app.ui.theme.AntevertoTheme

/**
 * Pantalla de bienvenida: logo, nombre, eslogan y botón para empezar.
 */
@Composable
fun PantallaInicio(
    onComenzar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_anteverto),
            contentDescription = "Logo de Anteverto",
            modifier = Modifier.size(200.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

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

@Preview(name = "Modo claro", showBackground = true, heightDp = 800)
@Composable
private fun PantallaInicioClaroPreview() {
    AntevertoTheme(darkTheme = false) {
        PantallaInicio(onComenzar = {})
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
        PantallaInicio(onComenzar = {})
    }
}