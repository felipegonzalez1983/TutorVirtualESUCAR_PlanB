package cl.duoc.tutorvirtual.data

import android.content.Context
import cl.duoc.tutorvirtual.data.local.EntregableDao
import cl.duoc.tutorvirtual.data.local.EntregableEntity
import cl.duoc.tutorvirtual.data.local.EsucarDatabase
import cl.duoc.tutorvirtual.data.local.EtapaDao
import cl.duoc.tutorvirtual.data.local.EtapaEntity
import cl.duoc.tutorvirtual.data.local.EvidenciaDao
import cl.duoc.tutorvirtual.data.local.EvidenciaEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.slot
import io.mockk.unmockkAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

// Se prueba el repositorio Room con DAO simulados (mocks):
// no se necesita una base de datos real para verificar su lógica.
class EsucarRoomRepositoryTest {

    private val etapaDao = mockk<EtapaDao>(relaxed = true)
    private val entregableDao = mockk<EntregableDao>(relaxed = true)
    private val evidenciaDao = mockk<EvidenciaDao>(relaxed = true)

    private val repository = EsucarRoomRepository(etapaDao, entregableDao, evidenciaDao)

    private val entregable = EntregableEntity(
        id = 3, etapaId = 1, titulo = "Problema",
        descripcion = "Borrador del problema", fechaEntrega = "2026-12-20"
    )

    private val evidencia = EvidenciaEntity(
        id = 4, entregableId = 3, nombreArchivo = "avance.pdf",
        tipo = "PDF", uriArchivo = "content://docs/avance.pdf"
    )

    @After
    fun limpiar() = unmockkAll()

    @Test
    fun constructor_con_context_obtiene_los_dao_desde_room() = runTest {
        val context = mockk<Context>()
        every { context.applicationContext } returns context
        val database = mockk<EsucarDatabase>()
        every { database.etapaDao() } returns etapaDao
        every { database.entregableDao() } returns entregableDao
        every { database.evidenciaDao() } returns evidenciaDao
        mockkObject(EsucarDatabase.Companion)
        every { EsucarDatabase.obtenerInstancia(context) } returns database
        coEvery { etapaDao.contarEtapas() } returns 5

        assertEquals(5, EsucarRoomRepository(context).contarEtapas())
    }

    @Test
    fun inicializar_etapas_inserta_las_cinco_del_catalogo() = runTest {
        val insertadas = slot<List<EtapaEntity>>()
        coEvery { etapaDao.insertarEtapas(capture(insertadas)) } just runs

        repository.inicializarEtapas()

        assertEquals(5, insertadas.captured.size)
        assertEquals(
            EtapasRepository.obtenerEtapas().map { it.titulo },
            insertadas.captured.map { it.titulo }
        )
    }

    @Test
    fun operaciones_de_etapas_delegan_en_el_dao() = runTest {
        val etapa = EtapaEntity(1, "Problema", "Desc", "Formato", "Por definir")
        every { etapaDao.obtenerTodasLasEtapas() } returns flowOf(listOf(etapa))
        coEvery { etapaDao.obtenerEtapaPorId(1) } returns etapa
        coEvery { etapaDao.obtenerEtapaPorId(9) } returns null
        coEvery { etapaDao.contarEtapas() } returns 5

        assertEquals(listOf(etapa), repository.observarEtapas().first())
        assertEquals(etapa, repository.obtenerEtapaPorId(1))
        assertNull(repository.obtenerEtapaPorId(9))
        assertEquals(5, repository.contarEtapas())

        repository.actualizarEstadoEtapa(1, "Aprobado")
        coVerify { etapaDao.actualizarEstado(1, "Aprobado") }
    }

    @Test
    fun operaciones_de_entregables_delegan_en_el_dao() = runTest {
        every { entregableDao.obtenerPorEtapa(1) } returns flowOf(listOf(entregable))
        coEvery { entregableDao.insertar(entregable) } returns 3L

        assertEquals(listOf(entregable), repository.observarEntregables(1).first())
        assertEquals(3L, repository.guardarEntregable(entregable))

        repository.actualizarEntregable(entregable)
        repository.actualizarEstadoEntregable(3, "Enviado")
        repository.eliminarEntregable(entregable)

        coVerify {
            entregableDao.actualizar(entregable)
            entregableDao.actualizarEstado(3, "Enviado")
            entregableDao.eliminar(entregable)
        }
    }

    @Test
    fun operaciones_de_evidencias_delegan_en_el_dao() = runTest {
        every { evidenciaDao.obtenerPorEntregable(3) } returns flowOf(listOf(evidencia))
        coEvery { evidenciaDao.obtenerPorId(4) } returns evidencia
        coEvery { evidenciaDao.contarPorEntregable(3) } returns 1
        coEvery { evidenciaDao.insertar(evidencia) } returns 4L

        assertEquals(listOf(evidencia), repository.observarEvidencias(3).first())
        assertEquals(evidencia, repository.obtenerEvidenciaPorId(4))
        assertEquals(1, repository.contarEvidencias(3))
        assertEquals(4L, repository.guardarEvidencia(evidencia))

        repository.eliminarEvidencia(evidencia)
        coVerify { evidenciaDao.eliminar(evidencia) }
    }

    @Test
    fun guardar_evidencia_valida_los_datos_antes_de_insertar() = runTest {
        val invalidas = mapOf(
            evidencia.copy(entregableId = 0) to "La evidencia necesita un entregable válido.",
            evidencia.copy(nombreArchivo = " ") to "El nombre del archivo es obligatorio.",
            evidencia.copy(tipo = "VIDEO") to "El tipo de evidencia debe ser PDF o FOTO.",
            evidencia.copy(uriArchivo = "") to "La referencia del archivo es obligatoria."
        )

        invalidas.forEach { (invalida, mensaje) ->
            val error = assertThrows(IllegalArgumentException::class.java) {
                kotlinx.coroutines.runBlocking { repository.guardarEvidencia(invalida) }
            }
            assertEquals(mensaje, error.message)
        }
        coVerify(exactly = 0) { evidenciaDao.insertar(any()) }
    }

    @Test
    fun guardar_foto_es_un_tipo_aceptado() = runTest {
        coEvery { evidenciaDao.insertar(any()) } returns 10L

        assertEquals(10L, repository.guardarEvidencia(evidencia.copy(tipo = "FOTO")))
    }
}
