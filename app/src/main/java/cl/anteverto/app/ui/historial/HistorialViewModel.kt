package cl.anteverto.app.ui.historial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.anteverto.app.datos.EntradaHistorial
import cl.anteverto.app.datos.RepositorioHistorial
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistorialViewModel(private val repositorio: RepositorioHistorial) : ViewModel() {

    val entradas: StateFlow<List<EntradaHistorial>> = repositorio.entradas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun borrarTodo() {
        viewModelScope.launch { repositorio.borrarTodo() }
    }
}