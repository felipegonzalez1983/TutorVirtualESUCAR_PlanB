# Tutor Virtual ESUCAR — SIVAGON Software

Proyecto académico de Desarrollo de Aplicaciones Móviles (DSY1105), DUOC UC.
Profesor: Juan Azócar M.

> Prototipo educativo. No es una aplicación oficial de Carabineros de Chile ni de la Escuela de Suboficiales.

## Equipo

- Felipe González
- Yanina Silva
- Vicente Valenzuela

## Objetivo

Apoyar el seguimiento del trabajo de título de estudiantes de ESUCAR mediante etapas, entregables, calendario, evidencias y herramientas de consulta académica.

## Tecnologías

### Aplicación Android

- Kotlin
- Jetpack Compose y Material Design 3
- Arquitectura MVVM
- Room / SQLite
- DataStore
- Retrofit
- Android Keystore para protección de sesiones

### Backend

- Node.js y Express
- SQLite
- API REST
- Autenticación mediante JWT
- Contraseñas protegidas mediante bcrypt
- Control de acceso según rol

### API externa

- Open-Meteo: información meteorológica mostrada en la aplicación.

## Arquitectura MVVM

- Model: representa los datos de la aplicación.
- View: pantallas y componentes desarrollados con Jetpack Compose.
- ViewModel: administra el estado y la lógica de presentación.
- Repository: organiza el acceso a datos locales y remotos.

La separación de responsabilidades facilita el mantenimiento y las pruebas.

## Funcionalidades

- Inicio de sesión y cierre de sesión.
- Recuperación de sesiones vigentes.
- Consulta de etapas y entregables.
- Formularios y gestión de entregables.
- Almacenamiento local con Room y DataStore.
- Consumo de servicios REST con Retrofit.
- Consulta de información meteorológica.
- Cámara, selección de documentos PDF y ubicación GPS.
- Herramientas de accesibilidad, navegación y notificaciones.

## Roles

| Rol | Entregables remotos |
|---|---|
| Estudiante | Consultar, crear y editar los propios |
| Docente | Consultar |
| Coordinador | Consultar y editar |
| Administrador | Crear, consultar, editar y eliminar |

Las restricciones se comprueban también en el backend; no dependen únicamente de ocultar botones.

## Endpoints del backend

| Método | Ruta | Función |
|---|---|---|
| GET | /api/salud | Comprobar el funcionamiento de la API |
| POST | /api/auth/login | Iniciar sesión |
| GET | /api/entregables | Consultar entregables |
| POST | /api/entregables | Crear entregables |
| PUT | /api/entregables/:id | Modificar entregables |
| DELETE | /api/entregables/:id | Eliminar entregables |
| GET | /api/seguridad/mi-perfil | Verificar usuario autenticado |
| GET | /api/seguridad/solo-administradores | Probar autorización administrativa |

Las operaciones protegidas utilizan tokens JWT y validaciones de permisos.

## Ejecución del backend

Se requiere Node.js con las dependencias indicadas en backend/package.json.

Desde la carpeta backend:

    npm ci
    node index.js

Para ejecutar el prototipo, se debe configurar localmente el entorno del backend sin publicar contraseñas ni secretos en GitHub.

## Ejecución de Android

1. Clonar este repositorio.
2. Abrir la carpeta del proyecto en Android Studio.
3. Sincronizar Gradle.
4. Revisar la URL del backend en la configuración de Retrofit.
5. Conectar un dispositivo Android compatible o iniciar un emulador.
6. Ejecutar la aplicación desde Android Studio.

En las pruebas realizadas se utilizó el backend local en:

    http://192.168.100.2:3000/

Esta dirección corresponde a una red de desarrollo y puede cambiar en otro computador. El servidor y el dispositivo deben tener conectividad entre sí.

## Pruebas

Se realizaron pruebas funcionales de la aplicación Android en una tablet Samsung.

Se registraron tres pruebas automatizadas del backend mediante node:test:

1. La API responde correctamente.
2. Se rechazan solicitudes protegidas sin JWT.
3. Se rechazan tokens JWT inválidos.

Resultado documentado: 3 pruebas aprobadas, 0 fallidas.

También se documentó una prueba HTTP 403, en la cual un estudiante autenticado intentó acceder a una ruta exclusiva del administrador.

Estas pruebas del backend no acreditan por sí solas la cobertura de pruebas unitarias de la lógica Android.

### Ejecutar pruebas del backend

Desde la carpeta backend:

    node --test esucar.test.js

## APK Release

Archivo de distribución:

    entrega_final/SIVAGON_TutorVirtualESUCAR_Release.apk

La APK fue generada y firmada digitalmente. Se verificó su firma mediante Android SDK apksigner, utilizando APK Signature Scheme v2.

La clave privada de firma se conserva fuera del repositorio público. No se publican contraseñas ni archivos privados de firma.

La instalación de esta versión Release en un segundo dispositivo Galaxy A13 quedó pendiente debido a un bloqueo de Google Play Protect. Las pruebas funcionales documentadas en la tablet Samsung corresponden a la versión de desarrollo.

## Control de versiones

El proyecto utiliza Git y GitHub para registrar los avances del código.

Repositorio:
https://github.com/felipegonzalez1983/TutorVirtualESUCAR_PlanB

## Estado del proyecto

Prototipo académico destinado a demostración y evaluación. La conexión al backend depende del entorno de red configurado y no corresponde a un servicio de producción publicado en Internet.
