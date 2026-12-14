package cl.duoc.tutorvirtual

import cl.duoc.tutorvirtual.viewmodel.ValidacionEntregable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionEntregableTest {

    @Test
    fun titulo_vacio_devuelve_error() {
        assertEquals("Debes ingresar un título.", ValidacionEntregable.errorTitulo("   "))
    }

    @Test
    fun titulo_con_texto_es_valido() {
        assertNull(ValidacionEntregable.errorTitulo("Marco teórico"))
    }

    @Test
    fun descripcion_corta_devuelve_error() {
        assertNotNull(ValidacionEntregable.errorDescripcion("Muy corta"))
    }

    @Test
    fun descripcion_suficiente_es_valida() {
        assertNull(ValidacionEntregable.errorDescripcion("Avance del capítulo dos"))
    }

    @Test
    fun descripcion_vacia_devuelve_error_especifico() {
        assertEquals("Debes ingresar una descripción.", ValidacionEntregable.errorDescripcion("  "))
    }

    @Test
    fun descripcion_con_el_minimo_exacto_es_valida() {
        assertNull(ValidacionEntregable.errorDescripcion("  1234567890  "))
        assertEquals(
            "Escribe al menos 10 caracteres.",
            ValidacionEntregable.errorDescripcion("123456789")
        )
    }

    @Test
    fun fecha_con_formato_correcto_es_valida() {
        assertNull(ValidacionEntregable.errorFecha("2026-12-10"))
    }

    @Test
    fun fecha_con_espacios_alrededor_es_valida() {
        assertNull(ValidacionEntregable.errorFecha(" 2026-12-10 "))
    }

    @Test
    fun fecha_inexistente_devuelve_error() {
        assertNotNull(ValidacionEntregable.errorFecha("2026-02-31"))
        assertNotNull(ValidacionEntregable.errorFecha("2026-13-01"))
    }

    @Test
    fun fecha_29_de_febrero_depende_del_anio_bisiesto() {
        assertNull(ValidacionEntregable.errorFecha("2028-02-29"))
        assertNotNull(ValidacionEntregable.errorFecha("2026-02-29"))
    }

    @Test
    fun fecha_con_otro_formato_devuelve_error() {
        assertEquals(
            "La fecha debe tener formato AAAA-MM-DD.",
            ValidacionEntregable.errorFecha("10-12-2026")
        )
        assertNotNull(ValidacionEntregable.errorFecha("2026/12/10"))
        assertNotNull(ValidacionEntregable.errorFecha(ValidacionEntregable.FECHA_POR_DEFINIR))
    }

    @Test
    fun fecha_vacia_depende_de_si_es_obligatoria() {
        assertNotNull(ValidacionEntregable.errorFecha("", obligatoria = true))
        assertNull(ValidacionEntregable.errorFecha("", obligatoria = false))
    }
}
