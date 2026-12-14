
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)

    // Informe de cobertura de pruebas
    jacoco

    // Procesador de Room
    id("com.google.devtools.ksp") version "2.3.13"
}

android {
    namespace = "cl.duoc.tutorvirtual"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.tutorvirtual.planb"

        minSdk = 24
        targetSdk = 37

        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Activa JaCoCo al ejecutar las pruebas unitarias
            enableUnitTestCoverage = true
        }

        release {
            optimization {
                enable = true

                packageScope = setOf(
                    "android.**",
                    "kotlin.**",
                    "kotlinx.**"
                )
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            // android.util.Log y otras clases del SDK devuelven valores
            // por defecto en vez de fallar durante las pruebas en la JVM
            isReturnDefaultValues = true
        }
    }
}

// ==========================================
// JACOCO - COBERTURA DE LA LOGICA
// ==========================================
//
// Ejecutar:  gradlew :app:reporteCoberturaLogica
// Informe:   app/build/reports/jacoco/reporteCoberturaLogica/html/index.html
//
// Alcance: ViewModels, repositorios, validaciones, modelos y API REST.
// Se excluye el codigo que solo puede probarse con un dispositivo o
// emulador (pruebas instrumentadas): pantallas Compose, navegacion,
// notificaciones, base de datos Room generada, DataStore, Android
// Keystore, biometria, GPS y la configuracion de los clientes Retrofit.

jacoco {
    toolVersion = "0.8.13"
}

val exclusionesCobertura = listOf(
    // Generado por Android y Room
    "**/R.class",
    "**/R$*.class",
    "**/BuildConfig.*",
    "**/Manifest*.*",
    "**/*_Impl*",
    // Interfaz grafica (Jetpack Compose) y componentes del sistema
    "**/cl/duoc/tutorvirtual/MainActivity*",
    "**/cl/duoc/tutorvirtual/ui/**",
    "**/cl/duoc/tutorvirtual/navigation/**",
    "**/cl/duoc/tutorvirtual/notifications/**",
    // Room: base de datos e interfaces DAO (sin logica propia)
    "**/cl/duoc/tutorvirtual/data/local/EsucarDatabase*",
    "**/cl/duoc/tutorvirtual/data/local/*Dao*",
    // DataStore, Android Keystore y hardware del dispositivo
    "**/cl/duoc/tutorvirtual/data/*Preferences*",
    "**/cl/duoc/tutorvirtual/data/SesionSeguraStore*",
    "**/cl/duoc/tutorvirtual/data/*Helper*",
    // Configuracion de clientes Retrofit (URL base)
    "**/cl/duoc/tutorvirtual/data/AuthRetrofitClient*",
    "**/cl/duoc/tutorvirtual/data/remote/RetrofitClient*",
    "**/cl/duoc/tutorvirtual/data/remote/ClimaRetrofitClient*"
)

tasks.register<JacocoReport>("reporteCoberturaLogica") {
    group = "verification"
    description = "Ejecuta las pruebas unitarias y genera la cobertura de la logica."

    dependsOn("testDebugUnitTest")

    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(false)
    }

    val build = layout.buildDirectory

    // Clases compiladas de la variante debug (Kotlin y Java)
    classDirectories.setFrom(
        fileTree(build) {
            include(
                "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes/**",
                "tmp/kotlin-classes/debug/**",
                "intermediates/javac/debug/compileDebugJavaWithJavac/classes/**"
            )
            exclude(exclusionesCobertura)
        }
    )

    sourceDirectories.setFrom(files("src/main/java", "src/main/kotlin"))

    executionData.setFrom(
        fileTree(build) {
            include(
                "outputs/unit_test_code_coverage/debugUnitTest/*.exec",
                "jacoco/testDebugUnitTest.exec"
            )
        }
    )
}

dependencies {

    // ==========================================
    // ICONOS DE MATERIAL
    // ==========================================

    implementation(
        "androidx.compose.material:material-icons-extended"
    )

    // ==========================================
    // JETPACK COMPOSE
    // ==========================================

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // ==========================================
    // ANDROID
    // ==========================================

    implementation(libs.androidx.core.ktx)

    // ==========================================
    // FRAGMENT Y BIOMETRIA
    // ==========================================

    implementation(
        "androidx.fragment:fragment:1.9.1"
    )

    // ==========================================
    // ARQUITECTURA MVVM
    // ==========================================

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // ==========================================
    // DATASTORE
    // ==========================================

    implementation(
        "androidx.datastore:datastore-preferences:1.1.7"
    )

    // ==========================================
    // ROOM + SQLITE
    // ==========================================

    implementation(
        "androidx.room:room-runtime:2.8.5"
    )

    implementation(
        "androidx.room:room-ktx:2.8.5"
    )

    // Generacion de codigo Room
    ksp(
        "androidx.room:room-compiler:2.8.5"
    )

    // ==========================================
    // AUTENTICACION BIOMETRICA
    // ==========================================

    implementation(
        "androidx.biometric:biometric:1.1.0"
    )

    // ==========================================
    // RETROFIT - API REST
    // ==========================================

    implementation(
        "com.squareup.retrofit2:retrofit:2.12.0"
    )

    // ==========================================
    // GSON CONVERTER - JSON
    // ==========================================

    implementation(
        "com.squareup.retrofit2:converter-gson:2.12.0"
    )

    // ==========================================
    // PRUEBAS UNITARIAS
    // ==========================================

    testImplementation(libs.junit)

    // Dobles de prueba (mocks) para repositorios, DAO y APIs
    testImplementation("io.mockk:mockk:1.14.5")

    // Pruebas de corrutinas, StateFlow y viewModelScope
    testImplementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2"
    )

    // org.json real (en android.jar solo existe como stub)
    testImplementation("org.json:json:20250517")

    androidTestImplementation(
        platform(libs.androidx.compose.bom)
    )

    androidTestImplementation(
        libs.androidx.compose.ui.test.junit4
    )

    androidTestImplementation(
        libs.androidx.espresso.core
    )

    androidTestImplementation(
        libs.androidx.junit
    )

    // ==========================================
    // HERRAMIENTAS DE DESARROLLO
    // ==========================================

    debugImplementation(
        libs.androidx.compose.ui.test.manifest
    )

    debugImplementation(
        libs.androidx.compose.ui.tooling
    )
}
