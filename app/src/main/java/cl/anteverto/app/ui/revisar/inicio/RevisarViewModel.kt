package cl.anteverto.app.ui.revisar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.ResultadoMensaje

/**
 * Guarda el estado de la pantalla "Revisar":
 * el texto que pegó la persona, el resultado del análisis y los avisos.
 * Al estar en un ViewModel, no se pierde si se gira el celular.
 */
class RevisarViewModel : ViewModel() {

    /** Lo que la persona escribió o pegó. */
    var texto by mutableStateOf("")
        private set

    /** El resultado del análisis (null si todavía no se revisa nada). */
    var resultado by mutableStateOf<ResultadoMensaje?>(null)
        private set

    /** Un aviso para la persona, por ejemplo si presiona "Revisar" sin pegar nada. */
    var aviso by mutableStateOf<String?>(null)
        private set

    fun cambiarTexto(nuevo: String) {
        texto = nuevo
        aviso = null
        resultado = null   // si cambia el texto, el resultado anterior ya no sirve
    }

    /** Pega lo que hay en el portapapeles. */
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
        resultado = MotorAnalisis.analizarMensaje(texto)
    }

    fun limpiar() {
        texto = ""
        resultado = null
        aviso = null
    }
}