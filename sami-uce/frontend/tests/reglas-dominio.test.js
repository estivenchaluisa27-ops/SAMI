import test from "node:test";
import assert from "node:assert/strict";

import { UNA_HORA, UN_DIA, COLOR, COLOR_MMI } from "../assets/js/config.js";
import { clasePorMagnitud, bucketAntiguedad, riesgoReplicas } from "../assets/js/semaphore.js";
import { radioFrenteP, radioFrenteS } from "../assets/js/waves.js";
import { radiosDeAlcance } from "../assets/js/alcance.js";
import { formatoHora } from "../assets/js/paneles.js";
import { tokenVigente } from "../assets/js/session.js";
import { expRadio } from "../assets/js/mapa.js";

const AHORA = 1_800_000_000_000;

test("RN-07: el instante se muestra en hora de Ecuador", () => {
    const texto = formatoHora(Date.parse("2026-11-30T12:00:00Z"));

    assert.match(texto, /30/);
    assert.match(texto, /07:00/);
});

test("RN-08: la clase se deriva de la magnitud en los límites", () => {
    assert.equal(clasePorMagnitud(6.0), "rojo");
    assert.equal(clasePorMagnitud(7.5), "rojo");
    assert.equal(clasePorMagnitud(5.9), "naranja");
    assert.equal(clasePorMagnitud(4.0), "naranja");
    assert.equal(clasePorMagnitud(3.9), "verde");
});

test("RN-10: el riesgo de réplicas respeta magnitud y tiempo", () => {
    assert.equal(riesgoReplicas(6.0, AHORA - 72 * UNA_HORA, AHORA), "alto");
    assert.equal(riesgoReplicas(6.0, AHORA - 72 * UNA_HORA - 1, AHORA), "medio");
    assert.equal(riesgoReplicas(5.0, AHORA - 48 * UNA_HORA, AHORA), "medio");
    assert.equal(riesgoReplicas(5.0, AHORA - 48 * UNA_HORA - 1, AHORA), "bajo");
    assert.equal(riesgoReplicas(4.9, AHORA, AHORA), "bajo");
});

test("RN-12: el riesgo solo se expresa con categorías cualitativas", () => {
    const etiquetas = new Set();

    for (const magnitud of [4, 4.9, 5, 5.9, 6, 7.5]) {
        for (const horas of [0, 24, 48, 72, 100]) {
            etiquetas.add(riesgoReplicas(magnitud, AHORA - horas * UNA_HORA, AHORA));
        }
    }

    assert.deepEqual([...etiquetas].sort(), ["alto", "bajo", "medio"]);
});

test("RN-20: el radio de la onda depende del tiempo y no de la magnitud", () => {
    const evento = { tiempo: AHORA - 60_000, profundidad: 10, lng: -78.5, lat: -0.2 };

    const radioP4 = radioFrenteP({ ...evento, mag: 4.0 }, AHORA);
    const radioP7 = radioFrenteP({ ...evento, mag: 7.0 }, AHORA);

    assert.equal(radioP4, radioP7);
    assert.ok(radioFrenteP(evento, AHORA + 10_000) > radioP4);
    assert.ok(radioFrenteS(evento, AHORA) < radioP4);
});

test("RN-20: el punto refuerza la magnitud y las zonas MMI usan su escala", () => {
    const expresion = JSON.stringify(expRadio(1, 0));

    assert.match(expresion, /"get","mag"/);
    assert.match(expresion, /\["zoom"\]/);
    assert.deepEqual(Object.keys(COLOR).sort(), ["naranja", "rojo", "verde"]);
    assert.deepEqual(Object.keys(COLOR_MMI).sort(), ["2", "4", "5", "6", "7"]);

    const zonas5 = radiosDeAlcance({ mag: 5.0, profundidad: 10 });
    const zonas6 = radiosDeAlcance({ mag: 6.0, profundidad: 10 });

    assert.ok(zonas5.length > 0);
    assert.ok(zonas6.length > 0);
    const zona5deM5 = zonas5.find(z => z.mmi === 5);
    const zona5deM6 = zonas6.find(z => z.mmi === 5);

    assert.ok(zona5deM5 && zona5deM6);
    assert.ok(zona5deM6.radioEpiKm > zona5deM5.radioEpiKm,
            "Para la misma intensidad, mayor magnitud alcanza más lejos");
    assert.ok(zonas6.every(zona => ["VII", "VI", "V", "IV", "II"].includes(zona.etiqueta)));
});

test("RN-21: la antigüedad usa los cortes de 1 h y 24 h", () => {
    assert.equal(bucketAntiguedad(AHORA - UNA_HORA, AHORA), 0);
    assert.equal(bucketAntiguedad(AHORA - UNA_HORA - 1, AHORA), 1);
    assert.equal(bucketAntiguedad(AHORA - UN_DIA, AHORA), 1);
    assert.equal(bucketAntiguedad(AHORA - UN_DIA - 1, AHORA), 2);
});

test("RN-19: sin token vigente no se abre el mapa", () => {
    assert.equal(tokenVigente(null), false);
    assert.equal(tokenVigente(""), false);
    assert.equal(tokenVigente("no-es-un-jwt"), false);

    const expirado = tokenFalso({ exp: Math.floor(Date.now() / 1000) - 60 });
    const vigente = tokenFalso({ exp: Math.floor(Date.now() / 1000) + 60 });

    assert.equal(tokenVigente(expirado), false);
    assert.equal(tokenVigente(vigente), true);
});

function tokenFalso(claims) {
    return "x." + Buffer.from(JSON.stringify(claims)).toString("base64url") + ".y";
}
