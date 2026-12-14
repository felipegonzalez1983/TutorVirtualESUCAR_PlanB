

package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

import cl.duoc.tutorvirtual.data.remote.EntregableRemoto
import cl.duoc.tutorvirtual.ui.theme.LocalColoresEsucar
import cl.duoc.tutorvirtual.viewmodel.EntregablesApiViewModel

// ================================================
// TUTOR VIRTUAL ESUCAR
// ENTREGABLES REMOTOS
// RETROFIT + NODE.JS + SQLITE + JWT
// ARQUITECTURA MVVM
// ================================================

@Composable
fun EntregablesRemotosScreen(
    modifier: Modifier = Modifier,
    rolUsuario: String = "estudiante",
    apiViewModel: EntregablesApiViewModel = viewModel()
) {

    val colores = LocalColoresEsucar.current

    // ============================================
    // PERMISOS SEGUN EL ROL
    // ============================================

    val rol = rolUsuario.trim().lowercase()

    val puedeCrear =
        rol == "estudiante" ||
                rol == "administrador"

    val puedeEditar =
        rol == "estudiante" ||
                rol == "coordinador" ||
                rol == "administrador"

    val puedeEliminar =
        rol == "administrador"

    // ============================================
    // ESTADOS DEL VIEWMODEL
    // ============================================

    val entregables by
    apiViewModel.entregables.collectAsState()

    val cargando by
    apiViewModel.cargando.collectAsState()

    val guardando by
    apiViewModel.guardando.collectAsState()

    val error by
    apiViewModel.error.collectAsState()

    val mensaje by
    apiViewModel.mensaje.collectAsState()

    // ============================================
    // ESTADOS DE LA PANTALLA
    // ============================================

    var mostrarCrear by remember {
        mutableStateOf(false)
    }

    var entregableEditar by remember {
        mutableStateOf<EntregableRemoto?>(null)
    }

    var entregableEliminar by remember {
        mutableStateOf<EntregableRemoto?>(null)
    }

    // ============================================
    // CARGAR DESDE EL SERVIDOR
    // ============================================

    LaunchedEffect(apiViewModel) {
        apiViewModel.cargarEntregables()
    }

    // ============================================
    // CERRAR DIALOGOS DESPUES DE GUARDAR
    // ============================================

    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            mostrarCrear = false
            entregableEditar = null
            entregableEliminar = null
        }
    }

    // ============================================
    // PANTALLA PRINCIPAL
    // ============================================

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "Entregables del servidor",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colores.texto
        )

        Text(
            text = "Consulta y administra entregables " +
                    "mediante Retrofit, Node.js y SQLite.",
            color = colores.textoSecundario
        )

        // ========================================
        // CREAR ENTREGABLE
        // ========================================

        if (puedeCrear) {

            Button(
                onClick = {
                    apiViewModel.limpiarMensajes()
                    mostrarCrear = true
                },
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("+ Crear entregable")
            }
        }

        // ========================================
        // ACTUALIZAR LISTA
        // ========================================

        OutlinedButton(
            onClick = {
                apiViewModel.cargarEntregables()
            },
            enabled = !cargando && !guardando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Actualizar desde servidor")
        }

        // ========================================
        // INDICADOR DE CARGA
        // ========================================

        if (cargando || guardando) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        // ========================================
        // MENSAJE DE ERROR
        // ========================================

        if (error != null) {

            Text(
                text = error ?: "",
                color = MaterialTheme.colorScheme.error
            )
        }

        // ========================================
        // MENSAJE DE EXITO
        // ========================================

        if (mensaje != null) {

            Text(
                text = mensaje ?: "",
                color = colores.texto,
                fontWeight = FontWeight.SemiBold
            )
        }

        // ========================================
        // LISTA VACIA
        // ========================================

        if (
            !cargando &&
            error == null &&
            entregables.isEmpty()
        ) {

            Text(
                text = "Todavía no hay entregables " +
                        "registrados en el servidor.",
                color = colores.textoSecundario
            )
        }

        // ========================================
        // LISTA DE ENTREGABLES
        // ========================================

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {

            items(
                items = entregables,
                key = { entregable -> entregable.id }
            ) { entregable ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = colores.tarjeta
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {

                        Text(
                            text = entregable.titulo,
                            fontWeight = FontWeight.Bold,
                            color = colores.texto,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            text = entregable.descripcion,
                            color = colores.textoSecundario
                        )

                        Text(
                            text = "Etapa: ${entregable.etapa_id}",
                            color = colores.texto
                        )

                        Text(
                            text = "Estado: ${entregable.estado}",
                            color = colores.texto
                        )

                        Text(
                            text = "ID del servidor: ${entregable.id}",
                            color = colores.textoSecundario
                        )

                        HorizontalDivider(
                            color = colores.borde
                        )

                        // ============================
                        // EDITAR SEGUN PERMISOS
                        // ============================

                        if (puedeEditar) {

                            OutlinedButton(
                                onClick = {
                                    apiViewModel.limpiarMensajes()
                                    entregableEditar = entregable
                                },
                                enabled = !guardando,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Editar entregable")
                            }
                        }

                        // ============================
                        // ELIMINAR SOLO ADMINISTRADOR
                        // ============================

                        if (puedeEliminar) {

                            OutlinedButton(
                                onClick = {
                                    apiViewModel.limpiarMensajes()
                                    entregableEliminar = entregable
                                },
                                enabled = !guardando,
                                modifier = Modifier.fillMaxWidth()
                            ) {

                                Text(
                                    text = "Eliminar entregable",
                                    color = MaterialTheme
                                        .colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ================================================
    // FORMULARIO CREAR
    // ================================================

    if (mostrarCrear && puedeCrear) {

        DialogoCrearEntregableRemoto(
            guardando = guardando,
            error = error,
            onCancelar = {
                if (!guardando) {
                    mostrarCrear = false
                    apiViewModel.limpiarMensajes()
                }
            },
            onGuardar = { etapaId, titulo, descripcion ->

                apiViewModel.crearEntregable(
                    etapaId = etapaId,
                    titulo = titulo,
                    descripcion = descripcion
                )
            }
        )
    }

    // ================================================
    // FORMULARIO EDITAR
    // ================================================

    if (puedeEditar) {

        entregableEditar?.let { entregable ->

            DialogoEditarEntregableRemoto(
                entregable = entregable,
                guardando = guardando,
                error = error,
                onCancelar = {
                    if (!guardando) {
                        entregableEditar = null
                        apiViewModel.limpiarMensajes()
                    }
                },
                onGuardar = { titulo, descripcion ->

                    apiViewModel.actualizarEntregable(
                        id = entregable.id,
                        titulo = titulo,
                        descripcion = descripcion,
                        estado = entregable.estado
                    )
                }
            )
        }
    }

    // ================================================
    // CONFIRMACION DE ELIMINACION
    // ================================================

    if (puedeEliminar) {

        entregableEliminar?.let { entregable ->

            AlertDialog(
                onDismissRequest = {
                    if (!guardando) {
                        entregableEliminar = null
                        apiViewModel.limpiarMensajes()
                    }
                },
                title = {
                    Text("Eliminar entregable")
                },
                text = {

                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {

                        Text(
                            "¿Deseas eliminar este " +
                                    "entregable del servidor?"
                        )

                        Text(
                            text = entregable.titulo,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Esta acción eliminará el registro " +
                                    "de SQLite del servidor y " +
                                    "no se puede deshacer."
                        )

                        if (error != null) {

                            Text(
                                text = error ?: "",
                                color = MaterialTheme
                                    .colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {

                    TextButton(
                        enabled = !guardando,
                        onClick = {
                            apiViewModel.eliminarEntregable(
                                entregable.id
                            )
                        }
                    ) {

                        Text(
                            text = if (guardando) {
                                "Eliminando..."
                            } else {
                                "Sí, eliminar"
                            },
                            color = MaterialTheme
                                .colorScheme.error
                        )
                    }
                },
                dismissButton = {

                    TextButton(
                        enabled = !guardando,
                        onClick = {
                            entregableEliminar = null
                            apiViewModel.limpiarMensajes()
                        }
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

// ================================================
// DIALOGO CREAR ENTREGABLE
// ================================================

@Composable
private fun DialogoCrearEntregableRemoto(
    guardando: Boolean,
    error: String?,
    onCancelar: () -> Unit,
    onGuardar: (Int, String, String) -> Unit
) {

    var etapaSeleccionada by remember {
        mutableIntStateOf(1)
    }

    var titulo by remember {
        mutableStateOf("")
    }

    var descripcion by remember {
        mutableStateOf("")
    }

    var mostrarErrores by remember {
        mutableStateOf(false)
    }

    val tituloValido = titulo.isNotBlank()

    val descripcionValida =
        descripcion.isNotBlank()

    AlertDialog(
        onDismissRequest = {
            if (!guardando) {
                onCancelar()
            }
        },
        title = {
            Text("Nuevo entregable")
        },
        text = {

            Column(
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                Text("Selecciona la etapa")

                // ====================================
                // SELECCION DE ETAPA
                // ====================================

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(6.dp)
                ) {

                    (1..5).forEach { numero ->

                        FilterChip(
                            selected =
                                etapaSeleccionada == numero,
                            onClick = {
                                etapaSeleccionada = numero
                            },
                            label = {
                                Text(numero.toString())
                            },
                            enabled = !guardando
                        )
                    }
                }

                // ====================================
                // TITULO
                // ====================================

                OutlinedTextField(
                    value = titulo,
                    onValueChange = {
                        titulo = it
                    },
                    label = {
                        Text("Título")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !guardando,
                    isError =
                        mostrarErrores && !tituloValido
                )

                // ====================================
                // DESCRIPCION
                // ====================================

                OutlinedTextField(
                    value = descripcion,
                    onValueChange = {
                        descripcion = it
                    },
                    label = {
                        Text("Descripción")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 4,
                    enabled = !guardando,
                    isError =
                        mostrarErrores && !descripcionValida
                )

                Text(
                    text = "El estado inicial será: pendiente",
                    style = MaterialTheme.typography.bodySmall
                )

                if (
                    mostrarErrores &&
                    (!tituloValido || !descripcionValida)
                ) {

                    Text(
                        text = "Debes completar el título " +
                                "y la descripción.",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (error != null) {

                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {

            TextButton(
                enabled = !guardando,
                onClick = {

                    mostrarErrores = true

                    if (tituloValido && descripcionValida) {

                        onGuardar(
                            etapaSeleccionada,
                            titulo.trim(),
                            descripcion.trim()
                        )
                    }
                }
            ) {

                Text(
                    if (guardando) {
                        "Guardando..."
                    } else {
                        "Crear"
                    }
                )
            }
        },
        dismissButton = {

            TextButton(
                enabled = !guardando,
                onClick = onCancelar
            ) {
                Text("Cancelar")
            }
        }
    )
}

// ================================================
// DIALOGO EDITAR ENTREGABLE
// ================================================

@Composable
private fun DialogoEditarEntregableRemoto(
    entregable: EntregableRemoto,
    guardando: Boolean,
    error: String?,
    onCancelar: () -> Unit,
    onGuardar: (String, String) -> Unit
) {

    var titulo by remember(entregable.id) {
        mutableStateOf(entregable.titulo)
    }

    var descripcion by remember(entregable.id) {
        mutableStateOf(entregable.descripcion)
    }

    var mostrarErrores by remember {
        mutableStateOf(false)
    }

    val tituloValido = titulo.isNotBlank()

    val descripcionValida =
        descripcion.isNotBlank()

    AlertDialog(
        onDismissRequest = {
            if (!guardando) {
                onCancelar()
            }
        },
        title = {
            Text("Editar entregable")
        },
        text = {

            Column(
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "ID del servidor: ${entregable.id}"
                )

                Text(
                    text = "Etapa: ${entregable.etapa_id}"
                )

                OutlinedTextField(
                    value = titulo,
                    onValueChange = {
                        titulo = it
                    },
                    label = {
                        Text("Título")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !guardando,
                    isError =
                        mostrarErrores && !tituloValido
                )

                OutlinedTextField(
                    value = descripcion,
                    onValueChange = {
                        descripcion = it
                    },
                    label = {
                        Text("Descripción")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 4,
                    enabled = !guardando,
                    isError =
                        mostrarErrores && !descripcionValida
                )

                Text(
                    text = "Estado actual: ${entregable.estado}",
                    style = MaterialTheme.typography.bodySmall
                )

                if (
                    mostrarErrores &&
                    (!tituloValido || !descripcionValida)
                ) {

                    Text(
                        text = "El título y la descripción " +
                                "son obligatorios.",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (error != null) {

                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {

            TextButton(
                enabled = !guardando,
                onClick = {

                    mostrarErrores = true

                    if (tituloValido && descripcionValida) {

                        onGuardar(
                            titulo.trim(),
                            descripcion.trim()
                        )
                    }
                }
            ) {

                Text(
                    if (guardando) {
                        "Guardando..."
                    } else {
                        "Guardar cambios"
                    }
                )
            }
        },
        dismissButton = {

            TextButton(
                enabled = !guardando,
                onClick = onCancelar
            ) {
                Text("Cancelar")
            }
        }
    )
}
