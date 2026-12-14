
package cl.duoc.tutorvirtual.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

import cl.duoc.tutorvirtual.ui.TutorVirtualApp
import cl.duoc.tutorvirtual.ui.screens.LoginScreen
import cl.duoc.tutorvirtual.ui.theme.LocalColoresEsucar
import cl.duoc.tutorvirtual.viewmodel.LoginViewModel

import kotlinx.coroutines.launch

// ======================================================
// TUTOR VIRTUAL ESUCAR
// NAVEGACION PRINCIPAL
//
// Login remoto con API REST y JWT
// Roles: estudiante, docente, coordinador, administrador
// Room + SQLite
// CRUD de entregables
// Diagnostico biometrico
// Camara academica
// Selector y adjuntos PDF
// Ubicacion GPS
// ======================================================

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    loginViewModel: LoginViewModel = viewModel()
) {

    val colores = LocalColoresEsucar.current
    val altoContraste = colores.fondo == Color.Black

    // ==============================================
    // ESTADOS DE AUTENTICACION
    // ==============================================

    val estudianteActual by
    loginViewModel.estudianteActual.collectAsState()

    val restaurandoSesion by
    loginViewModel.restaurandoSesion.collectAsState()

    val iniciandoSesion by
    loginViewModel.iniciandoSesion.collectAsState()

    // ==============================================
    // ROL REAL RECIBIDO DESDE NODE.JS
    // ==============================================

    val rolActual by
    loginViewModel.rolActual.collectAsState()

    val mensajeLoginHost = remember {
        SnackbarHostState()
    }

    val scope = rememberCoroutineScope()

    // ==============================================
    // PREPARAR SESION
    // ==============================================

    if (restaurandoSesion) {

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colores.fondo),
            contentAlignment = Alignment.Center
        ) {

            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment =
                    Alignment.CenterHorizontally,
                verticalArrangement =
                    Arrangement.spacedBy(20.dp)
            ) {

                CircularProgressIndicator(
                    color = if (altoContraste) {
                        Color.Yellow
                    } else {
                        colores.acento
                    }
                )

                Text(
                    text = "Tutor Virtual ESUCAR",
                    color = colores.texto,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Preparando inicio de sesión seguro...",
                    color = colores.textoSecundario,
                    fontSize = 14.sp
                )
            }
        }

        return
    }

    // ==============================================
    // LOGIN SIN SESION ACTIVA
    // ==============================================

    if (estudianteActual == null) {

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colores.fondo)
        ) {

            LoginScreen(
                modifier = Modifier.fillMaxSize(),

                onIniciarSesion = {
                        identificador,
                        contrasena ->

                    if (!loginViewModel.iniciandoSesion.value) {

                        scope.launch {

                            val ingresoCorrecto =
                                loginViewModel.iniciarSesion(
                                    identificador = identificador,
                                    contrasena = contrasena
                                )

                            if (ingresoCorrecto) {

                                loginViewModel.limpiarError()

                            } else {

                                val mensaje =
                                    loginViewModel.mensajeError.value
                                        ?: "No se pudo iniciar sesión."

                                mensajeLoginHost.showSnackbar(
                                    message = mensaje,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    }
                }
            )

            // ======================================
            // INDICADOR DURANTE EL LOGIN
            // ======================================

            if (iniciandoSesion) {

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Color.Black.copy(alpha = 0.45f)
                        ),
                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment =
                            Alignment.CenterHorizontally,
                        verticalArrangement =
                            Arrangement.spacedBy(16.dp)
                    ) {

                        CircularProgressIndicator(
                            color = Color.White
                        )

                        Text(
                            text = "Verificando credenciales...",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ======================================
            // MENSAJES DEL LOGIN
            // ======================================

            SnackbarHost(
                hostState = mensajeLoginHost,

                modifier = Modifier.align(
                    Alignment.BottomCenter
                )
            ) { data ->

                Snackbar(
                    snackbarData = data,

                    containerColor = if (altoContraste) {
                        Color.Yellow
                    } else {
                        colores.encabezado
                    },

                    contentColor = if (altoContraste) {
                        Color.Black
                    } else {
                        Color.White
                    }
                )
            }
        }

        return
    }

    // ==============================================
    // VALIDAR EL ROL DEL USUARIO AUTENTICADO
    // ==============================================

    val rolUsuario = rolActual
        ?.trim()
        ?.lowercase()

    val rolesPermitidos = setOf(
        "estudiante",
        "docente",
        "coordinador",
        "administrador"
    )

    if (rolUsuario == null ||
        rolUsuario !in rolesPermitidos
    ) {

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colores.fondo),
            contentAlignment = Alignment.Center
        ) {

            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment =
                    Alignment.CenterHorizontally,
                verticalArrangement =
                    Arrangement.spacedBy(16.dp)
            ) {

                Text(
                    text = "No se pudo validar el rol del usuario.",
                    color = colores.texto,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = {
                        loginViewModel.cerrarSesion()
                    }
                ) {
                    Text("Volver al inicio de sesión")
                }
            }
        }

        return
    }

    // ==============================================
    // USUARIO AUTENTICADO CON JWT
    // ENVIAR ROL REAL A TUTOR VIRTUAL
    // ==============================================

    TutorVirtualApp(
        nombreEstudiante =
            estudianteActual?.nombre ?: "Usuario",

        cursoEstudiante =
            estudianteActual?.curso ?: "",

        rolUsuario = rolUsuario,

        onCerrarSesion = {
            loginViewModel.cerrarSesion()
        },

        modifier = modifier
    )
}
