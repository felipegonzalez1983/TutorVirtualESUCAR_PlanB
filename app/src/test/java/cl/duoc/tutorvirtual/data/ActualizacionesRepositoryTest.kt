package cl.duoc.tutorvirtual.data

import cl.duoc.tutorvirtual.model.ActualizacionAcademica
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class ActualizacionesRepositoryTest {

    private val preferences = mockk<ActualizacionesPreferences>(relaxed = true)
    private val repository = ActualizacionesRepository(preferences)

    private val guardada = ActualizacionAcademica(
        id = "a1", titulo = "Calendario", descripcion = "Nuevas fechas",
        fechaPublicacion = "2026-12-01", fuente = "Jefatura de Estudios"
    )

    private fun conGuardadas(lista: List<ActualizacionAcademica>, ultima: Long? = 1_000L) {
        every { preferences.obtenerActualizaciones() } returns flowOf(lista)
        every { preferences.obtenerUltimaSincronizacion() } returns flowOf(ultima)
    }

    @Test
    fun obtener_guardadas_lee_las_preferencias() = runTest {
        conGuardadas(listOf(guardada))

        assertEquals(listOf(guardada), repository.obtenerGuardadas())
    }

    @Test
    fun url_sin_https_usa_el_contenido_guardado() = runTest {
        conGuardadas(listOf(guardada))

        val resultado = repository.sincronizar("http://inseguro.cl/novedades.json")

        assertFalse(resultado.desdeInternet)
        assertEquals(listOf(guardada), resultado.actualizaciones)
        assertEquals(1_000L, resultado.ultimaSincronizacion)
        assertEquals(
            "Sin conexión o error de actualización. Mostrando contenido guardado",
            resultado.mensaje
        )
        coVerify(exactly = 0) { preferences.guardarActualizaciones(any()) }
    }

    @Test
    fun sin_conexion_y_sin_contenido_guardado_lo_informa() = runTest {
        conGuardadas(emptyList(), ultima = null)

        // Puerto cerrado en la propia máquina: la conexión falla al instante.
        val resultado = repository.sincronizar("https://127.0.0.1:1/novedades.json")

        assertFalse(resultado.desdeInternet)
        assertEquals("No se pudo actualizar y aún no hay contenido guardado", resultado.mensaje)
    }

    @Test
    fun convertir_json_valido_crea_las_novedades() {
        val json = """
            [{"id":"n1","titulo":"Defensas","descripcion":"Semana de defensas",
              "fechaPublicacion":"2026-11-10","fuente":"ESUCAR"}]
        """.trimIndent()

        val novedades = repository.convertirJson(json)

        assertEquals(1, novedades.size)
        assertEquals("Defensas", novedades.first().titulo)
    }

    @Test
    fun convertir_json_con_campos_vacios_es_rechazado() {
        val json = """[{"id":"n1","titulo":"","descripcion":"x","fechaPublicacion":"2026-11-10","fuente":"ESUCAR"}]"""

        val error = assertThrows(IllegalArgumentException::class.java) {
            repository.convertirJson(json)
        }
        assertEquals("Una novedad contiene campos vacíos", error.message)
    }
}
