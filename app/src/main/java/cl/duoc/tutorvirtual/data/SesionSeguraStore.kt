
package cl.duoc.tutorvirtual.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// ==============================================
// TUTOR VIRTUAL ESUCAR
// ALMACENAMIENTO CIFRADO DE SESION
// ANDROID KEYSTORE + AES/GCM
// ==============================================

data class SesionGuardada(
    val token: String,
    val identificador: String,
    val nombre: String,
    val curso: String,
    val rol: String,
    val expiraEnMillis: Long
)

class SesionSeguraStore(context: Context) {

    private val preferencias =
        context.applicationContext.getSharedPreferences(
            "esucar_sesion_segura",
            Context.MODE_PRIVATE
        )

    private val aliasClave =
        "esucar_clave_sesion_v1"

    private val nombreDato = "sesion_cifrada"

    private fun obtenerClave(): SecretKey {
        val keyStore = KeyStore.getInstance(
            "AndroidKeyStore"
        ).apply {
            load(null)
        }

        val claveExistente =
            keyStore.getKey(aliasClave, null) as? SecretKey

        if (claveExistente != null) {
            return claveExistente
        }

        val generador = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val especificacion = KeyGenParameterSpec.Builder(
            aliasClave,
            KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(
                KeyProperties.BLOCK_MODE_GCM
            )
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .build()

        generador.init(especificacion)

        return generador.generateKey()
    }

    @Synchronized
    fun guardarSesion(sesion: SesionGuardada) {

        require(sesion.token.isNotBlank()) {
            "El token no puede estar vacio."
        }

        val datos = JSONObject().apply {
            put("token", sesion.token)
            put("identificador", sesion.identificador)
            put("nombre", sesion.nombre)
            put("curso", sesion.curso)
            put("rol", sesion.rol)
            put("expiraEnMillis", sesion.expiraEnMillis)
        }

        val cifrador = Cipher.getInstance(
            "AES/GCM/NoPadding"
        )

        cifrador.init(
            Cipher.ENCRYPT_MODE,
            obtenerClave()
        )

        val textoCifrado = cifrador.doFinal(
            datos.toString().toByteArray(Charsets.UTF_8)
        )

        val iv = Base64.encodeToString(
            cifrador.iv,
            Base64.NO_WRAP
        )

        val contenido = Base64.encodeToString(
            textoCifrado,
            Base64.NO_WRAP
        )

        val guardado = preferencias.edit()
            .putString(
                nombreDato,
                "$iv:$contenido"
            )
            .commit()

        if (!guardado) {
            throw IllegalStateException(
                "No se pudo guardar la sesion cifrada."
            )
        }
    }

    @Synchronized
    fun recuperarSesion(): SesionGuardada? {

        val guardado = preferencias.getString(
            nombreDato,
            null
        ) ?: return null

        return try {

            val partes = guardado.split(":")

            require(partes.size == 2)

            val iv = Base64.decode(
                partes[0],
                Base64.NO_WRAP
            )

            val contenido = Base64.decode(
                partes[1],
                Base64.NO_WRAP
            )

            val cifrador = Cipher.getInstance(
                "AES/GCM/NoPadding"
            )

            cifrador.init(
                Cipher.DECRYPT_MODE,
                obtenerClave(),
                GCMParameterSpec(128, iv)
            )

            val texto = String(
                cifrador.doFinal(contenido),
                Charsets.UTF_8
            )

            val datos = JSONObject(texto)

            val sesion = SesionGuardada(
                token = datos.getString("token"),
                identificador =
                    datos.getString("identificador"),
                nombre = datos.getString("nombre"),
                curso = datos.optString("curso"),
                rol = datos.getString("rol"),
                expiraEnMillis =
                    datos.getLong("expiraEnMillis")
            )

            if (
                sesion.token.isBlank() ||
                sesion.identificador.isBlank() ||
                sesion.expiraEnMillis <=
                System.currentTimeMillis()
            ) {
                cerrarSesion()
                null
            } else {
                sesion
            }

        } catch (e: Exception) {
            cerrarSesion()
            null
        }
    }

    @Synchronized
    fun cerrarSesion() {
        val eliminado = preferencias.edit()
            .remove(nombreDato)
            .commit()

        if (!eliminado) {
            throw IllegalStateException(
                "No se pudo eliminar la sesion guardada."
            )
        }
    }
}
