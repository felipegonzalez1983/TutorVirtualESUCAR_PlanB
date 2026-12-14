
const jwt = require("jsonwebtoken");
const db = require("./database");

function autenticarToken(req, res, next) {
    try {
        const encabezado = req.headers.authorization;

        if (
            !encabezado ||
            !encabezado.startsWith("Bearer ")
        ) {
            return res.status(401).json({
                ok: false,
                mensaje: "Token de acceso requerido."
            });
        }

        const token = encabezado.substring(7).trim();

        if (!token) {
            return res.status(401).json({
                ok: false,
                mensaje: "Token de acceso requerido."
            });
        }

        const secreto = process.env.JWT_SECRET;

        if (!secreto || secreto.length < 64) {
            throw new Error("JWT_SECRET no configurada");
        }

        const datos = jwt.verify(token, secreto, {
            algorithms: ["HS256"],
            issuer: "tutor-virtual-esucar",
            audience: "esucar-app"
        });

        const usuario = db.prepare(`
            SELECT id, identificador, nombre,
                   correo, curso, rol
            FROM usuarios
            WHERE id = ? AND activo = 1
        `).get(datos.sub);

        if (!usuario) {
            return res.status(401).json({
                ok: false,
                mensaje: "Usuario no autorizado."
            });
        }

        // Siempre utilizar el rol actual de SQLite,
        // no confiar únicamente en el rol del token.
        req.usuario = usuario;

        next();

    } catch (error) {
        if (
            error.name === "TokenExpiredError" ||
            error.name === "JsonWebTokenError" ||
            error.name === "NotBeforeError"
        ) {
            return res.status(401).json({
                ok: false,
                mensaje: "Token inválido o vencido."
            });
        }

        console.error(
            "Error de autenticación:",
            error.message
        );

        return res.status(500).json({
            ok: false,
            mensaje: "Error interno de autenticación."
        });
    }
}

function permitirRoles(...rolesPermitidos) {
    return (req, res, next) => {
        if (!req.usuario) {
            return res.status(401).json({
                ok: false,
                mensaje: "Debes iniciar sesión."
            });
        }

        if (!rolesPermitidos.includes(req.usuario.rol)) {
            return res.status(403).json({
                ok: false,
                mensaje:
                    "No tienes permisos para realizar esta operación."
            });
        }

        next();
    };
}

module.exports = {
    autenticarToken,
    permitirRoles
};
