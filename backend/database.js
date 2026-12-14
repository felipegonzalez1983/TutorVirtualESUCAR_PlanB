
const Database = require("better-sqlite3");
const path = require("path");

// ==========================================
// TUTOR VIRTUAL ESUCAR
// BASE DE DATOS SQLITE DEL BACKEND
// ==========================================

const rutaDB = path.join(
    __dirname,
    "esucar_backend.db"
);

const db = new Database(rutaDB);

// ==========================================
// CONFIGURACION SQLITE
// ==========================================

db.pragma("foreign_keys = ON");
db.pragma("journal_mode = WAL");

// ==========================================
// TABLA ENTREGABLES EXISTENTE
// NO ELIMINAMOS DATOS
// ==========================================

db.exec(`
    CREATE TABLE IF NOT EXISTS entregables (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        etapa_id INTEGER NOT NULL,
        titulo TEXT NOT NULL,
        descripcion TEXT NOT NULL DEFAULT '',
        estado TEXT NOT NULL DEFAULT 'pendiente',
        fecha_creacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,
        fecha_actualizacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP
    )
`);

// ==========================================
// TABLA USUARIOS
// ==========================================

db.exec(`
    CREATE TABLE IF NOT EXISTS usuarios (
        id INTEGER PRIMARY KEY AUTOINCREMENT,

        identificador TEXT NOT NULL
            COLLATE NOCASE UNIQUE,

        nombre TEXT NOT NULL,

        correo TEXT NOT NULL
            COLLATE NOCASE UNIQUE,

        curso TEXT NOT NULL DEFAULT '',

        rol TEXT NOT NULL DEFAULT 'estudiante'
            CHECK (
                rol IN (
                    'estudiante',
                    'docente',
                    'coordinador',
                    'administrador'
                )
            ),

        password_hash TEXT NOT NULL,

        activo INTEGER NOT NULL DEFAULT 1
            CHECK (activo IN (0, 1)),

        fecha_creacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,

        fecha_actualizacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP
    )
`);

// ==========================================
// INDICES DE USUARIOS
// ==========================================

db.exec(`
    CREATE INDEX IF NOT EXISTS idx_usuarios_rol
    ON usuarios (rol);

    CREATE INDEX IF NOT EXISTS idx_usuarios_activo
    ON usuarios (activo);
`);

// ==========================================
// MIGRACION SEGURA DE ENTREGABLES
//
// Añade usuario_id solo si no existe.
//
// Los entregables antiguos quedan con
// usuario_id = NULL hasta que decidamos
// a quien pertenecen.
//
// NO ASIGNAMOS propietarios inventados.
// ==========================================

const columnasEntregables = db.prepare(`
    PRAGMA table_info(entregables)
`).all();

const existeUsuarioId = columnasEntregables.some(
    columna => columna.name === "usuario_id"
);

if (!existeUsuarioId) {

    db.exec(`
        ALTER TABLE entregables
        ADD COLUMN usuario_id INTEGER
            REFERENCES usuarios(id)
    `);

    console.log(
        "MIGRACION OK: usuario_id agregado " +
        "a entregables"
    );

} else {

    console.log(
        "MIGRACION OK: usuario_id ya existe"
    );
}

// ==========================================
// INDICES DE ENTREGABLES
// ==========================================

db.exec(`
    CREATE INDEX IF NOT EXISTS
        idx_entregables_usuario
    ON entregables (usuario_id);

    CREATE INDEX IF NOT EXISTS
        idx_entregables_etapa
    ON entregables (etapa_id);
`);

// ==========================================
// TABLA RECUPERACION DE CONTRASENA
// ==========================================

db.exec(`
    CREATE TABLE IF NOT EXISTS
    recuperaciones_contrasena (

        id INTEGER PRIMARY KEY AUTOINCREMENT,

        usuario_id INTEGER NOT NULL,

        token_hash TEXT NOT NULL UNIQUE,

        expira_en TEXT NOT NULL,

        utilizado INTEGER NOT NULL DEFAULT 0
            CHECK (utilizado IN (0, 1)),

        fecha_creacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,

        FOREIGN KEY (usuario_id)
            REFERENCES usuarios(id)
            ON DELETE CASCADE
    )
`);

// ==========================================
// COMPROBAR CONEXION
// ==========================================

const resultado = db.prepare(`
    SELECT 1 AS conectado
`).get();

if (resultado.conectado !== 1) {
    throw new Error(
        "No se pudo conectar a SQLite"
    );
}

// ==========================================
// COMPROBAR TABLAS
// ==========================================

const tablas = db.prepare(`
    SELECT name
    FROM sqlite_master
    WHERE type = 'table'
      AND name IN (
          'entregables',
          'usuarios',
          'recuperaciones_contrasena'
      )
    ORDER BY name
`).all();

// ==========================================
// COMPROBAR DATOS EXISTENTES
// ==========================================

const totalEntregables = db.prepare(`
    SELECT COUNT(*) AS total
    FROM entregables
`).get();

const totalUsuarios = db.prepare(`
    SELECT COUNT(*) AS total
    FROM usuarios
`).get();

const sinPropietario = db.prepare(`
    SELECT COUNT(*) AS total
    FROM entregables
    WHERE usuario_id IS NULL
`).get();

// ==========================================
// COMPROBAR INTEGRIDAD
// ==========================================

const integridad = db.pragma(
    "integrity_check",
    { simple: true }
);

if (integridad !== "ok") {
    throw new Error(
        "Error de integridad SQLite: " +
        integridad
    );
}

const erroresFK = db.pragma(
    "foreign_key_check"
);

if (erroresFK.length > 0) {
    throw new Error(
        "Existen referencias invalidas " +
        "en SQLite"
    );
}

// ==========================================
// DIAGNOSTICO
// ==========================================

console.log("====================================");
console.log(" TUTOR VIRTUAL ESUCAR - BASE DE DATOS");
console.log("====================================");

console.log("SQLite conectado correctamente");

console.log(
    "Base de datos: esucar_backend.db"
);

console.log("------------------------------------");
console.log("TABLAS PREPARADAS:");

tablas.forEach(tabla => {
    console.log(" - " + tabla.name);
});

console.log("------------------------------------");

console.log(
    "Entregables existentes: " +
    totalEntregables.total
);

console.log(
    "Usuarios registrados: " +
    totalUsuarios.total
);

console.log(
    "Entregables sin propietario: " +
    sinPropietario.total
);

console.log("Integridad SQLite: OK");
console.log("====================================");

// ==========================================
// EXPORTAR CONEXION PARA EXPRESS
// ==========================================

module.exports = db;
