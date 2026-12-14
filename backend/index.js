
/*
==================================================
 TUTOR VIRTUAL ESUCAR - BACKEND API REST
 Node.js + Express + SQLite
==================================================

 CRUD de entregables:
 GET     /api/entregables
 GET     /api/entregables/:id
 POST    /api/entregables
 PUT     /api/entregables/:id
 DELETE  /api/entregables/:id

 Base de datos: esucar_backend.db
==================================================
*/

require("dotenv").config();

const express = require("express");
const cors = require("cors");
const db = require("./database");
const authRouter = require("./auth");
const seguridadRouter = require("./seguridadRoutes");
const { autenticarToken, permitirRoles } = require("./authMiddleware");

const app = express();

const PORT = process.env.PORT || 3000;

// ==========================================
// CONFIGURACION
// ==========================================

app.use(cors());
app.use(express.json({ limit: "1mb" }));

// ==========================================
// FUNCIONES DE VALIDACION
// ==========================================

const estadosPermitidos = [
    "pendiente",
    "en_progreso",
    "completado"
];

function validarEntregable(datos) {

    if (
        !Number.isInteger(datos.etapa_id) ||
        datos.etapa_id <= 0
    ) {
        return "La etapa debe ser un numero entero positivo.";
    }

    if (
        typeof datos.titulo !== "string" ||
        datos.titulo.trim().length === 0
    ) {
        return "El titulo es obligatorio.";
    }

    if (datos.titulo.trim().length > 150) {
        return "El titulo no puede superar 150 caracteres.";
    }

    if (
        datos.descripcion !== undefined &&
        typeof datos.descripcion !== "string"
    ) {
        return "La descripcion debe ser un texto.";
    }

    if (
        datos.estado !== undefined &&
        !estadosPermitidos.includes(datos.estado)
    ) {
        return "Estado no valido.";
    }

    return null;
}

function validarId(id) {

    const numero = Number(id);

    if (
        !Number.isSafeInteger(numero) ||
        numero <= 0
    ) {
        return null;
    }

    return numero;
}

// ==========================================
// RUTA PRINCIPAL
// ==========================================

app.get("/", (req, res) => {

    res.json({
        aplicacion: "Tutor Virtual ESUCAR",
        servicio: "API REST de entregables",
        estado: "Funcionando correctamente",
        version: "1.0.0"
    });

});

// ==========================================
// VERIFICAR ESTADO DEL SERVIDOR
// ==========================================

app.get("/api/salud", (req, res) => {

    const resultado = db.prepare(
        "SELECT 1 AS conectado"
    ).get();

    res.status(200).json({
        ok: true,
        mensaje: "API de ESUCAR funcionando",
        baseDatos: resultado.conectado === 1
            ? "SQLite conectado"
            : "SQLite no disponible",
        fecha: new Date().toISOString()
    });

});

// ==========================================
// SEGURIDAD DE ENTREGABLES
// Autenticacion obligatoria en todas las rutas.
// ==========================================

app.use("/api/auth", authRouter);
app.use("/api/seguridad", seguridadRouter);

app.use("/api/entregables", autenticarToken);

function puedeLeerEntregable(usuario, entregable) {
    if (usuario.rol === "estudiante") {
        return entregable.usuario_id === usuario.id;
    }
    return ["docente", "coordinador", "administrador"].includes(usuario.rol);
}

function puedeEditarEntregable(usuario, entregable) {
    if (usuario.rol === "estudiante") {
        return entregable.usuario_id === usuario.id;
    }
    return ["coordinador", "administrador"].includes(usuario.rol);
}

function accesoDenegado(res) {
    return res.status(403).json({
        ok: false,
        mensaje: "No tienes permiso para esta operacion"
    });
}

// ==========================================
// GET - LISTAR ENTREGABLES
// ==========================================

app.get("/api/entregables", (req, res) => {

    try {

        const etapaId = req.query.etapa_id;

        let entregables;

        if (etapaId !== undefined) {

            const etapa = validarId(etapaId);

            if (etapa === null) {
                return res.status(400).json({
                    ok: false,
                    mensaje: "etapa_id no valido"
                });
            }

            entregables = db.prepare(`
                SELECT *
                FROM entregables
                WHERE etapa_id = ?
                  AND (? <> 'estudiante' OR usuario_id = ?)
                ORDER BY id DESC
            `).all(etapa, req.usuario.rol, req.usuario.id);

        } else {

            entregables = db.prepare(`
                SELECT *
                FROM entregables
                WHERE (? <> 'estudiante' OR usuario_id = ?)
                ORDER BY id DESC
            `).all(req.usuario.rol, req.usuario.id);

        }

        res.json({
            ok: true,
            total: entregables.length,
            datos: entregables
        });

    } catch (error) {

        console.error(error);

        res.status(500).json({
            ok: false,
            mensaje: "Error al consultar entregables"
        });

    }

});

// ==========================================
// GET - OBTENER ENTREGABLE POR ID
// ==========================================

app.get("/api/entregables/:id", (req, res) => {

    try {

        const id = validarId(req.params.id);

        if (id === null) {
            return res.status(400).json({
                ok: false,
                mensaje: "ID no valido"
            });
        }

        const entregable = db.prepare(`
            SELECT *
            FROM entregables
            WHERE id = ?
        `).get(id);

        if (!entregable) {
            return res.status(404).json({
                ok: false,
                mensaje: "Entregable no encontrado"
            });
        }

        if (!puedeLeerEntregable(req.usuario, entregable)) {
            return accesoDenegado(res);
        }

        res.json({
            ok: true,
            datos: entregable
        });

    } catch (error) {

        console.error(error);

        res.status(500).json({
            ok: false,
            mensaje: "Error al consultar el entregable"
        });

    }

});

