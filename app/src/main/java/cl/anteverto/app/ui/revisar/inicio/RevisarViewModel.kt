package cl.anteverto.app.ui.revisar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.ResultadoMensaje
import cl.anteverto.app.datos.RepositorioHistorial
import kotlinx.coroutines.launch

/**
 * Guarda el estado de la pantalla "Revisar":
 * el texto que pegó la persona, el resultado del análisis y los avisos.
 * Al estar en un ViewModel, no se pierde si se gira el celular.
 */
class RevisarViewModel(
    private val historial: RepositorioHistorial? = null
) : ViewModel() {

    companion object {
        /**
         * Seguridad: un texto gigante armado a propósito podría hacer que las
         * expresiones regulares demoren muchísimo (ataque ReDoS). Un SMS real
         * nunca pasa de unos cientos de caracteres.
         */
        const val LIMITE_CARACTERES = 5000
    }

    var texto by mutableStateOf("")
        private set

    var resultado by mutableStateOf<ResultadoMensaje?>(null)
        private set

    var aviso by mutableStateOf<String?>(null)
        private set

    fun cambiarTexto(nuevo: String) {
        if (nuevo.length > LIMITE_CARACTERES) {
            texto = nuevo.take(LIMITE_CARACTERES)
            aviso = "El texto es muy largo. Solo se revisarán los primeros 5.000 caracteres."
        } else {
            texto = nuevo
            aviso = null
        }
        resultado = null
    }

    fun pegar(textoCopiado: String?) {
        if (textoCopiado.isNullOrBlank()) {
            aviso = "No hay nada copiado. Primero mantén presionado el mensaje y elige \"Copiar\"."
            return
        }
        cambiarTexto(textoCopiado)
    }

    fun revisar() {
        if (texto.isBlank()) {
            aviso = "Primero pega el mensaje o link que recibiste."
            return
        }
        aviso = null
        val nuevo = MotorAnalisis.analizarMensaje(texto)
        resultado = nuevo
        historial?.let { repo ->
            viewModelScope.launch { repo.guardar(nuevo) }
        }
    }

    fun volver() {
        resultado = null
    }

    fun limpiar() {
        texto = ""
        resultado = null
        aviso = null
    }
}