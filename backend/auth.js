
"use strict";

// ==========================================
// TUTOR VIRTUAL ESUCAR - SIVAGON
// AUTENTICACION API REST
// Node.js + Express + SQLite + bcrypt + JWT
// ==========================================

const express = require("express");
const bcrypt = require("bcrypt");
const jwt = require("jsonwebtoken");
const db = require("./database");

const router = express.Router();

const JWT_ISSUER = "tutor-virtual-esucar";
const JWT_AUDIENCE = "esucar-app";
const TOKEN_EXPIRACION = "1h";
const EXPIRACION_SEGUNDOS = 3600;

// ==========================================
// VALIDAR CONFIGURACION JWT
// ==========================================

function obtenerSecretoJWT() {
    const secreto = process.env.JWT_SECRET;

    if (!secreto || secreto.length < 64) {
        throw new Error(
            "JWT_SECRET no configurada correctamente."
        );
    }

    return secreto;
}

// ==========================================
// USUARIO PUBLICO
// Nunca devolver password_hash
// ==========================================

function usuarioPublico(usuario) {
    return {
        id: usuario.id,
        identificador: usuario.identificador,
        nombre: usuario.nombre,
        correo: usuario.correo,
        curso: usuario.curso,
        rol: usuario.rol
    };
}

// ==========================================
// POST /api/auth/login
// ==========================================

router.post("/login", async (req, res) => {
    try {
        const { identificador, contrasena } = req.body || {};

        if (
            typeof identificador !== "string" ||
            typeof contrasena !== "string" ||
            !identificador.trim() ||
            !contrasena
        ) {
            return res.status(400).json({
                ok: false,
                mensaje: "Identificador y contraseña obligatorios.",
                datos: null,
                token: null
            });
        }

        // Buscar por identificador o correo.
        const usuario = db.prepare(`
            SELECT
                id,
                identificador,
                nombre,
                correo,
                curso,
                rol,
                password_hash,
                activo
            FROM usuarios
            WHERE (
                identificador = ? COLLATE NOCASE
                OR correo = ? COLLATE NOCASE
            )
            LIMIT 1
        `).get(
            identificador.trim(),
            identificador.trim()
        );

        if (!usuario || usuario.activo !== 1) {
            return res.status(401).json({
                ok: false,
                mensaje: "Credenciales incorrectas.",
                datos: null,
                token: null
            });
        }

        // Comparar contraseña con el hash bcrypt.
        const contrasenaValida = await bcrypt.compare(
            contrasena,
            usuario.password_hash
        );

        if (!contrasenaValida) {
            return res.status(401).json({
                ok: false,
                mensaje: "Credenciales incorrectas.",
                datos: null,
                token: null
            });
        }

        // JWT compatible con authMiddleware.js.
        const token = jwt.sign(
            {},
            obtenerSecretoJWT(),
            {
                algorithm: "HS256",
                subject: String(usuario.id),
                issuer: JWT_ISSUER,
                audience: JWT_AUDIENCE,
                expiresIn: TOKEN_EXPIRACION
            }
        );

        return res.status(200).json({
            ok: true,
            mensaje: "Inicio de sesión exitoso.",
            datos: usuarioPublico(usuario),
            token,
            tipoToken: "Bearer",
            expiraEnSegundos: EXPIRACION_SEGUNDOS
        });

    } catch (error) {
        console.error(
            "Error en inicio de sesión:",
            error.message
        );

        return res.status(500).json({
            ok: false,
            mensaje: "Error interno de autenticación.",
            datos: null,
            token: null
        });
    }
});

module.exports = router;
