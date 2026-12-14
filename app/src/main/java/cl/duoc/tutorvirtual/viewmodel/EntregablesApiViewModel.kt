
package cl.duoc.tutorvirtual.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import cl.duoc.tutorvirtual.data.remote.EntregableRemoto
import cl.duoc.tutorvirtual.data.remote.EntregablesRemoteRepository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ==========================================
// TUTOR VIRTUAL ESUCAR - PLAN B
// VIEWMODEL API REST
//
// Arquitectura MVVM
// Retrofit + Node.js + SQLite
//
// Operaciones:
// GET    Consultar
// POST   Crear
// PUT    Actualizar
// DELETE Eliminar
// ==========================================

class EntregablesApiViewModel(
    private val repository: EntregablesRemoteRepository =
        EntregablesRemoteRepository()
) : ViewModel() {

    // ======================================
    // ESTADOS DE LA PANTALLA
    // ======================================

    private val _entregables =
        MutableStateFlow<List<EntregableRemoto>>(
            emptyList()
        )

    val entregables: StateFlow<List<EntregableRemoto>> =
        _entregables.asStateFlow()

    private val _cargando =
        MutableStateFlow(false)

    val cargando: StateFlow<Boolean> =
        _cargando.asStateFlow()

    private val _error =
        MutableStateFlow<String?>(null)

    val error: StateFlow<String?> =
        _error.asStateFlow()

    private val _mensaje =
        MutableStateFlow<String?>(null)

    val mensaje: StateFlow<String?> =
        _mensaje.asStateFlow()

    private val _guardando =
        MutableStateFlow(false)

    val guardando: StateFlow<Boolean> =
        _guardando.asStateFlow()

    // ======================================
    // GET - LISTAR ENTREGABLES
    // ======================================

    fun cargarEntregables(
        etapaId: Int? = null
    ) {
        viewModelScope.launch {

            if (_cargando.value) {
                return@launch
            }

            _cargando.value = true
            _error.value = null

            try {

                val respuesta =
                    repository.listar(etapaId)

                if (respuesta.ok) {

                    _entregables.value =
                        respuesta.datos

                    Log.i(
                        "ESUCAR_API",
                        "Entregables recibidos: " +
                                respuesta.datos.size
                    )

                } else {

                    _error.value =
                        "El servidor no pudo " +
                                "entregar los datos."
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                Log.e(
                    "ESUCAR_API",
                    "Error consultando entregables",
                    e
                )

                _error.value =
                    "No se pudo conectar con " +
                            "el servidor ESUCAR."

            } finally {

                _cargando.value = false
            }
        }
    }

    // ======================================
    // POST - CREAR ENTREGABLE
    // ======================================

    fun crearEntregable(
        etapaId: Int,
        titulo: String,
        descripcion: String
    ) {

        if (_guardando.value) {
            return
        }

        if (etapaId !in 1..5) {
            _error.value =
                "Selecciona una etapa válida."
            return
        }

        if (titulo.isBlank()) {
            _error.value =
                "El título es obligatorio."
            return
        }

        if (descripcion.isBlank()) {
            _error.value =
                "La descripción es obligatoria."
            return
        }

        viewModelScope.launch {

            _guardando.value = true
            _error.value = null
            _mensaje.value = null

            try {

                val respuesta =
                    repository.crear(
                        etapaId = etapaId,
                        titulo = titulo.trim(),
                        descripcion =
                            descripcion.trim(),
                        estado = "pendiente"
                    )

                if (respuesta.ok) {

                    _mensaje.value =
                        "Entregable creado correctamente."

                    cargarEntregables()

                } else {

                    _error.value =
                        respuesta.mensaje
                            ?: "No se pudo crear " +
                                    "el entregable."
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                Log.e(
                    "ESUCAR_API",
                    "Error creando entregable",
                    e
                )

                _error.value =
                    "Error al crear el entregable."

            } finally {

                _guardando.value = false
            }
        }
    }

    // ======================================
    // PUT - ACTUALIZAR ENTREGABLE
    // ======================================

    fun actualizarEntregable(
        id: Int,
        titulo: String,
        descripcion: String,
        estado: String
    ) {

        if (_guardando.value) {
            return
        }

        if (id <= 0) {
            _error.value =
                "Identificador inválido."
            return
        }

        if (titulo.isBlank()) {
            _error.value =
                "El título es obligatorio."
            return
        }

        if (descripcion.isBlank()) {
            _error.value =
                "La descripción es obligatoria."
            return
        }

        if (estado.isBlank()) {
            _error.value =
                "El estado es obligatorio."
            return
        }

        viewModelScope.launch {

            _guardando.value = true
            _error.value = null
            _mensaje.value = null

            try {

                val respuesta =
                    repository.actualizar(
                        id = id,
                        titulo = titulo.trim(),
                        descripcion =
                            descripcion.trim(),
                        estado = estado.trim()
                    )

                if (respuesta.ok) {

                    _mensaje.value =
                        "Entregable actualizado correctamente."

                    cargarEntregables()

                } else {

                    _error.value =
                        respuesta.mensaje
                            ?: "No se pudo actualizar " +
                                    "el entregable."
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                Log.e(
                    "ESUCAR_API",
                    "Error actualizando entregable",
                    e
                )

                _error.value =
                    "Error al actualizar el entregable."

            } finally {

                _guardando.value = false
            }
        }
    }

    // ======================================
    // DELETE - ELIMINAR ENTREGABLE
    // ======================================

    fun eliminarEntregable(
        id: Int
    ) {

        if (_guardando.value) {
            return
        }

        if (id <= 0) {
            _error.value =
                "Identificador inválido."
            return
        }

        viewModelScope.launch {

            _guardando.value = true
            _error.value = null
            _mensaje.value = null

            try {

                val respuesta =
                    repository.eliminar(id)

                if (respuesta.ok) {

                    _mensaje.value =
                        "Entregable eliminado correctamente."

                    cargarEntregables()

                } else {

                    _error.value =
                        respuesta.mensaje
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                Log.e(
                    "ESUCAR_API",
                    "Error eliminando entregable",
                    e
                )

                _error.value =
                    "Error al eliminar el entregable."

            } finally {

                _guardando.value = false
            }
        }
    }

    // ======================================
    // LIMPIAR MENSAJES
    // ======================================

    fun limpiarMensajes() {
        _error.value = null
        _mensaje.value = null
    }
}
