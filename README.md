# SIVAGON Software — Tutor Virtual ESUCAR

**Informe técnico y documentación del encargo final transversal**  
**Asignatura:** DSY1105 — Desarrollo de Aplicaciones Móviles | **Institución:** DUOC UC  
**Profesor:** Juan Azócar M. | **Año:** 2026

> **Aviso institucional:** este es un prototipo académico educativo. No es una aplicación oficial de Carabineros de Chile ni de la Escuela de Suboficiales de Carabineros (ESUCAR).

## Índice

1. [Integrantes y propósito](#1-integrantes-y-propósito)
2. [Introducción y problemática](#2-introducción-y-problemática)
3. [Objetivos](#3-objetivos)
4. [Descripción y funcionalidades](#4-descripción-y-funcionalidades)
5. [Arquitectura y tecnologías](#5-arquitectura-y-tecnologías)
6. [Persistencia de datos](#6-persistencia-de-datos)
7. [Backend, endpoints y seguridad](#7-backend-endpoints-y-seguridad)
8. [Integraciones y recursos nativos](#8-integraciones-y-recursos-nativos)
9. [Pruebas automatizadas y cobertura](#9-pruebas-automatizadas-y-cobertura)
10. [Evidencias de funcionamiento](#10-evidencias-de-funcionamiento)
11. [Ejecución del proyecto](#11-ejecución-del-proyecto)
12. [APK firmada y consideraciones de instalación](#12-apk-firmada-y-consideraciones-de-instalación)
13. [Control de versiones y planificación](#13-control-de-versiones-y-planificación)
14. [Conclusiones y trabajo pendiente](#14-conclusiones-y-trabajo-pendiente)

## 1. Integrantes y propósito

**Equipo SIVAGON Software:** Felipe González, Yanina Silva y Vicente Valenzuela.  
**Proyecto:** Tutor Virtual ESUCAR.

El proyecto tiene como propósito apoyar el seguimiento del trabajo de título de estudiantes de ESUCAR a través de etapas, entregables, evidencias y herramientas de consulta académica. El trabajo fue desarrollado como prototipo para la asignatura DSY1105.

## 2. Introducción y problemática

El seguimiento de etapas y entregables académicos puede dificultarse cuando la información se consulta en distintos lugares. Para responder a esa necesidad se desarrolló **Tutor Virtual ESUCAR**, una aplicación Android que reúne funcionalidades de consulta, registro y seguimiento de actividades, junto a servicios de autenticación y consulta de información externa.

La solución combina una interfaz móvil con persistencia local y un backend propio, manteniendo separados los componentes visuales, la lógica de aplicación y el acceso a los datos.

## 3. Objetivos

**Objetivo general:** desarrollar una aplicación móvil educativa para apoyar la organización y el seguimiento de las etapas y entregables del trabajo de título en un escenario ESUCAR.

**Objetivos específicos:**

- Proporcionar una interfaz móvil con navegación y formularios para consultar y gestionar entregables.
- Aplicar arquitectura MVVM para separar la interfaz de la lógica.
- Utilizar persistencia local mediante Room/SQLite y DataStore.
- Integrar una API REST propia con autenticación JWT y permisos según el rol.
- Incorporar recursos del dispositivo y un servicio meteorológico externo.
- Verificar comportamientos del sistema mediante pruebas automatizadas y evidencias funcionales.

## 4. Descripción y funcionalidades

- Inicio y cierre de sesión; recuperación de una sesión vigente cuando el token sigue siendo aceptado.
- Consulta de etapas, entregables y herramientas académicas.
- Formularios para registrar entregables, con validación de título, descripción y fecha.
- Gestión de entregables locales y remotos según los permisos correspondientes.
- Cámara, selección de documentos PDF y visualización de ubicación GPS.
- Consulta del clima mediante Open-Meteo.
- Navegación, notificaciones y componentes de interfaz con Material Design 3.

### Roles de usuario

| Rol | Acceso documentado sobre entregables remotos |
|---|---|
| Estudiante | Consultar, crear y editar los propios |
| Docente | Consultar |
| Coordinador | Consultar y editar |
| Administrador | Crear, consultar, editar y eliminar |

Los permisos son comprobados también en el backend. Ocultar botones por rol no sustituye la validación de autorización del servidor.

**Nota de verificación:** la pauta también pide registro de cuentas, recuperación de contraseña y modificación del perfil. Antes de marcarlos como finalizados se requiere comprobar su funcionamiento real en esta versión del proyecto.

## 5. Arquitectura y tecnologías

| Capa | Tecnologías y responsabilidades |
|---|---|
| Interfaz Android | Kotlin, Jetpack Compose y Material 3 |
| Estado y lógica de presentación | ViewModel y `StateFlow` |
| Acceso a datos | Clases Repository, Retrofit y DAO de Room |
| Persistencia local | Room/SQLite y DataStore |
| Servicios propios | Node.js, Express, API REST y SQLite |
| Seguridad | JWT, contraseñas protegidas mediante bcrypt, Android Keystore para sesiones cifradas |
| Servicio público | Open-Meteo |
| Control de versiones | Git y GitHub |

### Patrón MVVM

```text
Vista (Jetpack Compose)
        │ observa estado y envía acciones
        ▼
ViewModel (estado, validaciones y operaciones)
        │ delega acceso a datos
        ▼
Repository
    ├── Room / SQLite y DataStore (local)
    └── Retrofit / REST (remoto)
                ├── Backend Express + SQLite
                └── API pública Open-Meteo
```

**Ejemplos del código:** `LoginViewModel`, `RegistroEntregableViewModel`, `AuthRepository`, `EntregablesRemoteRepository` y `EsucarRoomRepository`. `ValidacionEntregable` concentra las reglas de formulario fuera de las pantallas de Compose.

## 6. Persistencia de datos

**Almacenamiento local:** Room utiliza entidades y consultas de base de datos para persistir entregables y etapas. DataStore conserva preferencias de la aplicación. La sesión se almacena cifrada con componentes de seguridad de Android.

**Almacenamiento remoto:** el backend Node.js utiliza SQLite para guardar los datos de sus servicios. La aplicación intercambia información con los endpoints mediante Retrofit, sin confundir el almacenamiento local con el del servidor.

En una demostración debe poder explicarse qué información se consulta localmente y qué información depende de que el backend esté encendido.

## 7. Backend, endpoints y seguridad

El backend está construido en **Node.js + Express**, no en Spring Boot. Implementa una API REST y autenticación JWT.

| Método | Endpoint | Propósito |
|---|---|---|
| GET | `/api/salud` | Comprobar funcionamiento del servicio |
| POST | `/api/auth/login` | Iniciar sesión |
| GET | `/api/entregables` | Consultar entregables |
| POST | `/api/entregables` | Crear entregables |
| PUT | `/api/entregables/:id` | Modificar entregables |
| DELETE | `/api/entregables/:id` | Eliminar entregables |
| GET | `/api/seguridad/mi-perfil` | Verificar un usuario autenticado |
| GET | `/api/seguridad/solo-administradores` | Comprobar acceso administrativo |

La autenticación entrega un token JWT que se utiliza al acceder a rutas protegidas. El backend aplica controles de permisos y responde con errores cuando un usuario no está autorizado (por ejemplo, HTTP 403). Las contraseñas se almacenan utilizando bcrypt. No se deben publicar tokens, claves privadas, contraseñas ni archivos `.env`.

## 8. Integraciones y recursos nativos

**API externa:** Open-Meteo proporciona información meteorológica que se consulta desde la aplicación y se presenta en pantalla.

**Recursos del dispositivo:** cámara, ubicación GPS y selección de archivos PDF. Se integran en el flujo de uso del prototipo. La autenticación biométrica también forma parte de la implementación, según la configuración del dispositivo.

## 9. Pruebas automatizadas y cobertura

### 9.1 Pruebas Android (JUnit y Gradle)

Las pruebas unitarias se ejecutan en la JVM, sin emulador. Los repositorios, DAO y APIs se reemplazan por dobles de prueba con **MockK**, y las corrutinas de los ViewModels se controlan con **kotlinx-coroutines-test**. Para poder hacerlo, los ViewModels y repositorios reciben sus dependencias por constructor (con valores por defecto, por lo que la app los sigue creando igual con `viewModel()`).

| Clase de prueba | Qué verifica | Pruebas |
|---|---|---:|
| `LoginViewModelTest` | Login, roles, JWT vencido o inválido, cierre y restauración de sesión | 16 |
| `EvidenciasViewModelTest` | Registro de PDF y fotos, duplicados, eliminación y errores | 16 |
| `EntregablesApiViewModelTest` | CRUD remoto (GET, POST, PUT, DELETE), validaciones y errores de red | 15 |
| `ValidacionEntregableTest` | Título, descripción y fechas del formulario | 12 |
| `AuthRepositoryTest` | Respuestas del backend, errores HTTP 400/401/429/500 y sin conexión | 9 |
| `EsucarRoomRepositoryTest` | Repositorio Room con DAO simulados y validación de evidencias | 7 |
| `CatalogosRepositoryTest` | Etapas, hitos, rúbricas, cuentas demo y token JWT en memoria | 7 |
| `EntregablesRemoteRepositoryTest` | Llamadas Retrofit del CRUD de entregables | 6 |
| `RegistroEntregableViewModelTest` | Validación y guardado de entregables en Room | 6 |
| `EtapasViewModelTest` | Búsqueda sin tildes ni mayúsculas y estados por etapa | 6 |
| `ActualizacionesRepositoryTest` | Novedades: JSON, HTTPS obligatorio y contenido guardado sin conexión | 5 |
| `EntregablesViewModelTest` | Sincronización DataStore/Room y estados válidos | 5 |
| `EsucarDatabaseViewModelTest` | Inicialización de la base de datos y errores | 3 |
| `ClimaViewModelTest` | Consulta a Open-Meteo y error sin Internet | 2 |
| `ExampleUnitTest` | Prueba de ejemplo del proyecto | 1 |
| **Total** | | **116** |

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

### 9.2 Cobertura JaCoCo de la lógica

La tarea `reporteCoberturaLogica` ejecuta las pruebas y genera el informe:

```powershell
.\gradlew.bat :app:reporteCoberturaLogica
```

Informe: `app/build/reports/jacoco/reporteCoberturaLogica/html/index.html`

**Alcance medido (lógica):** ViewModels, repositorios, validaciones, modelos y la capa REST (`viewmodel`, `data`, `data/remote`, `data/local`, `model`).

**Excluido, con justificación:** código que solo puede probarse en un dispositivo o emulador mediante pruebas instrumentadas: pantallas Compose (`ui`), navegación, notificaciones, `MainActivity`, la base de datos Room y sus DAO (código generado), DataStore (`*Preferences`), Android Keystore (`SesionSeguraStore`), biometría y GPS (`*Helper`) y la configuración de los clientes Retrofit. La lista exacta está en `app/build.gradle.kts` (`exclusionesCobertura`).

El informe anterior (0,49 % de instrucciones) medía toda la aplicación, incluidas las pantallas, con 8 pruebas. Se conserva en las evidencias 04, 06 y 08 (sección 10) como registro del proceso.

**Resultado:** ver Evidencia 13 (porcentaje final de cobertura) y Evidencia 14 (resultado de las pruebas).

### 9.3 Pruebas del backend (Node.js)

Con `node:test` se ejecutaron tres pruebas automatizadas: respuesta de la API, rechazo de solicitudes protegidas sin JWT y rechazo de tokens inválidos. Se obtuvo **3 de 3 aprobadas**. Además, se registró una comprobación de respuesta HTTP 403 ante una acción restringida.

```powershell
cd backend
node --test esucar.test.js
```

![Evidencia de pruebas backend](entrega_final/documentacion/02_Evidencias/Evidencia_12_Pruebas_Backend.png)

*Evidencia 12. Ejecución documentada de las pruebas automatizadas del backend.*

## 10. Evidencias de funcionamiento

Las capturas a continuación corresponden a pruebas y demostraciones registradas durante el desarrollo; sus nombres identifican cada escenario:

### API REST y entregables

![Evidencia 01: integración REST en tablet](entrega_final/documentacion/02_Evidencias/Evidencia_01_Retrofit_API_REST_Tablet.webp)

*Evidencia 01. Interfaz de la aplicación con información obtenida mediante Retrofit.*

![Evidencia 02: creación de entregable](entrega_final/documentacion/02_Evidencias/Evidencia_02_POST_Entregable_Tablet.webp)

*Evidencia 02. Operación POST de creación de un entregable desde la aplicación.*

![Evidencia 09: edición de entregable](entrega_final/documentacion/02_Evidencias/Evidencia_09_PUT_Entregable_Tablet.webp)

*Evidencia 09. Operación PUT de edición de un entregable.*

![Evidencia 10: eliminación de entregable](entrega_final/documentacion/02_Evidencias/Evidencia_10_DELETE_Entregable_Tablet.webp)

*Evidencia 10. Operación DELETE de eliminación de un entregable.*

### API meteorológica externa

![Evidencia 11: API pública Open-Meteo](entrega_final/documentacion/02_Evidencias/Evidencia_11_API_OpenMeteo_Tablet.webp)

*Evidencia 11. Visualización de datos meteorológicos obtenidos de una API pública.*

### Histórico de pruebas

Se conservan capturas de la ejecución inicial con 8 pruebas, la ampliación a 24 y los reportes sucesivos de cobertura, para documentar el proceso de medición:

- [Evidencia 03 — 8 pruebas Android](entrega_final/documentacion/02_Evidencias/Evidencia_03_Pruebas_Unitarias_Android.png)
- [Evidencia 04 — cobertura inicial](entrega_final/documentacion/02_Evidencias/Evidencia_04_Cobertura_Inicial_JaCoCo.png)
- [Evidencia 05 — 24 pruebas Android](entrega_final/documentacion/02_Evidencias/Evidencia_05_24_Pruebas_Android_Aprobadas.webp)
- [Evidencia 06 — cobertura con 24 pruebas](entrega_final/documentacion/02_Evidencias/Evidencia_06_Cobertura_24_Pruebas.png)
- [Evidencia 07 — pruebas Android de la versión anterior](entrega_final/documentacion/02_Evidencias/Evidencia_07_33_Pruebas_Android.png)
- [Evidencia 08 — cobertura de toda la app en la versión anterior](entrega_final/documentacion/02_Evidencias/Evidencia_08_Cobertura_33_Pruebas.png)

## 11. Ejecución del proyecto

### 11.1 Backend

Requisitos: Node.js y las dependencias del proyecto.

```powershell
cd backend
npm ci
node index.js
```

El backend necesita su propia configuración local. No se deben subir archivos `.env`, credenciales ni datos privados al repositorio.

### 11.2 Android

1. Clonar el repositorio y abrirlo con Android Studio.
2. Sincronizar el proyecto Gradle.
3. Comprobar que la URL configurada en Retrofit corresponda a un backend accesible.
4. Conectar una tablet/teléfono compatible o iniciar un emulador.
5. Ejecutar desde Android Studio y verificar autenticación, consultas y operaciones CRUD.

Durante las pruebas se usó `http://192.168.100.2:3000/`, una dirección **local y no permanente**. En otra red deberá ajustarse; el dispositivo y el servidor deben poder comunicarse.

## 12. APK firmada y consideraciones de instalación

**APK Release:** [`entrega_final/SIVAGON_TutorVirtualESUCAR_Release.apk`](entrega_final/SIVAGON_TutorVirtualESUCAR_Release.apk).

Se generó y verificó su firma con `apksigner`, utilizando APK Signature Scheme v2. La clave privada de firma (`.jks`) se mantiene fuera del repositorio público por seguridad.

**Limitación documentada:** la instalación de esa versión Release en un segundo dispositivo Galaxy A13 quedó pendiente por un bloqueo de Google Play Protect. La demostración funcional en la tablet Samsung se realizó con la versión de desarrollo. No se afirma que se haya instalado exitosamente la Release en ese segundo equipo.

## 13. Control de versiones y planificación

**Repositorio público:** https://github.com/felipegonzalez1983/TutorVirtualESUCAR_PlanB  
**Versión publicada verificada:** commit `d5bf4b2` (`feat: entrega final SIVAGON ESUCAR con seguridad, API, pruebas y APK firmada`).

Git permite registrar versiones del código y GitHub facilita la consulta del historial. Para documentar planificación colaborativa en Trello se requiere mostrar el tablero y la actividad real; esa evidencia **queda pendiente de verificación** y no se inventa.

## 14. Conclusiones y trabajo pendiente

En este proyecto desarrollamos una aplicación Android con arquitectura MVVM, persistencia local, comunicación con servicios REST propios, autenticación por roles y consulta de una API externa. Las pruebas automatizadas nos permitieron comprobar validaciones de formularios y diferentes respuestas de autenticación. Asimismo, la medición de cobertura nos mostró una limitación importante: pasar todas las pruebas no significa cubrir toda la lógica del proyecto.

Se agregaron pruebas unitarias de ViewModels y repositorios y un informe JaCoCo enfocado en la lógica (sección 9). Como mejoras pendientes identificamos agregar pruebas instrumentadas para las pantallas y la base de datos Room, comprobar el registro de cuentas, recuperación de contraseñas y modificación de perfiles, validar la instalación de la APK Release en otros dispositivos y reforzar la documentación del trabajo colaborativo.

Este repositorio corresponde a un **prototipo académico**, dependiente de un backend de desarrollo local, y no a un servicio productivo institucional.
