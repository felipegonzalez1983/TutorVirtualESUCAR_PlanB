
const Database = require("better-sqlite3");
const path = require("path");

// ==========================================
// TUTOR VIRTUAL ESUCAR
// BASE DE DATOS SQLITE DEL BACKEND
// ==========================================

const rutaDB = path.join(__dirname, "esucar_backend.db");

const db = new Database(rutaDB);

// Configuración de SQLite
db.pragma("foreign_keys = ON");
db.pragma("journal_mode = WAL");

// ==========================================
// TABLA ENTREGABLES
// ==========================================

db.exec(`
    CREATE TABLE IF NOT EXISTS entregables (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        etapa_id INTEGER NOT NULL,
        titulo TEXT NOT NULL,
        descripcion TEXT NOT NULL DEFAULT '',
        estado TEXT NOT NULL DEFAULT 'pendiente',
        fecha_creacion TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
        fecha_actualizacion TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
    )
`);

// ==========================================
// COMPROBACIÓN
// ==========================================

const resultado = db.prepare(
    "SELECT 1 AS conectado"
).get();

if (resultado.conectado !== 1) {
    throw new Error("No se pudo conectar a SQLite");
}

console.log("====================================");
console.log(" TUTOR VIRTUAL ESUCAR - BASE DE DATOS");
console.log("====================================");
console.log("SQLite conectado correctamente");
console.log("Tabla entregables preparada");
console.log("Base de datos: esucar_backend.db");
console.log("====================================");

// Exportar conexión para utilizarla desde Express
module.exports = db;