// ==========================================
// POST - CREAR ENTREGABLE
// ==========================================

app.post(
    "/api/entregables",
    permitirRoles("estudiante", "administrador"),
    (req, res) => {

        try {

            const datos = req.body;

            if (
                !datos ||
                typeof datos !== "object" ||
                Array.isArray(datos)
            ) {
                return res.status(400).json({
                    ok: false,
                    mensaje: "Debes enviar un objeto JSON"
                });
            }

            const errorValidacion = validarEntregable(datos);

            if (errorValidacion) {
                return res.status(400).json({
                    ok: false,
                    mensaje: errorValidacion
                });
            }

            const resultado = db.prepare(`
                INSERT INTO entregables (
                    etapa_id,
                    titulo,
                    descripcion,
                    estado,
                    usuario_id
                )
                VALUES (?, ?, ?, ?, ?)
            `).run(
                datos.etapa_id,
                datos.titulo.trim(),
                (datos.descripcion || "").trim(),
                datos.estado || "pendiente",
                req.usuario.id
            );

            const nuevo = db.prepare(`
                SELECT *
                FROM entregables
                WHERE id = ?
            `).get(resultado.lastInsertRowid);

            res.status(201).json({
                ok: true,
                mensaje: "Entregable creado correctamente",
                datos: nuevo
            });

        } catch (error) {

            console.error(error);

            res.status(500).json({
                ok: false,
                mensaje: "Error al crear el entregable"
            });

        }

    }
);

// ==========================================
// PUT - ACTUALIZAR ENTREGABLE
// ==========================================

app.put("/api/entregables/:id", (req, res) => {

    try {

        const id = validarId(req.params.id);

        if (id === null) {
            return res.status(400).json({
                ok: false,
                mensaje: "ID no valido"
            });
        }

        const existente = db.prepare(`
            SELECT *
            FROM entregables
            WHERE id = ?
        `).get(id);

        if (!existente) {
            return res.status(404).json({
                ok: false,
                mensaje: "Entregable no encontrado"
            });
        }

        if (!puedeEditarEntregable(req.usuario, existente)) {
            return accesoDenegado(res);
        }

        const datos = req.body;

        if (
            !datos ||
            typeof datos !== "object" ||
            Array.isArray(datos)
        ) {
            return res.status(400).json({
                ok: false,
                mensaje: "Debes enviar un objeto JSON"
            });
        }

        const actualizado = {
            etapa_id: datos.etapa_id ?? existente.etapa_id,
            titulo: datos.titulo ?? existente.titulo,
            descripcion: datos.descripcion ?? existente.descripcion,
            estado: datos.estado ?? existente.estado
        };

        const errorValidacion = validarEntregable(actualizado);

        if (errorValidacion) {
            return res.status(400).json({
                ok: false,
                mensaje: errorValidacion
            });
        }

        db.prepare(`
            UPDATE entregables
            SET etapa_id = ?,
                titulo = ?,
                descripcion = ?,
                estado = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id = ?
        `).run(
            actualizado.etapa_id,
            actualizado.titulo.trim(),
            actualizado.descripcion.trim(),
            actualizado.estado,
            id
        );

        const entregable = db.prepare(`
            SELECT *
            FROM entregables
            WHERE id = ?
        `).get(id);

        res.json({
            ok: true,
            mensaje: "Entregable actualizado correctamente",
            datos: entregable
        });

    } catch (error) {

        console.error(error);

        res.status(500).json({
            ok: false,
            mensaje: "Error al actualizar el entregable"
        });

    }

});

// ==========================================
// DELETE - ELIMINAR ENTREGABLE
// ==========================================

app.delete(
    "/api/entregables/:id",
    permitirRoles("administrador"),
    (req, res) => {

        try {

            const id = validarId(req.params.id);

            if (id === null) {
                return res.status(400).json({
                    ok: false,
                    mensaje: "ID no valido"
                });
            }

            const resultado = db.prepare(`
                DELETE FROM entregables
                WHERE id = ?
            `).run(id);

            if (resultado.changes === 0) {
                return res.status(404).json({
                    ok: false,
                    mensaje: "Entregable no encontrado"
                });
            }

            res.json({
                ok: true,
                mensaje: "Entregable eliminado correctamente"
            });

        } catch (error) {

            console.error(error);

            res.status(500).json({
                ok: false,
                mensaje: "Error al eliminar el entregable"
            });

        }

    }
);

// ==========================================
// RUTAS NO ENCONTRADAS
// ==========================================

app.use((req, res) => {

    res.status(404).json({
        ok: false,
        mensaje: "Ruta no encontrada"
    });

});

// ==========================================
// INICIAR SERVIDOR
// ==========================================

app.listen(PORT, "0.0.0.0", () => {

    console.log("=====================================");
    console.log(" TUTOR VIRTUAL ESUCAR - BACKEND");
    console.log("=====================================");
    console.log("Servidor activo en puerto " + PORT);
    console.log("SQLite conectado correctamente");
    console.log("=====================================");
    console.log("GET    /api/salud");
    console.log("GET    /api/entregables");
    console.log("GET    /api/entregables/:id");
    console.log("POST   /api/entregables");
    console.log("PUT    /api/entregables/:id");
    console.log("DELETE /api/entregables/:id");
    console.log("=====================================");

});
