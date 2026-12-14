package cl.duoc.tutorvirtual.viewmodel

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import cl.duoc.tutorvirtual.data.EsucarRoomRepository
import cl.duoc.tutorvirtual.data.local.EvidenciaEntity
import cl.duoc.tutorvirtual.util.MainDispatcherRule
import cl.duoc.tutorvirtual.util.esperarHasta
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class EvidenciasViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val resolver = mockk<ContentResolver>(relaxed = true)
    private val repository = mockk<EsucarRoomRepository>(relaxed = true)
    private val uriPdf = mockk<Uri>()
    private lateinit var viewModel: EvidenciasViewModel

    private val resultados = mutableListOf<Boolean>()
    private val alTerminar: (Boolean) -> Unit = { resultados += it }

    private val foto = EvidenciaEntity(
        id = 5, entregableId = 1, nombreArchivo = "foto.jpg",
        tipo = "FOTO", uriArchivo = "content://media/external/images/5"
    )
    private val pdf = EvidenciaEntity(
        id = 6, entregableId = 1, nombreArchivo = "avance.pdf",
        tipo = "PDF", uriArchivo = "content://docs/avance.pdf"
    )

    @Before
    fun preparar() {
        val application = mockk<Application>(relaxed = true)
        every { application.contentResolver } returns resolver
        every { uriPdf.toString() } returns "content://docs/nuevo.pdf"
        every { repository.observarEvidencias(any()) } returns flowOf(listOf(pdf))
        viewModel = EvidenciasViewModel(application, repository)
    }

    @After
    fun limpiar() = unmockkAll()

    private fun uriMediaStore(scheme: String = "content", authority: String = "media"): Uri {
        val uri = mockk<Uri>()
        every { uri.scheme } returns scheme
        every { uri.authority } returns authority
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns uri
        return uri
    }

    // ---------- PDF ----------

    @Test
    fun observar_evidencias_entrega_lo_que_hay_en_room() = runTest {
        assertEquals(listOf(pdf), viewModel.observarEvidencias(1).first())
    }

    @Test
    fun registrar_pdf_nuevo_pide_permiso_y_lo_guarda() = runTest {
        viewModel.registrarPdf(1, " informe.pdf ", uriPdf, alTerminar)

        verify { resolver.takePersistableUriPermission(uriPdf, any()) }
        coVerify {
            repository.guardarEvidencia(match {
                it.tipo == "PDF" && it.nombreArchivo == "informe.pdf" &&
                        it.uriArchivo == "content://docs/nuevo.pdf"
            })
        }
        assertEquals("Documento PDF registrado correctamente.", viewModel.mensaje.value)
        assertEquals(listOf(true), resultados)
        assertFalse(viewModel.procesando.value)
    }

    @Test
    fun registrar_pdf_duplicado_no_lo_guarda() = runTest {
        every { uriPdf.toString() } returns pdf.uriArchivo

        viewModel.registrarPdf(1, "avance.pdf", uriPdf, alTerminar)

        assertEquals("Este PDF ya está adjunto al entregable seleccionado.", viewModel.mensaje.value)
        assertEquals(listOf(false), resultados)
        coVerify(exactly = 0) { repository.guardarEvidencia(any()) }
    }

    @Test
    fun registrar_pdf_con_datos_invalidos_informa_el_motivo() = runTest {
        viewModel.registrarPdf(0, "avance.pdf", uriPdf, alTerminar)
        assertEquals("No se pudo registrar el PDF: Selecciona un entregable válido.", viewModel.mensaje.value)

        viewModel.registrarPdf(1, " ", uriPdf, alTerminar)
        assertEquals("No se pudo registrar el PDF: El documento debe tener un nombre.", viewModel.mensaje.value)

        assertEquals(listOf(false, false), resultados)
    }

    @Test
    fun registrar_pdf_sin_mensaje_de_error_usa_error_desconocido() = runTest {
        coEvery { repository.guardarEvidencia(any()) } throws IllegalStateException()

        viewModel.registrarPdf(1, "informe.pdf", uriPdf)

        assertEquals("No se pudo registrar el PDF: Error desconocido.", viewModel.mensaje.value)
    }

    // ---------- FOTO ----------

    @Test
    fun registrar_foto_valida_y_guarda() = runTest {
        viewModel.registrarFoto(1, " foto.jpg ", "content://media/external/images/9", alTerminar)

        coVerify { repository.guardarEvidencia(match { it.tipo == "FOTO" && it.nombreArchivo == "foto.jpg" }) }
        assertEquals("Fotografía registrada correctamente.", viewModel.mensaje.value)
        assertEquals(listOf(true), resultados)
    }

    @Test
    fun registrar_foto_invalida_informa_el_motivo() = runTest {
        viewModel.registrarFoto(0, "foto.jpg", "content://x", alTerminar)
        assertEquals("No se pudo registrar la fotografía: Selecciona un entregable válido.", viewModel.mensaje.value)

        viewModel.registrarFoto(1, "", "content://x", alTerminar)
        assertEquals("No se pudo registrar la fotografía: La fotografía debe tener un nombre.", viewModel.mensaje.value)

        viewModel.registrarFoto(1, "foto.jpg", " ", alTerminar)
        assertEquals("No se pudo registrar la fotografía: Primero debes guardar la fotografía.", viewModel.mensaje.value)

        coEvery { repository.guardarEvidencia(any()) } throws IllegalStateException()
        viewModel.registrarFoto(1, "foto.jpg", "content://x", alTerminar)
        assertEquals("No se pudo registrar la fotografía: Error desconocido.", viewModel.mensaje.value)

        assertEquals(listOf(false, false, false, false), resultados)
    }

    @Test
    fun no_se_aceptan_dos_operaciones_a_la_vez() = runTest {
        val pendiente = CompletableDeferred<Long>()
        coEvery { repository.guardarEvidencia(any()) } coAnswers { pendiente.await() }

        viewModel.registrarFoto(1, "foto.jpg", "content://x", alTerminar)
        assertTrue(viewModel.procesando.value)

        viewModel.registrarFoto(1, "otra.jpg", "content://y", alTerminar)
        viewModel.registrarPdf(1, "a.pdf", uriPdf, alTerminar)
        viewModel.eliminarEvidencia(pdf, alTerminar)
        assertEquals("Ya existe una operación en curso.", viewModel.mensaje.value)

        pendiente.complete(1L)
        assertEquals(listOf(false, false, false, true), resultados)
    }

    // ---------- ELIMINAR ----------

    @Test
    fun eliminar_pdf_solo_desvincula_el_registro() = runTest {
        viewModel.eliminarEvidencia(pdf, alTerminar)

        coVerify { repository.eliminarEvidencia(pdf) }
        assertEquals("PDF desvinculado correctamente. El archivo original se conserva.", viewModel.mensaje.value)
        assertEquals(listOf(true), resultados)
    }

    @Test
    fun eliminar_foto_borra_el_archivo_y_el_registro() = runTest {
        val uri = uriMediaStore()
        every { resolver.delete(uri, null, null) } returns 1

        viewModel.eliminarEvidencia(foto, alTerminar)
        esperarHasta { !viewModel.procesando.value }

        coVerify { repository.eliminarEvidencia(foto) }
        assertEquals("Fotografía y registro eliminados correctamente.", viewModel.mensaje.value)
        assertEquals(listOf(true), resultados)
    }

    @Test
    fun eliminar_foto_que_ya_no_existe_borra_solo_el_registro() = runTest {
        val uri = uriMediaStore()
        every { resolver.delete(uri, null, null) } returns 0

        viewModel.eliminarEvidencia(foto, alTerminar)
        esperarHasta { !viewModel.procesando.value }

        assertEquals("Registro eliminado. La fotografía ya no estaba disponible.", viewModel.mensaje.value)
    }

    @Test
    fun eliminar_foto_con_filas_negativas_es_un_error() = runTest {
        val uri = uriMediaStore()
        every { resolver.delete(uri, null, null) } returns -1

        viewModel.eliminarEvidencia(foto, alTerminar)
        esperarHasta { !viewModel.procesando.value }

        assertEquals(
            "No se pudo completar la eliminación: No fue posible eliminar la fotografía.",
            viewModel.mensaje.value
        )
        coVerify(exactly = 0) { repository.eliminarEvidencia(any()) }
    }

    @Test
    fun eliminar_foto_sin_referencia_mediastore_es_rechazado() = runTest {
        uriMediaStore(scheme = "file", authority = "")

        viewModel.eliminarEvidencia(foto, alTerminar)
        esperarHasta { !viewModel.procesando.value }

        assertEquals(
            "No se pudo completar la eliminación: La fotografía no tiene una referencia MediaStore válida.",
            viewModel.mensaje.value
        )
        assertEquals(listOf(false), resultados)
    }

    @Test
    fun eliminar_foto_sin_permiso_conserva_el_registro() = runTest {
        val uri = uriMediaStore()
        every { resolver.delete(uri, null, null) } throws SecurityException("sin permiso")

        viewModel.eliminarEvidencia(foto, alTerminar)
        esperarHasta { !viewModel.procesando.value }

        assertEquals("Android no autorizó eliminar la fotografía. El registro se conserva.", viewModel.mensaje.value)
        coVerify(exactly = 0) { repository.eliminarEvidencia(any()) }
    }

    @Test
    fun eliminar_evidencia_invalida_o_de_tipo_desconocido() = runTest {
        viewModel.eliminarEvidencia(pdf.copy(id = 0), alTerminar)
        assertEquals("No se pudo completar la eliminación: La evidencia no tiene un ID válido.", viewModel.mensaje.value)

        viewModel.eliminarEvidencia(pdf.copy(tipo = "VIDEO"), alTerminar)
        assertEquals("No se pudo completar la eliminación: Tipo de evidencia no reconocido.", viewModel.mensaje.value)

        coEvery { repository.eliminarEvidencia(any()) } throws IllegalStateException()
        viewModel.eliminarEvidencia(pdf, alTerminar)
        assertEquals("No se pudo completar la eliminación: Error desconocido.", viewModel.mensaje.value)

        assertEquals(listOf(false, false, false), resultados)
    }

    @Test
    fun limpiar_mensaje() = runTest {
        viewModel.registrarFoto(0, "", "", alTerminar)
        viewModel.limpiarMensaje()

        assertNull(viewModel.mensaje.value)
    }
}
