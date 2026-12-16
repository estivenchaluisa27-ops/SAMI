// =====================================================
// MAPA: estilo, capas, interacción y giro automático
// =====================================================
import {
    COLOR, ZOOM_MAXIMO, ZOOM_MAX_NOMBRES, VELOCIDAD_GIRO,
    OPACIDAD_RECIENTE, OPACIDAD_DIA, OPACIDAD_PASADO,
    OPACIDAD_STROKE_RECIENTE, OPACIDAD_STROKE_DIA, OPACIDAD_STROKE_PASADO,
    OPACIDAD_HALO_RECIENTE, OPACIDAD_HALO_DIA, OPACIDAD_HALO_PASADO,
    COLOR_MMI, ENCUADRE_ECUADOR
} from "./config.js";
import { fijarManual } from "./usuario.js";
import {
    EVENTO_ROTACION,
    decidirRotacion,
    debeRotar,
    siguienteLongitud
} from "./rotacion.js";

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
        ondas: { type: "geojson", data: vacioFC() },
        alcance: { type: "geojson", data: vacioFC() }
    },
    layers: [
        { id: "fondo", type: "background", paint: { "background-color": "#02060f" } },
        { id: "sat", type: "raster", source: "sat", paint: { "raster-fade-duration": 150 } },
        { id: "ref", type: "raster", source: "ref", paint: { "raster-fade-duration": 150, "raster-opacity": 0.95 } },
        {
            // (M5) Zonas de alcance por intensidad MMI (Allen et al. 2012):
            // disco/donuts concéntricos desde el epicentro. Van DEBAJO de las
            // ondas y los puntos para no taparlos. 'mmi' viaja como número.
            id: "alcance-relleno", type: "fill", source: "alcance",
            paint: {
                "fill-color": ["match", ["get", "mmi"],
                    7, COLOR_MMI[7], 6, COLOR_MMI[6], 5, COLOR_MMI[5], 4, COLOR_MMI[4], COLOR_MMI[2]],
                "fill-opacity": ["match", ["get", "mmi"], 7, 0.16, 6, 0.14, 5, 0.12, 4, 0.09, 0.06]
            }
        },
        {
            id: "alcance-linea", type: "line", source: "alcance",
            filter: ["==", ["get", "demo"], 0],
            paint: {
                "line-color": ["match", ["get", "mmi"],
                    7, COLOR_MMI[7], 6, COLOR_MMI[6], 5, COLOR_MMI[5], 4, COLOR_MMI[4], COLOR_MMI[2]],
                "line-width": 1,
                "line-opacity": 0.5
            }
        },
        {
            // SIMULACIÓN: borde blanco discontinuo, siempre distinguible.
            // line-dasharray no admite expresiones: capa propia con filtro.
            id: "alcance-linea-demo", type: "line", source: "alcance",
            filter: ["==", ["get", "demo"], 1],
            paint: {
                "line-color": "#ffffff",
                "line-width": 1.2,
                "line-opacity": 0.8,
                "line-dasharray": [2, 2]
            }
        },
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

// hooks: { motorListo(), cargarSismos(), mostrarDetalle(seleccionado), ocultarDetalle(),
//          ubicacionFijada(lngLat), ondaActualizada() }
export function iniciar(contenedorId, hooks) {
    const zoomGlobal = esMovil() ? 1.1 : 1.4;
    const mapa = new maplibregl.Map({
        container: contenedorId,
        style: ESTILO,
        center: [-78.5, -1.5],
        zoom: zoomGlobal,
        minZoom: 0.8,
        maxZoom: ZOOM_MAXIMO,
        attributionControl: false
    });

    mapa.touchZoomRotate.enableRotation();
    mapa.addControl(new maplibregl.NavigationControl({ showCompass: false }), "top-right");

    mapa.on("error", ev => console.warn("Aviso del mapa:", ev && ev.error ? ev.error.message : ev));

    let seleccionado = null;
    let rotacionActiva = decidirRotacion(true, EVENTO_ROTACION.RECARGAR);
    const consultaMovimiento = typeof window.matchMedia === "function"
        ? window.matchMedia("(prefers-reduced-motion: reduce)")
        : null;
    let movimientoReducido = !!(consultaMovimiento && consultaMovimiento.matches);
    if (consultaMovimiento && typeof consultaMovimiento.addEventListener === "function") {
        consultaMovimiento.addEventListener("change", ev => {
            movimientoReducido = !!ev.matches;
        });
    }
    const duracion = ms => (movimientoReducido ? 0 : ms);

    // (M4) Marcador del usuario (capa visual viva en mapa.js; usuario.js
    // solo persiste los datos). Elemento propio para poder animarlo.
    // El SVG lleva width/height explícitos: sin atributos (y sin tamaño en
    // CSS) el icono se dibujaba a 0×0 y el marcador quedaba invisible.
    const SVG_MARCADOR = '<svg viewBox="0 0 24 32" width="24" height="32" aria-hidden="true" focusable="false">' +
        '<path d="M12 2.2c-4.6 0-8.3 3.7-8.3 8.3 0 6 8.3 17.8 8.3 17.8s8.3-11.8 8.3-17.8c0-4.6-3.7-8.3-8.3-8.3z" ' +
        'fill="#ffffff" stroke="rgba(255,65,54,0.85)" stroke-width="1.6" stroke-linejoin="round"/>' +
        '<circle cx="12" cy="10.5" r="3.3" fill="#ff4136"/></svg>';

    let marcadorUsuario = null;
    function crearMarcadorUsuario() {
        const el = document.createElement("div");
        el.className = "marcador-usuario";
        el.innerHTML = SVG_MARCADOR;
        // anchor "bottom": la punta del pin cae sobre la coordenada exacta
        return new maplibregl.Marker({ element: el, anchor: "bottom" }).setLngLat([0, 0]);
    }

    // 'centrar' lleva la vista a la ubicación: en el globo, tu ciudad puede
    // estar en la cara oculta y el marcador no se ve hasta girar.
    function setUsuario(coords, opciones = {}) {
        if (!coords) return;
        if (!marcadorUsuario) {
            marcadorUsuario = crearMarcadorUsuario();
            marcadorUsuario.addTo(mapa);
        }
        marcadorUsuario.setLngLat([coords.lng, coords.lat]);
        if (opciones.centrar) {
            detenerGiro();
            mapa.easeTo({
                center: [coords.lng, coords.lat],
                zoom: Math.max(mapa.getZoom(), 3.5),
                duration: duracion(1200)
            });
        }
    }

    // Clase 'alerta' sobre el marcador: salto rápido + pulso constante
    // mientras la onda atraviesa la posición (ver CSS en el HTML).
    function setUsuarioAlerta(activa) {
        if (!marcadorUsuario) return;
        marcadorUsuario.getElement().classList.toggle("alerta", !!activa);
    }

    // (M4/M5) Modo temporal: el próximo clic del mapa (que no caiga sobre un
    // sismo) fija la ubicación manual o el epicentro del simulador.
    // objetivo: "usuario" (por defecto) | "epicentro". Mismo objetivo alterna;
    // objetivo distinto cambia el destino del clic.
    let modoFijarClic = false;
    let objetivoFijar = "usuario";
    function activarModoFijarClic(objetivo = "usuario") {
        if (modoFijarClic && objetivo === objetivoFijar) {
            modoFijarClic = false;
        } else {
            modoFijarClic = true;
            objetivoFijar = objetivo;
        }
        mapa.getCanvas().style.cursor = modoFijarClic ? "crosshair" : "";
        return modoFijarClic;
    }

    function setOndas(fc) {
        const src = fuenteLista("ondas");
        if (src) src.setData(fc);
        // Aviso a main.js tras cada refresco de ondas (con los datos puestos).
        if (typeof hooks.ondaActualizada === "function") hooks.ondaActualizada(fc);
    }

    function setAlcance(fc) {
        const src = fuenteLista("alcance");
        if (src) src.setData(fc);
    }

    const hoja = document.getElementById("detalle");
    const barraInferior = document.querySelector(".barra-inferior");

    function margenesMapa() {
        if (!esMovil()) return { top: 0, bottom: 0, left: 0, right: 0 };
        const altoBarra = barraInferior ? barraInferior.offsetHeight : 56;
        return {
            top: 76,
            bottom: (hoja && hoja.classList.contains("visible") ? hoja.offsetHeight + 16 : 0) + altoBarra + 16,
            left: 0,
            right: 0
        };
    }

    function detenerGiro(evento = EVENTO_ROTACION.MOVER_CAMARA) {
        rotacionActiva = decidirRotacion(rotacionActiva, evento);
    }
    function reanudarGiro() {
        rotacionActiva = decidirRotacion(rotacionActiva, EVENTO_ROTACION.ELEGIR_MUNDO);
    }
    function fuenteLista(id) { return mapa.getSource ? mapa.getSource(id) : null; }

    // (Ámbito) Solo al elegir un ámbito se mueve la cámara: Ecuador encuadra
    // el país y detiene el giro; Mundo vuelve a la vista global y lo reanuda.
    // Al cargar no se llama aquí: el globo aparece completo y girando.
    function encuadrarAmbito(ambito) {
        if (ambito === "ecuador") {
            detenerGiro(EVENTO_ROTACION.ELEGIR_ECUADOR);
            mapa.fitBounds(
                [[ENCUADRE_ECUADOR.oeste, ENCUADRE_ECUADOR.sur],
                 [ENCUADRE_ECUADOR.este, ENCUADRE_ECUADOR.norte]],
                { padding: 40, maxZoom: 7, duration: duracion(1200) }
            );
        } else {
            mapa.easeTo({
                center: [-78.5, -1.5],
                zoom: esMovil() ? 1.1 : 1.4,
                duration: duracion(1200)
            });
            reanudarGiro();
        }
    }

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
            modoFijarClic = false;
            mapa.getCanvas().style.cursor = "";
            const coords = { lng: e.lngLat.lng, lat: e.lngLat.lat };
            if (objetivoFijar === "epicentro") {
                if (typeof hooks.epicentroFijado === "function") hooks.epicentroFijado(coords);
            } else {
                fijarManual(e.lngLat);
                if (typeof hooks.ubicacionFijada === "function") hooks.ubicacionFijada(coords);
                setUsuario(e.lngLat);
            }
            return;
        }

        if (fs.length > 0) {
            seleccionar(masCercano(fs, e.point));
        } else {
            if (seleccionado) cerrarTarjeta();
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
        detenerGiro();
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
            duration: duracion(800)
        });
    }

    function cerrarTarjeta() {
        hooks.ocultarDetalle();
        if (esMovil()) mapa.easeTo({ padding: { top: 0, bottom: 0, left: 0, right: 0 }, duration: duracion(400) });
        seleccionado = null;
        const sel = fuenteLista("sel");
        if (sel) sel.setData(vacioFC());
    }

    mapa.on("load", () => {
        hooks.motorListo();

        let ultimo = performance.now();
        (function bucle(ahora) {
            requestAnimationFrame(bucle);
            const dt = Math.max(0, (ahora - ultimo) / 1000);
            ultimo = ahora;
            if (debeRotar({ activa: rotacionActiva, zoom: mapa.getZoom(), reducido: movimientoReducido })) {
                const c = mapa.getCenter();
                const lng = siguienteLongitud(c.lng, dt, VELOCIDAD_GIRO);
                mapa.setCenter([lng, c.lat]);
            }
        })(performance.now());

        // Cualquier interacción del usuario o movimiento de cámara detiene el
        // giro de forma permanente; solo elegir Mundo lo reanuda.
        const detenerPorInteraccion = () => detenerGiro(EVENTO_ROTACION.INTERACCION);
        mapa.on("mousedown", detenerPorInteraccion);
        mapa.on("touchstart", detenerPorInteraccion);
        mapa.on("touchmove", detenerPorInteraccion);
        mapa.on("wheel", detenerPorInteraccion);
        mapa.on("dragstart", detenerPorInteraccion);
        mapa.on("click", detenerPorInteraccion);
        mapa.on("movestart", ev => {
            if (ev && ev.originalEvent) detenerPorInteraccion();
        });
        mapa.on("zoomstart", ev => {
            if (ev && ev.originalEvent) detenerPorInteraccion();
        });

        mapa.on("click", alClic);
        mapa.on("mousemove", alMover);

        hooks.cargarSismos(mapa);
    });

    return { mapa, cerrarTarjeta, setOndas, setAlcance, setUsuario, setUsuarioAlerta, activarModoFijarClic, encuadrarAmbito };
}
