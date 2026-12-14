
package cl.duoc.tutorvirtual.data.remote

// =============================================
// TUTOR VIRTUAL ESUCAR
// ADMINISTRADOR DE SESION JWT
// =============================================

object SesionJwt {

    // Token temporal de la sesion actual.
    // No se guarda en archivos ni en DataStore.
    @Volatile
    private var tokenActual: String? = null

    // Guardar token despues del login correcto.
    @Synchronized
    fun guardarToken(token: String) {

        tokenActual = token.takeIf {
            it.isNotBlank()
        }
    }

    // Obtener token para Retrofit.
    fun obtenerToken(): String? {

        return tokenActual
    }

    // Borrar token al cerrar sesion.
    @Synchronized
    fun cerrarSesion() {

        tokenActual = null
    }

    // Consultar si existe un token.
    // Esto no demuestra que siga vigente.
    fun tieneToken(): Boolean {

        return !tokenActual.isNullOrBlank()
    }
}
