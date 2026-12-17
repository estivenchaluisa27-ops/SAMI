import test from "node:test";
import assert from "node:assert/strict";

import { obtenerSismos } from "../assets/js/sismos-source.js";

function respuestaJson(datos, ok = true, status = 200) {
    return {
        ok,
        status,
        json: async () => datos
    };
}

function sismoBackend(id, lugar, lat, lng, mag = 4.2) {
    return { id, lugar, lat, lng, mag, profundidad: 10, tiempo: 1_765_800_000_000 };
}

async function conFetch(falso, fn) {
    const original = globalThis.fetch;
    globalThis.fetch = falso;
    try {
        return await fn();
    } finally {
        globalThis.fetch = original;
    }
}

test("la petición al backend envía ambito y limite", async () => {
    let urlLlamada = null;

    await conFetch(async url => {
        urlLlamada = String(url);
        return respuestaJson({ sismos: [] });
    }, async () => {
        await obtenerSismos({ ambito: "mundo", limite: 5 });
    });

    const url = new URL(urlLlamada);
    assert.equal(url.pathname, "/api/sismos");
    assert.equal(url.searchParams.get("ambito"), "mundo");
    assert.equal(url.searchParams.get("limite"), "5");
});

test("el frontend no refiltra la lista que devuelve el backend y recalcula la clase faltante", async () => {
    const llamadas = [];

    await conFetch(async url => {
        llamadas.push(String(url));
        return respuestaJson({
            sismos: [
                sismoBackend("ec-1", "Atacames, Ecuador", 0.87, -79.85, 6.1),
                sismoBackend("jp-1", "Tokio, Japón", 35.6, 139.7, 3.2)
            ]
        });
    }, async () => {
        const resultado = await obtenerSismos({ ambito: "ecuador" });

        assert.equal(resultado.fuente, "nuestro servidor (MS1)");
        assert.equal(resultado.ambito, "ecuador");
        assert.deepEqual(resultado.sismos.map(s => s.id), ["ec-1", "jp-1"]);
        assert.equal(resultado.sismos[0].clase, "rojo");
        assert.equal(resultado.sismos[1].clase, "verde");
    });

    assert.match(llamadas[0], /ambito=ecuador/);
});

test("si el backend falla en Ecuador no se usa USGS directo ni se filtra en el navegador", async () => {
    const llamadas = [];

    await conFetch(async url => {
        llamadas.push(String(url));
        if (String(url).includes("/api/sismos")) throw new Error("backend caído");
        return respuestaJson({ features: [] });
    }, async () => {
        await assert.rejects(
            () => obtenerSismos({ ambito: "ecuador" }),
            /No se pudo consultar el ámbito Ecuador en el servidor/
        );
    });

    assert.equal(llamadas.length, 1);
    assert.match(llamadas[0], /\/api\/sismos\?ambito=ecuador/);
});

test("si el backend falla en Mundo, el respaldo USGS devuelve todos los eventos", async () => {
    const llamadas = [];

    const features = [
        {
            id: "us-ec",
            properties: { mag: 4.8, place: "Cerca de Esmeraldas, Ecuador", time: 1_765_800_000_000 },
            geometry: { coordinates: [-79.6, 0.9, 12] }
        },
        {
            id: "us-jp",
            properties: { mag: 5.1, place: "Honshu, Japón", time: 1_765_700_000_000 },
            geometry: { coordinates: [140.2, 36.1, 30] }
        },
        {
            id: "us-nulo",
            properties: { mag: null, place: "Sin magnitud", time: 1_765_700_000_000 },
            geometry: { coordinates: [-80.2, -1.2, 9] }
        }
    ];

    await conFetch(async url => {
        const texto = String(url);
        llamadas.push(texto);
        if (texto.includes("/api/sismos")) throw new Error("backend caído");
        return respuestaJson({ features });
    }, async () => {
        const resultado = await obtenerSismos({ ambito: "mundo" });

        assert.equal(resultado.fuente, "USGS directo");
        assert.equal(resultado.ambito, "mundo");
        assert.deepEqual(resultado.sismos.map(s => s.id), ["us-ec", "us-jp"]);
        assert.equal(resultado.sismos[0].clase, "naranja");
    });

    assert.equal(llamadas.length, 2);
    assert.match(llamadas[1], /earthquake\.usgs\.gov/);
});

test("sin ámbito explícito se consulta Mundo y no se lee el ámbito de Noticias", async () => {
    let urlLlamada = null;
    const previo = globalThis.localStorage;
    const datos = new Map([["sami.noticias.ambito", "ecuador"]]);
    globalThis.localStorage = {
        getItem: clave => (datos.has(clave) ? datos.get(clave) : null),
        setItem: (clave, valor) => datos.set(clave, String(valor))
    };

    try {
        await conFetch(async url => {
            urlLlamada = String(url);
            return respuestaJson({ sismos: [] });
        }, async () => {
            await obtenerSismos();
        });
    } finally {
        if (previo === undefined) delete globalThis.localStorage;
        else globalThis.localStorage = previo;
    }

    const url = new URL(urlLlamada);
    assert.equal(url.searchParams.get("ambito"), "mundo");
    assert.equal(url.searchParams.has("limite"), false);
});

test("Noticias filtra por ámbito: Ecuador recibe solo sismos de Ecuador y Mundo todos", async () => {
    const llamadas = [];

    await conFetch(async url => {
        const texto = String(url);
        llamadas.push(texto);
        const ambito = new URL(texto).searchParams.get("ambito");
        const sismos = ambito === "ecuador"
            ? [sismoBackend("ec-1", "Atacames, Ecuador", 0.87, -79.85)]
            : [
                sismoBackend("ec-1", "Atacames, Ecuador", 0.87, -79.85),
                sismoBackend("us-1", "Texas", 31.0, -99.0)
            ];
        return respuestaJson({ sismos });
    }, async () => {
        const inicial = await obtenerSismos({ ambito: "ecuador" });
        const cambiado = await obtenerSismos({ ambito: "mundo" });

        assert.deepEqual(inicial.sismos.map(s => s.id), ["ec-1"]);
        assert.deepEqual(cambiado.sismos.map(s => s.id), ["ec-1", "us-1"]);
        assert.equal(inicial.fuente, cambiado.fuente);
    });

    assert.match(llamadas[0], /\/api\/sismos\?ambito=ecuador/);
    assert.match(llamadas[1], /\/api\/sismos\?ambito=mundo/);
});
