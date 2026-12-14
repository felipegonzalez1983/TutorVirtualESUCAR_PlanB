const { test } = require("node:test");
const assert = require("node:assert/strict");

const BASE_URL = "http://127.0.0.1:3000";

test("ESUCAR - estudiante autenticado tiene rol correcto", async () => {

    const clave = process.env.ESUCAR_TEST_PASSWORD;

    assert.ok(clave, "Falta la contrasena de prueba");

    const respuestaLogin = await fetch(
        `${BASE_URL}/api/auth/login`,
        {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                identificador: "ESUCAR-TEST-001",
                contrasena: clave
            })
        }
    );

    assert.equal(respuestaLogin.status, 200);

    const login = await respuestaLogin.json();

    assert.ok(login.token);

    const respuestaPerfil = await fetch(
        `${BASE_URL}/api/seguridad/mi-perfil`,
        {
            headers: {
                Authorization: `Bearer ${login.token}`
            }
        }
    );

    assert.equal(respuestaPerfil.status, 200);

    const perfil = await respuestaPerfil.json();

    assert.equal(perfil.ok, true);
    assert.equal(login.datos.rol, "estudiante");
});
