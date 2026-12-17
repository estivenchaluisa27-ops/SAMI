import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

import {
    EVENTO_ROTACION,
    decidirRotacion,
    debeRotar,
    siguienteLongitud
} from "../assets/js/rotacion.js";
import { VELOCIDAD_GIRO, ZOOM_PARAR_GIRO } from "../assets/js/config.js";

const raiz = join(dirname(fileURLToPath(import.meta.url)), "..");
const leer = archivo => readFileSync(join(raiz, archivo), "utf8");

test("la rotación usa 3 grados por segundo, solo corre con zoom menor que 4 y no depende de prefers-reduced-motion", () => {
    assert.equal(VELOCIDAD_GIRO, 3);
    assert.equal(ZOOM_PARAR_GIRO, 4);

    assert.equal(debeRotar({ activa: true, zoom: 1.4 }), true);
    assert.equal(debeRotar({ activa: true, zoom: 3.99 }), true);
    assert.equal(debeRotar({ activa: true, zoom: 4 }), false);
    assert.equal(debeRotar({ activa: true, zoom: 6 }), false);
    assert.equal(debeRotar({ activa: false, zoom: 1.4 }), false);
    assert.equal(debeRotar({ activa: true, zoom: 1.4, reducido: true }), true,
        "el giro del globo no se desactiva por reducción de movimiento");
});

test("recargar reanuda la rotación y la interacción o el movimiento de cámara la detienen", () => {
    let activa = decidirRotacion(true, EVENTO_ROTACION.RECARGAR);
    assert.equal(activa, true);

    activa = decidirRotacion(activa, EVENTO_ROTACION.INTERACCION);
    assert.equal(activa, false);
    assert.equal(decidirRotacion(activa, EVENTO_ROTACION.INTERACCION), false);
    assert.equal(decidirRotacion(activa, EVENTO_ROTACION.MOVER_CAMARA), false);

    activa = decidirRotacion(activa, EVENTO_ROTACION.RECARGAR);
    assert.equal(activa, true);
    activa = decidirRotacion(activa, EVENTO_ROTACION.MOVER_CAMARA);
    assert.equal(activa, false);
    assert.equal(decidirRotacion(activa, EVENTO_ROTACION.RECARGAR), true);

    // La rotación ya no depende del ámbito del mapa.
    assert.equal("ELEGIR_MUNDO" in EVENTO_ROTACION, false);
    assert.equal("ELEGIR_ECUADOR" in EVENTO_ROTACION, false);
});

test("la siguiente longitud avanza a grados por segundo y envuelve en -180..180", () => {
    assert.ok(Math.abs(siguienteLongitud(-78.5, 1, 3) - (-81.5)) < 1e-12);
    assert.ok(Math.abs(siguienteLongitud(-78.5, 2, 3) - (-84.5)) < 1e-12);
    assert.ok(Math.abs(siguienteLongitud(-179, 1, 3) - 178) < 1e-12);
    assert.ok(Math.abs(siguienteLongitud(179, 1, 3) - 176) < 1e-12);
    assert.equal(siguienteLongitud(-78.5, 0, 3), -78.5);
    assert.equal(siguienteLongitud(undefined, 1, 3), siguienteLongitud(0, 1, 3));
});

test("la rotación es independiente de FPS: mismo tiempo total, misma longitud", () => {
    const inicio = -78.5;
    const fps = [30, 60, 144, 240];

    const resultados = fps.map(photogramasPorSegundo => {
        let longitud = inicio;
        const paso = 1 / photogramasPorSegundo;
        for (let i = 0; i < photogramasPorSegundo; i++) {
            longitud = siguienteLongitud(longitud, paso, VELOCIDAD_GIRO);
        }
        return longitud;
    });

    for (const resultado of resultados) {
        assert.ok(Math.abs(resultado - (inicio - 3)) < 1e-9,
            "Tras 1 s a 3 grados/s debe avanzar -3 grados sin importar FPS");
        assert.ok(Math.abs(resultado - resultados[0]) < 1e-9);
    }
});

test("el globo gira al abrir: el mapa inicia la rotación activa y la detiene con interacción o zoom", () => {
    const mapa = leer("assets/js/mapa.js");
    assert.match(mapa, /let rotacionActiva = decidirRotacion\(true, EVENTO_ROTACION\.RECARGAR\);/);
    assert.match(mapa, /debeRotar\(\{ activa: rotacionActiva, zoom: mapa\.getZoom\(\) \}\)/);
    assert.doesNotMatch(mapa, /debeRotar\([^)]*reducido/, "prefers-reduced-motion no debe detener el giro");
    assert.match(mapa, /siguienteLongitud\(c\.lng, dt, VELOCIDAD_GIRO\)/);
    assert.doesNotMatch(mapa, /Math\.min\(0\.1/);
    for (const evento of ["mousedown", "touchstart", "touchmove", "wheel", "dragstart", "click"]) {
        assert.match(mapa, new RegExp(`mapa\\.on\\("${evento}"`), "debe detener el giro en " + evento);
    }
    assert.match(mapa, /mapa\.on\("zoomstart"/);
    assert.match(mapa, /detenerPorInteraccion/);
});

test("el mapa no mueve la cámara por ámbito ni lee su estado", () => {
    const mapa = leer("assets/js/mapa.js");
    const main = leer("assets/js/main.js");

    assert.doesNotMatch(mapa, /fitBounds|encuadrarAmbito|ENCUADRE_ECUADOR|ELEGIR_ECUADOR|ELEGIR_MUNDO/);
    assert.doesNotMatch(mapa, /ambito\.js|leerAmbito|guardarAmbito|ambitoActual/);

    const inicioMotor = main.indexOf("motorListo() {");
    const finMotor = main.indexOf("},", inicioMotor);
    const bloqueMotor = main.slice(inicioMotor, finMotor);
    assert.doesNotMatch(bloqueMotor, /fitBounds|easeTo|encuadrarAmbito|ambitoActual/);

    assert.doesNotMatch(main, /encuadrarAmbito|leerAmbito|guardarAmbito|ambitoActual|cambiarAmbito|configurarSelectorAmbito/);
    assert.match(main, /obtenerSismos\(\{ ambito: "mundo" \}\)/);
});
