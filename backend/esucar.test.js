const { test } = require("node:test");
const assert = require("node:assert/strict");

const BASE_URL = "http://127.0.0.1:3000";

test("ESUCAR - API responde correctamente", async () => {
    const respuesta = await fetch(`${BASE_URL}/api/salud`);

    assert.equal(respuesta.status, 200);

    const datos = await respuesta.json();

    assert.equal(datos.ok, true);
    assert.equal(datos.baseDatos, "SQLite conectado");
});

test("ESUCAR - bloquea entregables sin JWT", async () => {
    const respuesta = await fetch(`${BASE_URL}/api/entregables`);

    assert.equal(respuesta.status, 401);

    const datos = await respuesta.json();

    assert.equal(datos.ok, false);
});

test("ESUCAR - rechaza token JWT invalido", async () => {
    const respuesta = await fetch(`${BASE_URL}/api/entregables`, {
        headers: {
            Authorization: "Bearer token-invalido"
        }
    });

    assert.equal(respuesta.status, 401);
});
