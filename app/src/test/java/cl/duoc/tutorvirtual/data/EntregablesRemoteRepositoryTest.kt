package cl.duoc.tutorvirtual.data

import cl.duoc.tutorvirtual.data.remote.ActualizarEntregableRequest
import cl.duoc.tutorvirtual.data.remote.CrearEntregableRequest
import cl.duoc.tutorvirtual.data.remote.EntregableRemoto
import cl.duoc.tutorvirtual.data.remote.EntregableResponse
import cl.duoc.tutorvirtual.data.remote.EntregablesRemoteRepository
import cl.duoc.tutorvirtual.data.remote.EsucarApiService
import cl.duoc.tutorvirtual.data.remote.ListaEntregablesResponse
import cl.duoc.tutorvirtual.data.remote.MensajeApiResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntregablesRemoteRepositoryTest {

    private val api = mockk<EsucarApiService>()
    private val repository = EntregablesRemoteRepository(api)

    private val entregable = EntregableRemoto(
        id = 7,
        etapa_id = 2,
        titulo = "Marco teórico",
        descripcion = "Primer borrador del capítulo",
        estado = "pendiente",
        fecha_creacion = "2026-12-01",
        fecha_actualizacion = "2026-12-01"
    )

    @Test
    fun listar_consulta_la_api_con_el_filtro_de_etapa() = runTest {
        coEvery { api.listarEntregables(2) } returns
                ListaEntregablesResponse(ok = true, total = 1, datos = listOf(entregable))

        val respuesta = repository.listar(2)

        assertEquals(1, respuesta.total)
        assertEquals(entregable, respuesta.datos.first())
    }

    @Test
    fun listar_sin_filtro_envia_null() = runTest {
        coEvery { api.listarEntregables(null) } returns
                ListaEntregablesResponse(ok = true, total = 0, datos = emptyList())

        assertTrue(repository.listar().datos.isEmpty())
        coVerify { api.listarEntregables(null) }
    }

    @Test
    fun obtener_devuelve_el_entregable_pedido() = runTest {
        coEvery { api.obtenerEntregable(7) } returns EntregableResponse(ok = true, datos = entregable)

        assertEquals(entregable, repository.obtener(7).datos)
    }

    @Test
    fun crear_arma_la_solicitud_con_estado_pendiente() = runTest {
        coEvery { api.crearEntregable(any()) } returns EntregableResponse(ok = true, datos = entregable)

        repository.crear(2, "Marco teórico", "Primer borrador del capítulo")

        coVerify {
            api.crearEntregable(
                CrearEntregableRequest(2, "Marco teórico", "Primer borrador del capítulo", "pendiente")
            )
        }
    }

    @Test
    fun actualizar_envia_id_y_datos_nuevos() = runTest {
        coEvery { api.actualizarEntregable(any(), any()) } returns EntregableResponse(ok = true)

        repository.actualizar(7, "Nuevo título", "Nueva descripción", "aprobado")

        coVerify {
            api.actualizarEntregable(
                7,
                ActualizarEntregableRequest(
                    titulo = "Nuevo título",
                    descripcion = "Nueva descripción",
                    estado = "aprobado"
                )
            )
        }
    }

    @Test
    fun eliminar_devuelve_el_mensaje_de_la_api() = runTest {
        coEvery { api.eliminarEntregable(7) } returns MensajeApiResponse(ok = true, mensaje = "Eliminado")

        assertEquals("Eliminado", repository.eliminar(7).mensaje)
    }
}
