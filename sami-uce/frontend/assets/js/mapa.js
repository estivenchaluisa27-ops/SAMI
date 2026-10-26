// =====================================================
// MAPA: estilo, capas, interacción y giro automático
// =====================================================
import {
    COLOR, ZOOM_MAXIMO, ZOOM_MAX_NOMBRES, VELOCIDAD_GIRO, ZOOM_PARAR_GIRO,
    OPACIDAD_RECIENTE, OPACIDAD_DIA, OPACIDAD_PASADO,
    OPACIDAD_STROKE_RECIENTE, OPACIDAD_STROKE_DIA, OPACIDAD_STROKE_PASADO,
    OPACIDAD_HALO_RECIENTE, OPACIDAD_HALO_DIA, OPACIDAD_HALO_PASADO
} from "./config.js";
import { fijarManual } from "./usuario.js";

const vacioFC = () => ({ type: "FeatureCollection", features: [] });

const esMovil = () => window.matchMedia("(max-width: 700px), (max-height: 520px)").matches;
const esTactil = () => window.matchMedia("(pointer: coarse)").matches;

export function expRadio(m, extra) {
    const r = (a, b, c) => [
        "interpolate", ["linear"], ["get", "mag"],
        0, a * m + extra,
        4, b * m + extra,
        7, c * m + extra
    ];
    return [
        "interpolate", ["linear"], ["zoom"],
        0, r(2, 3.5, 7),
        6, r(4, 6.5, 12),
        12, r(8, 12, 22),
        16, r(12, 20, 34)
    ];
}

const ORDEN_CAPA = [
    "+",
    ["match", ["get", "clase"], "rojo", 20, "naranja", 10, 0],
    ["get", "mag"]
];

const COLOR_POR_CLASE = ["match", ["get", "clase"], "rojo", COLOR.rojo, "naranja", COLOR.naranja, COLOR.verde];

// (M3) Transparencia por antigüedad: 'antiguedad' es 0 (≤1h), 1 (≤24h), 2 (>24h)
const OPACIDAD_POR_EDAD = ["step", ["get", "antiguedad"], OPACIDAD_RECIENTE, 1, OPACIDAD_DIA, 2, OPACIDAD_PASADO];
const OPACIDAD_STROKE_EDAD = ["step", ["get", "antiguedad"], OPACIDAD_STROKE_RECIENTE, 1, OPACIDAD_STROKE_DIA, 2, OPACIDAD_STROKE_PASADO];
const OPACIDAD_HALO_EDAD = ["step", ["get", "antiguedad"], OPACIDAD_HALO_RECIENTE, 1, OPACIDAD_HALO_DIA, 2, OPACIDAD_HALO_PASADO];

const ESTILO = {
    version: 8,
    projection: { type: "globe" },
    sky: {
        "sky-color": "#0b1e3a",
        "horizon-color": "#2a5a9c",
        "fog-color": "#0b1e3a",
        "sky-horizon-blend": 0.6
    },
    sources: {
        sat: {
            type: "raster",
            tiles: ["https://services.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"],
            tileSize: 256,
            maxzoom: ZOOM_MAXIMO
        },
        ref: {
            type: "raster",
            tiles: ["https://services.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}"],
            tileSize: 256,
            maxzoom: ZOOM_MAX_NOMBRES
        },
        sismos: { type: "geojson", data: vacioFC() },
        sel: { type: "geojson", data: vacioFC() },
        ondas: { type: "geojson", data: vacioFC() }
    },
    layers: [
        { id: "fondo", type: "background", paint: { "background-color": "#02060f" } },
        { id: "sat", type: "raster", source: "sat", paint: { "raster-fade-duration": 150 } },
        { id: "ref", type: "raster", source: "ref", paint: { "raster-fade-duration": 150, "raster-opacity": 0.95 } },
        {
            // (M4) Frentes de onda: donut entre los radios P y S.
            // Onda real → línea blanca al 70%; onda demo → naranja (SIMULACIÓN,
            // siempre distinguible). Relleno sutil para percibir la banda.
            id: "ondas-relleno", type: "fill", source: "ondas",
            paint: {
                // Las etiquetas de "match" deben ser números o cadenas (no booleanos):
                // properties.demo viaja como 1 (simulación) / 0 (real).
                "fill-color": ["match", ["get", "demo"], 1, COLOR.naranja, "#ffffff"],
                "fill-opacity": ["match", ["get", "demo"], 1, 0.10, 0.05]
            }
        },
        {
            id: "ondas-linea", type: "line", source: "ondas",
            paint: {
                "line-color": ["match", ["get", "demo"], 1, COLOR.naranja, "#ffffff"],
                "line-width": 1.5,
                "line-opacity": ["match", ["get", "demo"], 1, 0.85, 0.70]
            }
        },
        {
            id: "sismos-halo", type: "circle", source: "sismos",
            layout: { "circle-sort-key": ORDEN_CAPA },
            paint: {
                "circle-color": COLOR_POR_CLASE,
                "circle-opacity": OPACIDAD_HALO_EDAD,
                "circle-blur": 1.0,
                "circle-radius": expRadio(2.2, 0)
            }
        },
        {
            id: "sismos-punto", type: "circle", source: "sismos",
            layout: { "circle-sort-key": ORDEN_CAPA },
            paint: {
                "circle-color": COLOR_POR_CLASE,
                "circle-radius": expRadio(1, 0),
                "circle-stroke-color": "#ffffff",
                "circle-stroke-width": 1.5,
                "circle-opacity": OPACIDAD_POR_EDAD,
                "circle-stroke-opacity": OPACIDAD_STROKE_EDAD
            }
        },
        {
            id: "sel-anillo", type: "circle", source: "sel",
            paint: {
                "circle-color": "transparent",
                "circle-radius": expRadio(1, 8),
                "circle-stroke-color": "#ffffff",
                "circle-stroke-width": 2.5
            }
        }
    ]
};

