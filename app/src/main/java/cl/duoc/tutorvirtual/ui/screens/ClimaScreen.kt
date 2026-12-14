
package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.viewmodel.ClimaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClimaScreen(
    modifier: Modifier = Modifier,
    viewModel: ClimaViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Clima para actividades ESUCAR",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Condiciones meteorológicas actuales en Santiago.",
            style = MaterialTheme.typography.bodyMedium
        )

        Button(
            onClick = { viewModel.cargarClima() },
            enabled = !estado.cargando
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text("Actualizar clima")
        }

        if (estado.cargando) {
            CircularProgressIndicator()
            Text("Consultando API pública Open-Meteo...")
        }

        estado.error?.let { mensaje ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = mensaje,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        estado.clima?.let { clima ->
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Santiago de Chile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    ClimaDato(
                        icono = {
                            Icon(
                                Icons.Default.Thermostat,
                                contentDescription = null
                            )
                        },
                        titulo = "Temperatura",
                        valor = "${clima.temperatura} °C"
                    )

                    HorizontalDivider()

                    ClimaDato(
                        icono = {
                            Icon(
                                Icons.Default.WaterDrop,
                                contentDescription = null
                            )
                        },
                        titulo = "Humedad relativa",
                        valor = "${clima.humedad} %"
                    )

                    HorizontalDivider()

                    ClimaDato(
                        icono = {
                            Icon(
                                Icons.Default.Air,
                                contentDescription = null
                            )
                        },
                        titulo = "Velocidad del viento",
                        valor = "${clima.velocidadViento} km/h"
                    )

                    Text(
                        text = "Actualizado: ${clima.fechaHora}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Text(
                text = "Fuente: Open-Meteo. Datos informativos; " +
                        "no reemplazan instrucciones oficiales de seguridad.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ClimaDato(
    icono: @Composable () -> Unit,
    titulo: String,
    valor: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icono()

        Spacer(Modifier.width(12.dp))

        Column {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = valor,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
