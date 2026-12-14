
package cl.duoc.tutorvirtual.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tutorvirtual.data.remote.ClimaActual
import cl.duoc.tutorvirtual.data.remote.ClimaApiService
import cl.duoc.tutorvirtual.data.remote.ClimaRetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ClimaUiState(
    val cargando: Boolean = false,
    val clima: ClimaActual? = null,
    val error: String? = null
)

class ClimaViewModel(
    private val api: ClimaApiService = ClimaRetrofitClient.api
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClimaUiState())

    val uiState: StateFlow<ClimaUiState> =
        _uiState.asStateFlow()

    init {
        cargarClima()
    }

    fun cargarClima() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                cargando = true,
                error = null
            )

            try {
                val respuesta =
                    api.obtenerClima()

                _uiState.value = ClimaUiState(
                    cargando = false,
                    clima = respuesta.actual,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    cargando = false,
                    error = "No se pudo consultar el clima. " +
                            "Revisa tu conexión a Internet."
                )
            }
        }
    }
}