// hooks: { motorListo(), cargarSismos(), mostrarDetalle(seleccionado), ocultarDetalle(), ocultarPanelMovil(),
//          ubicacionFijada(lngLat), ondaActualizada() }
export function iniciar(contenedorId, hooks) {
    const mapa = new maplibregl.Map({
        container: contenedorId,
        style: ESTILO,
        center: [-78.5, -1.5],
        zoom: window.matchMedia("(max-width: 700px)").matches ? 1.1 : 1.4,
        minZoom: 0.8,
        maxZoom: ZOOM_MAXIMO,
        attributionControl: false
    });

    mapa.touchZoomRotate.enableRotation();
    mapa.addControl(new maplibregl.NavigationControl({ showCompass: false }), "top-right");

    mapa.on("error", ev => console.warn("Aviso del mapa:", ev && ev.error ? ev.error.message : ev));

    let seleccionado = null;
    let girando = true;

    // (M4) Marcador del usuario (capa visual viva en mapa.js; usuario.js
    // solo persiste los datos). Elemento propio para poder animarlo.
    let marcadorUsuario = null;
    function crearMarcadorUsuario() {
        const el = document.createElement("div");
        el.className = "marcador-usuario";
        const nucleo = document.createElement("div");
        nucleo.className = "nucleo";
        el.appendChild(nucleo);
        return new maplibregl.Marker({ element: el }).setLngLat([0, 0]);
    }

    function setUsuario(coords) {
        if (!coords) return;
        if (!marcadorUsuario) {
            marcadorUsuario = crearMarcadorUsuario();
            marcadorUsuario.addTo(mapa);
        }
        marcadorUsuario.setLngLat([coords.lng, coords.lat]);
    }

    // Clase 'alerta' sobre el marcador: salto rápido + pulso constante
    // mientras la onda atraviesa la posición (ver CSS en el HTML).
    function setUsuarioAlerta(activa) {
        if (!marcadorUsuario) return;
        marcadorUsuario.getElement().classList.toggle("alerta", !!activa);
    }

    // (M4) Modo temporal: el próximo clic del mapa (que no caiga sobre un
    // sismo) fija la ubicación manual. Se activa/desactiva por funciones
    // exportadas (paneles.js alterna el estado del botón).
    let modoFijarClic = false;
    function activarModoFijarClic() {
        modoFijarClic = !modoFijarClic;
        mapa.getCanvas().style.cursor = modoFijarClic ? "crosshair" : "";
        return modoFijarClic;
    }

    function setOndas(fc) {
        const src = fuenteLista("ondas");
        if (src) src.setData(fc);
        // Aviso a main.js tras cada refresco de ondas (con los datos puestos).
        if (typeof hooks.ondaActualizada === "function") hooks.ondaActualizada(fc);
    }

    const panel = document.getElementById("panel");
    const hoja = document.getElementById("detalle");

    function margenesMapa() {
        if (!esMovil()) return { top: 0, bottom: 0, left: 0, right: 0 };
        return {
            top: panel.offsetHeight + 16,
            bottom: hoja.classList.contains("visible") ? hoja.offsetHeight + 16 : 0,
            left: 0,
            right: 0
        };
    }

    function detenerGiro() { girando = false; }
    function fuenteLista(id) { return mapa.getSource ? mapa.getSource(id) : null; }

    function masCercano(fs, punto) {
        let mejor = fs[0], mejorDist = Infinity;
        for (const f of fs) {
            const p = mapa.project(f.geometry.coordinates);
            const d = Math.hypot(p.x - punto.x, p.y - punto.y);
            if (d < mejorDist) { mejorDist = d; mejor = f; }
        }
        return mejor;
    }

    function alClic(e) {
        detenerGiro();
        const tol = esTactil() ? 22 : 12;
        const bbox = [
            [e.point.x - tol, e.point.y - tol],
            [e.point.x + tol, e.point.y + tol]
        ];
        const fs = mapa.queryRenderedFeatures(bbox, { layers: ["sismos-punto"] });

        // Modo "fijar con clic": solo actúa si el clic no cae sobre un sismo.
        if (modoFijarClic && fs.length === 0) {
            fijarManual(e.lngLat);
            modoFijarClic = false;
            mapa.getCanvas().style.cursor = "";
            if (typeof hooks.ubicacionFijada === "function") hooks.ubicacionFijada({ lng: e.lngLat.lng, lat: e.lngLat.lat });
            setUsuario(e.lngLat);
            return;
        }

        if (fs.length > 0) {
            seleccionar(masCercano(fs, e.point));
        } else {
            if (seleccionado) cerrarTarjeta();
            if (esMovil()) hooks.ocultarPanelMovil();
        }
    }

    function alMover(e) {
        const fs = mapa.queryRenderedFeatures([
            [e.point.x - 8, e.point.y - 8],
            [e.point.x + 8, e.point.y + 8]
        ], { layers: ["sismos-punto"] });
        mapa.getCanvas().style.cursor = fs.length ? "pointer" : "";
    }

    function seleccionar(f) {
        const p = f.properties;
        seleccionado = {
            id: p.id, mag: p.mag, lugar: p.lugar,
            profundidad: p.profundidad, tiempo: p.tiempo, clase: p.clase,
            lng: f.geometry.coordinates[0], lat: f.geometry.coordinates[1]
        };

        const sel = fuenteLista("sel");
        if (sel) sel.setData({ type: "FeatureCollection", features: [f] });

        hooks.mostrarDetalle(seleccionado);

        mapa.easeTo({
            center: [seleccionado.lng, seleccionado.lat],
            zoom: Math.max(mapa.getZoom(), 4.5),
            padding: margenesMapa(),
            duration: 800
        });
    }

    function cerrarTarjeta() {
        hooks.ocultarDetalle();
        if (esMovil()) mapa.easeTo({ padding: { top: 0, bottom: 0, left: 0, right: 0 }, duration: 400 });
        seleccionado = null;
        const sel = fuenteLista("sel");
        if (sel) sel.setData(vacioFC());
    }

    mapa.on("load", () => {
        hooks.motorListo();

        let ultimo = performance.now();
        (function bucle(ahora) {
            requestAnimationFrame(bucle);
            const dt = Math.min(0.1, (ahora - ultimo) / 1000);
            ultimo = ahora;
            if (girando && mapa.getZoom() < ZOOM_PARAR_GIRO) {
                const c = mapa.getCenter();
                let lng = c.lng - VELOCIDAD_GIRO * dt;
                if (lng < -180) lng += 360;
                mapa.setCenter([lng, c.lat]);
            }
        })(performance.now());

        mapa.on("mousedown", detenerGiro);
        mapa.on("touchstart", detenerGiro);
        mapa.on("wheel", detenerGiro);

        mapa.on("click", alClic);
        mapa.on("mousemove", alMover);

        hooks.cargarSismos(mapa);
    });

    return { mapa, cerrarTarjeta, setOndas, setUsuario, setUsuarioAlerta, activarModoFijarClic };
}
