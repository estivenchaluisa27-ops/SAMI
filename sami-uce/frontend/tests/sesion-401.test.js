import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

import {
    CLAVE_AVISO_SESION,
    MENSAJE_SESION_EXPIRADA,
    limpiarSesion,
    manejarNoAutorizado
} from "../assets/js/session.js";
import { obtenerSismos } from "../assets/js/sismos-source.js";

const raiz = join(dirname(fileURLToPath(import.meta.url)), "..");

function crearAlmacen() {
    const datos = new Map();
    return {
        datos,
        getItem: clave => (datos.has(clave) ? datos.get(clave) : null),
        setItem: (clave, valor) => datos.set(clave, String(valor)),
        removeItem: clave => datos.delete(clave)
    };
}

function prepararNavegador(pathname = "/mapa-backend.html") {
    const local = crearAlmacen();
    const sesion = crearAlmacen();
    const location = { pathname, href: pathname };
    globalThis.localStorage = local;
    globalThis.sessionStorage = sesion;
    globalThis.window = { location };
    return { local, sesion, location };
}

test("un 401 limpia la sesión y redirige al login con el aviso", () => {
    const { local, sesion, location } = prepararNavegador();
    local.setItem("sami_jwt", "token-viejo");
    local.setItem("sami_usuario", '{"nombre":"Ana"}');

    assert.equal(manejarNoAutorizado({ status: 401 }), true);

    assert.equal(local.getItem("sami_jwt"), null);
    assert.equal(local.getItem("sami_usuario"), null);
    assert.equal(sesion.getItem(CLAVE_AVISO_SESION), MENSAJE_SESION_EXPIRADA);
    assert.equal(MENSAJE_SESION_EXPIRADA, "Tu sesión expiró. Inicia sesión de nuevo.");
    assert.equal(location.href, "auth.html");
});

test("un 403 no cierra la sesión ni redirige", () => {
    const { local, location } = prepararNavegador();
    local.setItem("sami_jwt", "token-vigente");

    assert.equal(manejarNoAutorizado({ status: 403 }), false);

    assert.equal(local.getItem("sami_jwt"), "token-vigente");
    assert.equal(location.href, "/mapa-backend.html");
});

test("la fuente de sismos propaga el 401 y no intenta el respaldo USGS", async () => {
    const { local, sesion, location } = prepararNavegador();
    local.setItem("sami_jwt", "token-viejo");

    const fetchOriginal = globalThis.fetch;
    let llamadas = 0;
    globalThis.fetch = async () => {
        llamadas++;
        return { status: 401, ok: false };
    };

    try {
        await assert.rejects(() => obtenerSismos({ ambito: "mundo" }), /sesión vencida/);
    } finally {
        globalThis.fetch = fetchOriginal;
    }

    assert.equal(llamadas, 1);
    assert.equal(local.getItem("sami_jwt"), null);
    assert.equal(sesion.getItem(CLAVE_AVISO_SESION), MENSAJE_SESION_EXPIRADA);
    assert.equal(location.href, "auth.html");
});

test("limpiar la sesión sin mensaje no deja avisos viejos en el login", () => {
    const { sesion } = prepararNavegador();
    sesion.setItem(CLAVE_AVISO_SESION, MENSAJE_SESION_EXPIRADA);

    limpiarSesion();

    assert.equal(sesion.getItem(CLAVE_AVISO_SESION), null);
});

test("auth.html muestra el aviso de sesión expirada una sola vez", () => {
    const html = readFileSync(join(raiz, "auth.html"), "utf8");
    assert.match(html, /sami_aviso_sesion/);
    assert.match(html, /mostrarMensaje\(avisoSesion, "error"\)/);
});
