
const express = require("express");

const {
    autenticarToken,
    permitirRoles
} = require("./authMiddleware");

const router = express.Router();

// Cualquier usuario autenticado puede consultar
// su propia información.
router.get(
    "/mi-perfil",
    autenticarToken,
    (req, res) => {
        return res.json({
            ok: true,
            mensaje: "Token verificado correctamente",
            datos: req.usuario
        });
    }
);

// Solo administradores pueden acceder a esta ruta.
router.get(
    "/solo-administradores",
    autenticarToken,
    permitirRoles("administrador"),
    (req, res) => {
        return res.json({
            ok: true,
            mensaje: "Acceso administrativo autorizado"
        });
    }
);

module.exports = router;
