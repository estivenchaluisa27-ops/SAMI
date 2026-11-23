// Verificación del módulo de alcance sísmico (IPE Allen et al. 2012) y de la
// física hipocentral de ondas. Ejecutar: node scratch-alcance.mjs
import { intensidadMMI, radioParaMMI, radiosDeAlcance, mmiEnUsuario, anillosAlcanceGeoJSON } from "./.tmp-scratch/alcance.mjs";
import { radioFrenteP, radioFrenteS, estadoOnda, anillosGeoJSON } from "./.tmp-scratch/waves.mjs";

const AHORA = Date.now();
const usuario = { lng: -78.5, lat: -1.5 };
let fallos = 0;
const check = (nombre, ok, extra = "") => {
    console.log((ok ? "OK   " : "FALLO") + " | " + nombre + (extra ? " | " + extra : ""));
    if (!ok) fallos++;
};

const evento = (o) => ({
    id: "t", mag: 7, lng: -78.5, lat: -1.5, profundidad: 10,
    tiempo: AHORA - 60000, ...o
});

// ---------- 1. Sanidad del IPE ----------
const mmiEpi = intensidadMMI(7, Math.hypot(0, 10));
check("MMI(7, Rh=10) ≈ 8.03", Math.abs(mmiEpi - 8.034) < 0.1, mmiEpi.toFixed(3));

let monoR = true, monoM = true;
for (let r = 1; r < 3000; r += 37) {
    if (intensidadMMI(7, r + 37) >= intensidadMMI(7, r)) monoR = false;
}
for (let m = 5; m < 7.9; m += 0.3) {
    if (intensidadMMI(m + 0.3, 100) <= intensidadMMI(m, 100)) monoM = false;
}
check("monótona decreciente con R", monoR);
check("monótona creciente con M", monoM);
check("M > 7.9 saturada", intensidadMMI(8.5, 100) === intensidadMMI(7.9, 100));

// ---------- 2. Inversión de radios isosistas (round-trip) ----------
let maxErr = 0;
for (const mmi of [7, 6, 5, 4, 2]) {
    const r = radioParaMMI(7, mmi, 10);
    if (!r) { maxErr = Infinity; continue; }
    maxErr = Math.max(maxErr, Math.abs(intensidadMMI(7, r.radioHipoKm) - mmi));
}
check("round-trip |MMI(radio) − umbral| < 0.01", maxErr < 0.01, "err máx " + maxErr.toFixed(5));

const zonas10 = radiosDeAlcance(evento({ profundidad: 10 }));
const zonas100 = radiosDeAlcance(evento({ profundidad: 100 }));
check("5 zonas para M7/h10", zonas10.length === 5, zonas10.map(z => z.etiqueta + ":" + z.radioEpiKm.toFixed(1)).join(" "));
// Comparar por umbral MMI: a más profundidad algunas zonas no alcanzan la
// superficie y desaparecen de la lista (no comparar por índice).
check("más profundo → radios epicentrales menores",
    zonas100.every(z => {
        const sup = zonas10.find(s => s.mmi === z.mmi);
        return sup && z.radioEpiKm < sup.radioEpiKm;
    }), "zonas h100: " + zonas100.map(z => z.etiqueta).join(","));

const zonasProfundo = radiosDeAlcance(evento({ profundidad: 600 }));
check("M7/h600 → zona VII ausente", !zonasProfundo.some(z => z.mmi === 7),
    zonasProfundo.map(z => z.etiqueta).join(","));
check("M3.5 → sin zonas (bajo rango calibrado)", radiosDeAlcance(evento({ mag: 3.5 })).length === 0);

// ---------- 3. Física hipocentral de frentes ----------
const profundo = evento({ profundidad: 100, tiempo: AHORA - 10000 }); // v_S·t = 35 < 100
check("radio superficial S = 0 antes de emerger", radioFrenteS(profundo, AHORA) === 0);
const rp = radioFrenteP(evento({ profundidad: 100, tiempo: AHORA - 20000 }), AHORA); // v_P·t = 130
check("radio P = √(130² − 100²) ≈ 83.07", Math.abs(rp - Math.sqrt(130 * 130 - 100 * 100)) < 0.01, rp.toFixed(2));
check("sin anillos en pre-emergencia", anillosGeoJSON([profundo], usuario, AHORA).features.length === 0);

// ---------- 4. ETA con signo correcto ----------
const lejano = evento({ lng: -74.5, lat: -1.5, tiempo: AHORA }); // ~445 km, S tarda ~127 s
const estAntes = estadoOnda(lejano, usuario, AHORA + 10000);
const estDespues = estadoOnda(lejano, usuario, AHORA + 300000);
check("ETA positiva antes de llegar", estAntes.etaUsuarioS > 0, estAntes.etaUsuarioS.toFixed(1) + " s");
check("ETA negativa después de pasar", estDespues.etaUsuarioS < 0, estDespues.etaUsuarioS.toFixed(1) + " s");
check("ETA hipocentral (no epicentral)",
    Math.abs(estAntes.etaUsuarioS - (estAntes.distHipoKm / 3.5 - 10)) < 0.001);

// ---------- 5. GeoJSON de alcance ----------
const demo = evento({ id: "demo", demo: true, lng: -76.5, tiempo: AHORA - 5000 });
const fcDemo = anillosAlcanceGeoJSON([demo], usuario, AHORA);
check("demo genera zonas", fcDemo.features.length === 5, fcDemo.features.length + " zonas");
check("properties numéricas (mmi, demo)", fcDemo.features.every(f =>
    typeof f.properties.mmi === "number" && f.properties.demo === 1));
check("mmi dentro de umbrales", fcDemo.features.every(f => [7, 6, 5, 4, 2].includes(f.properties.mmi)));

const viejo = evento({ tiempo: AHORA - 2 * 3600 * 1000 });
check("sismo real > 1 h excluido", anillosAlcanceGeoJSON([viejo], usuario, AHORA).features.length === 0);
check("microsismo M3.9 excluido", anillosAlcanceGeoJSON([evento({ mag: 3.9 })], usuario, AHORA).features.length === 0);
check("sin usuario → sin zonas", anillosAlcanceGeoJSON([demo], null, AHORA).features.length === 0);

const mmiU = mmiEnUsuario(demo, usuario);
check("MMI en usuario coherente con distancia", mmiU > 2 && mmiU < 8, mmiU.toFixed(2));

console.log(fallos === 0 ? "\nTODAS LAS PRUEBAS PASARON" : "\n" + fallos + " PRUEBAS FALLARON");
process.exit(fallos === 0 ? 0 : 1);