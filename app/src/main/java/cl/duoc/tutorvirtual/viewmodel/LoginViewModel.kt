
package cl.duoc.tutorvirtual.viewmodel

import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

import cl.duoc.tutorvirtual.data.AuthApiService
import cl.duoc.tutorvirtual.data.AuthRepository
import cl.duoc.tutorvirtual.data.AuthRetrofitClient
import cl.duoc.tutorvirtual.data.EstudianteDemo
import cl.duoc.tutorvirtual.data.ResultadoLogin
import cl.duoc.tutorvirtual.data.SesionSeguraStore
import cl.duoc.tutorvirtual.data.SesionGuardada
import cl.duoc.tutorvirtual.data.remote.SesionJwt

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import org.json.JSONObject
import retrofit2.HttpException

// ======================================================
// TUTOR VIRTUAL ESUCAR
// LOGIN CON SESION PERSISTENTE
// RETROFIT + NODE.JS + SQLITE + JWT
// ALMACENAMIENTO CIFRADO CON ANDROID KEYSTORE
// ======================================================

// Las dependencias se reciben por constructor (con valores por defecto)
// para poder reemplazarlas por dobles de prueba en las pruebas unitarias.
// @JvmOverloads mantiene el constructor (Application) que usa viewModel().
class LoginViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = AuthRepository(),
    private val sesionSeguraStore: SesionSeguraStore =
        SesionSeguraStore(application),
    private val authApi: AuthApiService = AuthRetrofitClient.api
) : AndroidViewModel(application) {

    private val mutexSesion = Mutex()

    private val rolesPermitidos = setOf(
        "estudiante",
        "docente",
        "coordinador",
        "administrador"
    )

    private val _estudianteActual =
        MutableStateFlow<EstudianteDemo?>(null)

    val estudianteActual: StateFlow<EstudianteDemo?> =
        _estudianteActual.asStateFlow()

    private val _mensajeError =
        MutableStateFlow<String?>(null)

    val mensajeError: StateFlow<String?> =
        _mensajeError.asStateFlow()

    private val _restaurandoSesion =
        MutableStateFlow(true)

    val restaurandoSesion: StateFlow<Boolean> =
        _restaurandoSesion.asStateFlow()

    private val _iniciandoSesion =
        MutableStateFlow(false)

    val iniciandoSesion: StateFlow<Boolean> =
        _iniciandoSesion.asStateFlow()

    private val _tokenJWT =
        MutableStateFlow<String?>(null)

    val tokenJWT: StateFlow<String?> =
        _tokenJWT.asStateFlow()

    private val _rolActual =
        MutableStateFlow<String?>(null)

    val rolActual: StateFlow<String?> =
        _rolActual.asStateFlow()

    private var versionSesion = 0

    init {
        // El JWT en memoria se recuperara desde
        // el almacenamiento cifrado si sigue vigente.
        SesionJwt.cerrarSesion()

        restaurarSesion()
    }

    // ==================================================
    // CONSTRUIR USUARIO PARA LA INTERFAZ
    // ==================================================

    private fun construirEstudiante(
        identificador: String,
        nombre: String,
        curso: String
    ): EstudianteDemo {

        return EstudianteDemo(
            identificador = identificador,
            nombre = nombre,
            curso = curso,
            claveDemo = ""
        )
    }

    // ==================================================
    // LIMPIAR ESTADO EN MEMORIA
    // ==================================================

    private fun limpiarEstado() {

        SesionJwt.cerrarSesion()

        _tokenJWT.value = null
        _rolActual.value = null
        _estudianteActual.value = null
    }

    // ==================================================
    // LEER VENCIMIENTO REAL DEL JWT
    // ==================================================

    private fun vencimientoJwt(
        token: String
    ): Long? {

        return try {

            val partes = token.split(".")

            if (partes.size != 3) {
                return null
            }

            val contenido = Base64.decode(
                partes[1],
                Base64.URL_SAFE or
                        Base64.NO_WRAP or
                        Base64.NO_PADDING
            )

            val datos = JSONObject(
                String(contenido, Charsets.UTF_8)
            )

            if (!datos.has("exp")) {
                return null
            }

            val segundos = datos.getLong("exp")

            if (
                segundos <= 0L ||
                segundos > Long.MAX_VALUE / 1000L
            ) {
                return null
            }

            segundos * 1000L

        } catch (e: Exception) {
            null
        }
    }

    // ==================================================
    // RESTAURAR SESION AL ABRIR LA APLICACION
    // ==================================================

    private fun restaurarSesion() {

        val versionInicial = versionSesion

        viewModelScope.launch {

            _restaurandoSesion.value = true

            try {

                mutexSesion.withLock {

                    val sesion = withContext(
                        Dispatchers.IO
                    ) {
                        sesionSeguraStore.recuperarSesion()
                    }

                    if (
                        sesion == null ||
                        versionInicial != versionSesion
                    ) {
                        return@withLock
                    }

                    val rolGuardado =
                        sesion.rol.trim().lowercase()

                    val vencimiento =
                        vencimientoJwt(sesion.token)

                    if (
                        rolGuardado !in rolesPermitidos ||
                        vencimiento == null ||
                        vencimiento <=
                        System.currentTimeMillis()
                    ) {

                        withContext(Dispatchers.IO) {
                            sesionSeguraStore.cerrarSesion()
                        }

                        return@withLock
                    }

                    // Consultar al backend para verificar
                    // que el token siga siendo aceptado.
                    val respuesta =
                        authApi
                            .verificarSesion(
                                "Bearer ${sesion.token}"
                            )

                    val perfil = respuesta.datos

                    val rolServidor =
                        perfil?.rol
                            ?.trim()
                            ?.lowercase()

                    val idServidor =
                        perfil?.identificador

                    if (
                        !respuesta.ok ||
                        rolServidor !in rolesPermitidos ||
                        (
                                !idServidor.isNullOrBlank() &&
                                        idServidor != sesion.identificador
                                )
                    ) {

                        withContext(Dispatchers.IO) {
                            sesionSeguraStore.cerrarSesion()
                        }

                        return@withLock
                    }

                    if (
                        versionInicial != versionSesion
                    ) {
                        return@withLock
                    }

                    val nombreActual =
                        perfil?.nombre
                            ?.takeIf { it.isNotBlank() }
                            ?: sesion.nombre

                    val cursoActual =
                        perfil?.curso ?: sesion.curso

                    val estudiante =
                        construirEstudiante(
                            identificador =
                                sesion.identificador,
                            nombre = nombreActual,
                            curso = cursoActual
                        )

                    // Primero recuperar el JWT para Retrofit.
                    SesionJwt.guardarToken(
                        sesion.token
                    )

                    _tokenJWT.value = sesion.token

                    _rolActual.value = rolServidor

                    _estudianteActual.value = estudiante

                    _mensajeError.value = null
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {

                limpiarEstado()

                if (
                    e.code() == 401 ||
                    e.code() == 403
                ) {

                    // El servidor rechazo el token.
                    withContext(Dispatchers.IO) {
                        sesionSeguraStore.cerrarSesion()
                    }

                    _mensajeError.value =
                        "Tu sesión venció. Inicia sesión nuevamente."

                } else {

                    _mensajeError.value =
                        "No se pudo verificar la sesión. " +
                                "Revisa la conexión con el servidor."
                }

            } catch (e: Exception) {

                limpiarEstado()

                // Ante un problema de conexion no se
                // borra automaticamente el JWT cifrado.
                // Asi puede reintentarse al abrir la app.
                _mensajeError.value =
                    "No se pudo recuperar la sesión. " +
                            "Revisa que el servidor ESUCAR esté funcionando."

            } finally {

                _restaurandoSesion.value = false
            }
        }
    }

    // ==================================================
    // INICIAR SESION CON API REST
    // ==================================================

    suspend fun iniciarSesion(
        identificador: String,
        contrasena: String
    ): Boolean {

        if (
            _restaurandoSesion.value ||
            _iniciandoSesion.value
        ) {
            return false
        }

        _mensajeError.value = null

        if (identificador.isBlank()) {

            _mensajeError.value =
                "Ingresa tu identificador."

            return false
        }

        if (contrasena.isBlank()) {

            _mensajeError.value =
                "Ingresa tu contraseña."

            return false
        }

        val versionInicial = versionSesion

        _iniciandoSesion.value = true

        return try {

            val resultado =
                authRepository.iniciarSesion(
                    identificador = identificador,
                    contrasena = contrasena
                )

            mutexSesion.withLock {

                if (versionInicial != versionSesion) {
                    return@withLock false
                }

                when (resultado) {

                    is ResultadoLogin.Exito -> {

                        val usuario = resultado.usuario

                        val rol =
                            usuario.rol.trim().lowercase()

                        val vencimiento =
                            vencimientoJwt(resultado.token)

                        if (
                            rol !in rolesPermitidos ||
                            vencimiento == null ||
                            vencimiento <=
                            System.currentTimeMillis()
                        ) {

                            limpiarEstado()

                            _mensajeError.value =
                                "El servidor entregó una sesión inválida."

                            return@withLock false
                        }

                        val duracionMillis =
                            resultado.duracionSegundos
                                .coerceIn(1L, 86400L) *
                                    1000L

                        val vencimientoFinal = minOf(
                            vencimiento,
                            System.currentTimeMillis() +
                                    duracionMillis
                        )

                        val sesion = SesionGuardada(
                            token = resultado.token,
                            identificador =
                                usuario.identificador,
                            nombre = usuario.nombre,
                            curso = usuario.curso,
                            rol = rol,
                            expiraEnMillis =
                                vencimientoFinal
                        )

                        // Guardar JWT cifrado antes de
                        // permitir el ingreso a la app.
                        withContext(Dispatchers.IO) {
                            sesionSeguraStore.guardarSesion(
                                sesion
                            )
                        }

                        if (
                            versionInicial != versionSesion
                        ) {
                            return@withLock false
                        }

                        SesionJwt.guardarToken(
                            resultado.token
                        )

                        _tokenJWT.value =
                            resultado.token

                        _rolActual.value = rol

                        _estudianteActual.value =
                            construirEstudiante(
                                identificador =
                                    usuario.identificador,
                                nombre = usuario.nombre,
                                curso = usuario.curso
                            )

                        _mensajeError.value = null

                        true
                    }

                    is ResultadoLogin.Error -> {

                        limpiarEstado()

                        _mensajeError.value =
                            resultado.mensaje

                        false
                    }
                }
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {

            limpiarEstado()

            _mensajeError.value =
                "Ocurrió un problema al iniciar sesión."

            false

        } finally {

            _iniciandoSesion.value = false
        }
    }

    // ==================================================
    // CERRAR SESION
    // ==================================================

    fun cerrarSesion() {

        versionSesion++

        limpiarEstado()

        _mensajeError.value = null
        _iniciandoSesion.value = false

        viewModelScope.launch {

            mutexSesion.withLock {

                try {

                    withContext(Dispatchers.IO) {
                        sesionSeguraStore.cerrarSesion()
                    }

                } catch (e: CancellationException) {
                    throw e

                } catch (e: Exception) {

                    _mensajeError.value =
                        "No se pudo borrar la sesión guardada."
                }
            }
        }
    }

    // ==================================================
    // CONSULTAR SI LA SESION ESTA ACTIVA
    // ==================================================

    fun tieneSesionActiva(): Boolean {

        val token = _tokenJWT.value

        val vencimiento = token?.let {
            vencimientoJwt(it)
        }

        return _estudianteActual.value != null &&
                SesionJwt.tieneToken() &&
                vencimiento != null &&
                vencimiento > System.currentTimeMillis()
    }

    // ==================================================
    // LIMPIAR MENSAJES
    // ==================================================

    fun limpiarError() {
        _mensajeError.value = null
    }
}
