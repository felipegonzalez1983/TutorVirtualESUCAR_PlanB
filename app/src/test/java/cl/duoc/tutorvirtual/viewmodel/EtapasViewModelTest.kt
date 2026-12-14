package cl.duoc.tutorvirtual.viewmodel

import android.app.Application
import cl.duoc.tutorvirtual.data.EntregablesPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EtapasViewModelTest {

    private val preferences = mockk<EntregablesPreferences>()
    private val viewModel = EtapasViewModel(mockk<Application>(relaxed = true), preferences)

    @Test
    fun sin_busqueda_muestra_todas_las_etapas_ordenadas() {
        assertEquals("", viewModel.busqueda)
        assertEquals((1..5).toList(), viewModel.etapasFiltradas.map { it.id })
    }

    @Test
    fun la_busqueda_ignora_mayusculas_y_tildes() {
        viewModel.actualizarBusqueda("  METODOLOGIA ")

        assertEquals(listOf("Metodología"), viewModel.etapasFiltradas.map { it.titulo })
    }

    @Test
    fun la_busqueda_tambien_revisa_la_descripcion() {
        viewModel.actualizarBusqueda("apa 7")

        assertEquals(listOf(2), viewModel.etapasFiltradas.map { it.id })
    }

    @Test
    fun busqueda_sin_coincidencias_devuelve_lista_vacia() {
        viewModel.actualizarBusqueda("astronomía")

        assertTrue(viewModel.etapasFiltradas.isEmpty())
    }

    @Test
    fun obtener_etapa_por_id() {
        assertEquals("Análisis de resultados", viewModel.obtenerEtapaPorId(5)?.titulo)
        assertNull(viewModel.obtenerEtapaPorId(6))
    }

    @Test
    fun observar_estado_lee_datastore_una_sola_vez_por_etapa() = runTest {
        every { preferences.obtenerEstado(1) } returns flowOf("En desarrollo")

        val flujo = viewModel.observarEstadoEtapa(1)

        assertSame(flujo, viewModel.observarEstadoEtapa(1))
        assertEquals("En desarrollo", flujo.first())
        verify(exactly = 1) { preferences.obtenerEstado(1) }
    }
}
