import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

import { obtenerSismos } from "../assets/js/sismos-source.js";
import { rolDelToken } from "../assets/js/session.js";

const raiz = join(dirname(fileURLToPath(import.meta.url)), "..");
const leer = archivo => readFileSync(join(raiz, archivo), "utf8");

test("RN-11: las vistas muestran el aviso preliminar y la referencia al IGEPN", () => {
    for (const archivo of ["mapa-backend.html", "mapa-movil.html", "noticias.html", "orion.html"]) {
        const html = leer(archivo);
        assert.match(html, /preliminar/i, archivo + " debe indicar que el dato es preliminar");
        assert.match(html, /IGEPN/, archivo + " debe citar al IGEPN");
    }
});

test("RN-12: el riesgo se rotula como orientativo y no como pronóstico", () => {
    for (const archivo of ["mapa-backend.html", "mapa-movil.html"]) {
        const html = leer(archivo);
        assert.match(html, /estimación orientativa/i);
        assert.match(html, /no es un pronóstico ni una probabilidad/i);
    }
});

test("RN-13: si fallan backend y USGS, la fuente no devuelve una lista vacía", async () => {
    const original = globalThis.fetch;
    globalThis.fetch = async () => {
        throw new Error("sin red");
    };

    try {
        await assert.rejects(() => obtenerSismos(), /sin red/);
    } finally {
        globalThis.fetch = original;
    }
});

test("RN-13: la vista conserva los datos y muestra el estado al fallar", () => {
    const main = leer("assets/js/main.js");
    assert.match(main, /Error al actualizar sismos\. Se reintentará automáticamente\./);

    const inicio = main.indexOf("async function cargarSismos");
    const fin = main.indexOf("async function arrancarCarga");
    const bloque = main.slice(inicio, fin);
    const captura = bloque.slice(bloque.indexOf("} catch (error)"));

    assert.doesNotMatch(captura, /sismosActuales\s*=\s*\[\]/);
    assert.doesNotMatch(captura, /features\s*:\s*\[\]/);
});

test("RN-19: el mapa exige una sesión vigente antes de arrancar", () => {
    const main = leer("assets/js/main.js");

    assert.match(main, /tokenVigente\(tokenSesion\)/);
    assert.match(main, /limpiarSesion\(/);
});

test("el mapa pinta un fondo de universo estático bajo el globo, sin animaciones", () => {
    const html = leer("mapa-backend.html");
    assert.match(html, /url\("assets\/fondo-universo\.jpg"\)/);
    assert.match(html, /ESO\/S\. Brunier/);

    const inicio = html.indexOf("#globo {");
    const bloqueGlobo = html.slice(inicio, html.indexOf("}", inicio));
    assert.match(bloqueGlobo, /background-image/);
    assert.doesNotMatch(bloqueGlobo, /animation|transition|filter/);

    const fondo = readFileSync(join(raiz, "assets/fondo-universo.jpg"));
    assert.equal(fondo[0], 0xff);
    assert.equal(fondo[1], 0xd8);
    assert.equal(fondo[2], 0xff);
    assert.ok(fondo.length > 100 * 1024, "la fotografía del cielo debe tener resolución suficiente");

    const mapa = leer("assets/js/mapa.js");
    assert.match(mapa, /id: "fondo", type: "background", paint: \{ "background-color": "rgba\(0, 0, 0, 0\)" \}/);
});

test("el panel administrativo solo se enlaza para ADMINISTRADOR", () => {
    const mapa = leer("mapa-backend.html");
    assert.match(mapa, /id="btn-admin"[^>]*href="admin\.html"/);

    const navbarCss = leer("assets/css/navbar.css");
    assert.match(navbarCss, /#btn-admin\.visible/);

    const navbar = leer("assets/js/navbar.js");
    assert.match(navbar, /rol === "ADMINISTRADOR"/);
    assert.match(navbar, /puedeVerAdmin/);
    assert.match(navbar, /btn-admin/);

    const main = leer("assets/js/main.js");
    assert.match(main, /iniciarNavbar\(\{ pagina: "mapa" \}\)/);

    const admin = leer("admin.html");
    assert.match(admin, /exigirAdmin/);
    assert.match(admin, /Volver al mapa 3D/);
    assert.match(admin, /href="mapa-backend\.html"/);
    assert.match(admin, /URL_API_FAMILIA/);
    assert.match(admin, /URL_API_ALERTAS/);
});

test("el guard del panel exige sesión vigente y rol ADMINISTRADOR", () => {
    const guard = leer("assets/js/guard.js");
    assert.match(guard, /tokenVigente/);
    assert.match(guard, /rolDelToken\(token\) !== "ADMINISTRADOR"/);
    assert.match(guard, /mapa-backend\.html/);
});

test("el rol del panel se lee del claim firmado del JWT", () => {
    const payload = Buffer.from(
        JSON.stringify({ rol: "ADMINISTRADOR", exp: 9999999999 })
    ).toString("base64url");
    assert.equal(rolDelToken("x." + payload + ".y"), "ADMINISTRADOR");
    assert.equal(rolDelToken("no-es-jwt"), null);
});
