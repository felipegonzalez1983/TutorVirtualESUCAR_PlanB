package cl.duoc.tutorvirtual.data

import cl.duoc.tutorvirtual.data.remote.SesionJwt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Repositorios con datos fijos (etapas, hitos, rúbricas, cuentas demo)
// y el administrador del token JWT en memoria.
class CatalogosRepositoryTest {

    @Test
    fun etapas_son_cinco_y_se_buscan_por_id() {
        val etapas = EtapasRepository.obtenerEtapas()

        assertEquals(5, etapas.size)
        assertEquals((1..5).toList(), etapas.map { it.id })
        assertEquals("Marco Teórico", EtapasRepository.obtenerEtapaPorId(2)?.titulo)
        assertNull(EtapasRepository.obtenerEtapaPorId(99))
    }

    @Test
    fun hitos_tienen_fechas_validas_y_se_buscan_por_id() {
        val hitos = HitosRepository.obtenerHitos()

        assertEquals(12, hitos.size)
        assertTrue(hitos.all { Regex("""\d{4}-\d{2}-\d{2}""").matches(it.fechaLimite) })
        assertFalse(hitos.any { it.completado })
        assertEquals(1, HitosRepository.obtenerHitoPorId(1)?.id)
        assertNull(HitosRepository.obtenerHitoPorId(0))
    }

    @Test
    fun rubricas_se_filtran_por_etapa() {
        val todos = RubricasRepository.obtenerTodos()
        val etapa5 = RubricasRepository.obtenerPorEtapa(5)

        assertTrue(todos.isNotEmpty())
        assertTrue(etapa5.isNotEmpty())
        assertTrue(etapa5.all { it.etapaId == 5 })
        assertTrue(RubricasRepository.obtenerPorEtapa(42).isEmpty())
        // Cada etapa del catálogo tiene criterios de evaluación
        EtapasRepository.obtenerEtapas().forEach { etapa ->
            assertTrue(RubricasRepository.obtenerPorEtapa(etapa.id).isNotEmpty())
        }
    }

    @Test
    fun cuenta_demo_valida_se_autentica_sin_exponer_la_clave() {
        val estudiante = EstudiantesDemoRepository.autenticar(" demo-001 ", "Demo2026!")

        assertNotNull(estudiante)
        assertEquals("DEMO-001", estudiante?.identificador)
        assertEquals("", estudiante?.claveDemo)
    }

    @Test
    fun cuenta_demo_con_clave_incorrecta_es_rechazada() {
        assertNull(EstudiantesDemoRepository.autenticar("DEMO-001", "otra"))
        assertNull(EstudiantesDemoRepository.autenticar("NO-EXISTE", "Demo2026!"))
    }

    @Test
    fun cuenta_demo_se_recupera_por_identificador() {
        assertEquals("Curso B", EstudiantesDemoRepository.obtenerPorIdentificador("demo-002")?.curso)
        assertEquals("", EstudiantesDemoRepository.obtenerPorIdentificador("DEMO-002")?.claveDemo)
        assertNull(EstudiantesDemoRepository.obtenerPorIdentificador("DEMO-999"))
        assertEquals(3, EstudiantesDemoRepository.obtenerCantidadEstudiantes())
    }

    @Test
    fun sesion_jwt_guarda_y_borra_el_token() {
        SesionJwt.cerrarSesion()
        assertFalse(SesionJwt.tieneToken())

        SesionJwt.guardarToken("abc.def.ghi")
        assertTrue(SesionJwt.tieneToken())
        assertEquals("abc.def.ghi", SesionJwt.obtenerToken())

        SesionJwt.guardarToken("   ")
        assertNull(SesionJwt.obtenerToken())

        SesionJwt.guardarToken("abc.def.ghi")
        SesionJwt.cerrarSesion()
        assertNull(SesionJwt.obtenerToken())
    }
}
