const { test } = require("node:test");
const assert = require("node:assert/strict");

const BASE_URL = "http://127.0.0.1:3000";

test("ESUCAR - login y consulta con JWT valido", async () => {

    const clave = process.env.ESUCAR_TEST_PASSWORD;

    assert.ok(
        clave,
        "Configura ESUCAR_TEST_PASSWORD antes de ejecutar"
    );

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

    assert.equal(login.ok, true);
    assert.ok(login.token);
    assert.equal(login.datos.rol, "estudiante");

    const respuestaEntregables = await fetch(
        `${BASE_URL}/api/entregables`,
        {
            headers: {
                Authorization: `Bearer ${login.token}`
            }
        }
    );

    assert.equal(respuestaEntregables.status, 200);

    const resultado = await respuestaEntregables.json();

    assert.equal(resultado.ok, true);
    assert.ok(Array.isArray(resultado.datos));

    const marcoTeorico = resultado.datos.find(
        entregable => entregable.id === 2
    );

    assert.ok(
        marcoTeorico,
        "No se encontro Marco Teorico ESUCAR"
    );

    assert.equal(
        marcoTeorico.titulo,
        "Marco Teorico ESUCAR"
    );

    assert.equal(
        marcoTeorico.usuario_id,
        login.datos.id
    );
});
