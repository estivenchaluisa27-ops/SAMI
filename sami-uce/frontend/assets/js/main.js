// =====================================================
// PUNTO DE ENTRADA: sesión (JWT) + orquestación
// =====================================================
import { REFRESCO_MS, TICK_ONDAS_MS, V_S_KMS, DEMO_ARRIBA_S, DEMO_DISTANCIA_GRADOS, DEMO_RUMBO_GRADOS, ANILLO_SUPERAR_KMS, MAG_MAX_ALLEN, SIM_MAG_DEFECTO, SIM_PROF_DEFECTO, TEXTO_SIN_SISMOS_ECUADOR, TEXTO_SIN_SISMOS_MUNDO } from "./config.js";
import { obtenerSismos } from "./sismos-source.js";
import { contarPorClase, etiquetaAmbito, guardarAmbito, leerAmbito } from "./ambito.js";
import { iniciarOrion } from "./orion.js";
import { MENSAJE_SESION_EXPIRADA, limpiarSesion, rolDelToken, tokenVigente } from "./session.js";
import { iniciar as iniciarMapa } from "./mapa.js";
import { mostrarError, ocultarDetalle as ocultarDetallePanel, ocultarPanelMovil, mostrarDetalle as mostrarDetallePanel, actualizarEtaDetalle, configurarPanelFlotante, configurarControlesUbicacion, setBotonFijarClic, setLeyendaVisible, configurarSimulador, mostrarResultadosSim, actualizarEtaSim, limpiarResultadosSim, setSimActivo, setBotonFijarEpicentro, toast } from "./paneles.js";
import { bucketAntiguedad } from "./semaphore.js";
import { distanciaKm, estadoOnda, anillosGeoJSON, ondaRelevante } from "./waves.js";
import { anillosAlcanceGeoJSON, radiosDeAlcance, mmiEnUsuario } from "./alcance.js";
import { obtenerUbicacion, leerUbicacionGuardada } from "./usuario.js";

// =====================================================
// VERIFICACIÓN DE SESIÓN (JWT)
// =====================================================
const tokenSesion = localStorage.getItem("sami_jwt");
const usuarioGuardado = localStorage.getItem("sami_usuario");

if (!tokenSesion || !usuarioGuardado || !tokenVigente(tokenSesion)) {
    // Sin sesión o con el JWT vencido: limpiar y volver al login (RN-18)
    limpiarSesion(tokenSesion ? MENSAJE_SESION_EXPIRADA : undefined);
} else {
    // Sí inició sesión → mostrar saludo en el panel
    try {
        const u = JSON.parse(usuarioGuardado);
        // El rol del JWT es el firmado; localStorage solo aporta el nombre.
        const rolSesion = rolDelToken(tokenSesion) || u.rol;
        document.getElementById("user-nombre").textContent = u.nombre;
        document.getElementById("user-rol").textContent = rolSesion;
        document.getElementById("user-info").style.display = "block";

        // El panel administrativo solo se enlaza para el rol ADMINISTRADOR.
        if (rolSesion === "ADMINISTRADOR") {
            const btnAdmin = document.getElementById("btn-admin");
            if (btnAdmin) btnAdmin.classList.add("visible");
        }
    } catch (e) {
        console.warn("Error al leer datos de sesión:", e);
        limpiarSesion();
    }
}

function cerrarSesionMapa() {
    limpiarSesion();
}

document.getElementById("btn-cerrar-sesion").addEventListener("click", cerrarSesionMapa);

// =====================================================
// M4: ONDAS, UBICACIÓN DEL USUARIO Y MODO DEMO
// =====================================================
let sismosActuales = [];      // últimos sismos cargados (fuente real)
let ambitoActual = leerAmbito(); // "mundo" (por defecto) | "ecuador"
let ubicacion = null;         // {lng, lat, fuente} o null
let eventoDemo = null;        // evento sintético {id:'demo', ...} o null
let eventoSeleccionado = null; // sismo abierto en la tarjeta de detalle (M5: ETA por tick)
let epicentroSim = null;      // epicentro fijado con clic para el simulador
const avisados = new Set();   // ids de eventos cuyo paso del frente S ya avisó
let uiMapa = null;            // accesos del mapa ({setOndas, setUsuario, ...})

// Eventos cuyas ondas se visualizan: durante la SIMULACIÓN solo el evento de
// prueba (las ondas reales de otros sismos no deben aparecer a la vez), y
// fuera de ella los sismos reales que estén ocurriendo en la región.
function eventosConOndas() {
    return eventoDemo ? [eventoDemo] : sismosActuales;
}

// (M5) Zonas de alcance MMI: anillos ESTÁTICOS (no por tick). Se recalculan
// al cargar sismos, al cambiar la ubicación y al activar/expirar la simulación.
function actualizarAlcance() {
    if (!uiMapa) return;
    const fc = anillosAlcanceGeoJSON(eventosConOndas(), ubicacion, Date.now());
    uiMapa.setAlcance(fc);
    numZonas = fc.features.length;
    setLeyendaVisible(numZonas > 0);
}

let numZonas = 0;

// Un evento (real o demo) atraviesa al usuario ahora mismo.
function hayAlertaActiva() {
    if (!ubicacion) return false;
    const ahora = Date.now();
    return eventosConOndas().some(ev =>
        ondaRelevante(ev, ubicacion, ahora) && estadoOnda(ev, ubicacion, ahora).pasoUsuarioS);
}

// Tick de ondas: refresca anillos, avisa el paso del frente S y expira el demo.
function tickOndas() {
    if (!uiMapa) return;
    const ahora = Date.now();

    // Expiración del demo: el frente S lo superó de largo → fuera de la lista y de los avisados
    if (eventoDemo && ubicacion) {
        const est = estadoOnda(eventoDemo, ubicacion, ahora);
        if (est.frenteHipoS > est.distHipoKm + ANILLO_SUPERAR_KMS) {
            eventoDemo = null;
            avisados.delete("demo");
            actualizarAlcance();
            limpiarResultadosSim();
            setSimActivo(false);
        }
    }

    const eventos = eventosConOndas();
    uiMapa.setOndas(anillosGeoJSON(eventos, ubicacion, ahora));

    if (ubicacion) {
        for (const ev of eventos) {
            if (!ondaRelevante(ev, ubicacion, ahora)) continue;
            const est = estadoOnda(ev, ubicacion, ahora);
            if (est.pasoUsuarioS && !avisados.has(ev.id)) {
                avisados.add(ev.id);
                // El prefijo SIMULACIÓN es obligatorio en el demo, sin excepción
                if (ev.demo === true) {
                    toast("SIMULACIÓN: onda S de la prueba alcanzando tu ubicación");
                } else {
                    toast("Onda S de M" + Number(ev.mag).toFixed(1) +
                        " (a " + Math.round(est.distKm) + " km) alcanzando tu ubicación");
                }
            }
        }
    }

    uiMapa.setUsuarioAlerta(hayAlertaActiva());

    // (M5) ETA de la onda S del sismo abierto en la tarjeta de detalle
    if (eventoSeleccionado) {
        actualizarEtaDetalle(ubicacion ? estadoOnda(eventoSeleccionado, ubicacion, ahora).etaUsuarioS : null);
    }
    // (M5) ETA de la simulación en curso (panel de resultados)
    if (eventoDemo && ubicacion) {
        actualizarEtaSim(estadoOnda(eventoDemo, ubicacion, ahora).etaUsuarioS);
    }
}

async function iniciarUbicacion() {
    ubicacion = await obtenerUbicacion();
    // Devuelve la ubicación (o null): paneles.js usa el valor para avisar del
    // permiso denegado, y sin retorno el aviso salía incluso con éxito.
    if (ubicacion && uiMapa) uiMapa.setUsuario(ubicacion, { centrar: true });
    actualizarAlcance();
    return ubicacion;
}

// Epicentro por defecto del simulador: ~5° al sureste del usuario (~550 km).
// Desplazamiento geodésico aprox: dLat = d·cos(rumbo), dLng = d·sin(rumbo)/cos(lat)
function epicentroCercano() {
    const rad = Math.PI / 180;
    const rumbo = DEMO_RUMBO_GRADOS * rad;
    return {
        lng: ubicacion.lng + DEMO_DISTANCIA_GRADOS * Math.sin(rumbo) / Math.max(0.01, Math.cos(ubicacion.lat * rad)),
        lat: ubicacion.lat + DEMO_DISTANCIA_GRADOS * Math.cos(rumbo)
    };
}

// (M5) Simulador: evento sintético con magnitud/profundidad/epicentro elegidos.
// Siempre etiquetado SIMULACIÓN; vive aparte de los sismos reales. Origen
// retrocalculado para que el frente S llegue en DEMO_ARRIBA_S segundos
// (la onda recorre la distancia hipocentral, no la epicentral).
function activarSimulacion({ mag, prof, epicentro }) {
    if (!ubicacion) {
        toast("Primero ubícate: usa 'Usar mi ubicación' o 'Fijar con clic'.");
        return false;
    }
    const m = Math.min(9, Math.max(3, Number(mag) || SIM_MAG_DEFECTO));
    const p = Math.min(700, Math.max(0, Number(prof) || 0));
    const epi = epicentro || epicentroCercano();
    const distKm = distanciaKm(ubicacion, epi);
    eventoDemo = {
        id: "demo",
        demo: true,
        mag: m,
        lng: epi.lng,
        lat: epi.lat,
        profundidad: p,
        lugar: "Evento de prueba (SIMULACIÓN)",
        tiempo: Date.now() - ((Math.hypot(distKm, p) / V_S_KMS) - DEMO_ARRIBA_S) * 1000
    };
    avisados.delete("demo");
    actualizarAlcance();

    const mmi = mmiEnUsuario(eventoDemo, ubicacion);
    mostrarResultadosSim({
        mag: m,
        prof: p,
        saturado: m > MAG_MAX_ALLEN,
        zonas: radiosDeAlcance(eventoDemo),
        mmiTexto: mmi == null ? "—" : (mmi < 2 ? "no sentido (< II)" : "MMI " + mmi.toFixed(1)),
        etaSeg: estadoOnda(eventoDemo, ubicacion, Date.now()).etaUsuarioS
    });
    setSimActivo(true);
    tickOndas();
    return true;
}

function detenerSimulacion() {
    eventoDemo = null;
    avisados.delete("demo");
    actualizarAlcance();
    limpiarResultadosSim();
    setSimActivo(false);
    tickOndas();
}

// Botón M4 "Probar alerta": simulación con valores por defecto
// (mantiene el contrato de window.__sami.demo).
function activarDemo() {
    activarSimulacion({ mag: SIM_MAG_DEFECTO, prof: SIM_PROF_DEFECTO });
}

// Estado para sondas de verificación (window.__sami.ondas)
function obtenerEstado() {
    const estado = {
        usuario: ubicacion,
        anillos: numAnillos,
        alertaActiva: hayAlertaActiva(),
        demoActivo: !!eventoDemo,
        distKmDemo: null,
        radioS: null,
        etaUsuarioS: null
    };
    if (ubicacion && eventoDemo) {
        const est = estadoOnda(eventoDemo, ubicacion, Date.now());
        estado.distKmDemo = est.distKm;
        estado.radioS = est.radioS;
        estado.etaUsuarioS = est.etaUsuarioS;
    }
    return estado;
}

// Sonda de alcance (M5): zonas dibujadas + MMI estimada en el usuario
function obtenerAlcance() {
    const ev = eventoDemo || eventoSeleccionado;
    return {
        numZonas,
        mmiUsuario: ev && ubicacion ? mmiEnUsuario(ev, ubicacion) : null
    };
}

let numAnillos = 0;

// =====================================================
// ÁMBITO GEOGRÁFICO: Ecuador / Mundo
// =====================================================
function pintarSelectorAmbito() {
    for (const boton of document.querySelectorAll("#selector-ambito [data-ambito]")) {
        const activo = boton.dataset.ambito === ambitoActual;
        boton.setAttribute("aria-pressed", String(activo));
    }
}

function cambiarAmbito(nuevo) {
    if (nuevo !== "ecuador" && nuevo !== "mundo") return;
    if (nuevo === ambitoActual) {
        // Volver a pulsar el ámbito activo también reencuadra: Ecuador sin
        // rotar o Mundo en la vista global reanudando el giro.
        if (uiMapa) uiMapa.encuadrarAmbito(ambitoActual);
        return;
    }
    ambitoActual = guardarAmbito(nuevo);
    pintarSelectorAmbito();
    if (uiMapa) uiMapa.encuadrarAmbito(ambitoActual);
    if (uiMapa) cargarSismos(uiMapa.mapa);
    toast("Ámbito: " + etiquetaAmbito(ambitoActual) + ".");
}

function configurarSelectorAmbito() {
    for (const boton of document.querySelectorAll("#selector-ambito [data-ambito]")) {
        boton.addEventListener("click", () => cambiarAmbito(boton.dataset.ambito));
    }
    pintarSelectorAmbito();
}

// =====================================================
// ORQUESTACIÓN: mapa + datos
// =====================================================
// ORION se inicia aparte: si el motor 3D falla, el chat sigue disponible.
try {
    iniciarOrion();
} catch (e) {
    console.error("No se pudo iniciar ORION:", e);
}

try {
    const ui = iniciarMapa("globo", {
        motorListo() {
            // No se mueve la cámara al cargar: el globo aparece completo y
            // girando; solo elegir Ecuador mueve la cámara al país.
            document.getElementById("estado").textContent = "Motor listo. Cargando sismos...";
        },
        cargarSismos: arrancarCarga,
        mostrarDetalle(sel) {
            eventoSeleccionado = sel;
            const radios = radiosDeAlcance(sel);
            const sentido = radios.length ? radios[radios.length - 1] : null;
            const mmi = ubicacion ? mmiEnUsuario(sel, ubicacion) : null;
            mostrarDetallePanel(sel, {
                alcanceTexto: sentido ? Math.round(sentido.radioEpiKm) + " km (hasta II)" : "No estimado (M < 5.0)",
                mmiTexto: mmi == null ? "Fija tu ubicación" : (mmi < 2 ? "No sentido (< II)" : "MMI " + mmi.toFixed(1)),
                etaSeg: ubicacion ? estadoOnda(sel, ubicacion, Date.now()).etaUsuarioS : null
            });
        },
        ocultarDetalle() {
            eventoSeleccionado = null;
            ocultarDetallePanel();
        },
        ocultarPanelMovil,
        // (M4) El clic manual del mapa fijó la ubicación: sincronizar estado
        ubicacionFijada(lngLat) {
            ubicacion = { lng: lngLat.lng, lat: lngLat.lat, fuente: "manual" };
            setBotonFijarClic(false);
            actualizarAlcance();
            toast("Ubicación fijada manualmente en el mapa.");
        },
        // (M5) El clic del mapa fijó el epicentro del simulador
        epicentroFijado(coords) {
            epicentroSim = coords;
            setBotonFijarEpicentro(false);
            toast("SIMULACIÓN: epicentro fijado. Pulsa 'Simular'.");
        },
        ondaActualizada(fc) {
            // Nº de anillos visibles, para la sonda de verificación
            numAnillos = fc && fc.features ? fc.features.length : 0;
        }
    });

    uiMapa = ui;
    configurarSelectorAmbito();
    // (M4) Restaurar ubicación persistida al arrancar (sin pedir permiso GPS;
    // el permiso solo se pide desde el botón "Usar mi ubicación").
    const guardada = leerUbicacionGuardada();
    if (guardada) {
        ubicacion = guardada;
        uiMapa.setUsuario(guardada);
        actualizarAlcance();
    }
    configurarPanelFlotante();
    configurarControlesUbicacion({
        onUsarMiUbicacion: iniciarUbicacion,
        onFijarClic: ui.activarModoFijarClic,
        onProbarAlerta: activarDemo
    });
    configurarSimulador({
        onSimular({ mag, prof, modo }) {
            if (modo === "clic" && !epicentroSim) {
                toast("SIMULACIÓN: primero fija el epicentro con 'Fijar epicentro con clic'.");
                return;
            }
            activarSimulacion({ mag, prof, epicentro: modo === "clic" ? epicentroSim : null });
        },
        onDetener: detenerSimulacion,
        onFijarEpicentro: () => ui.activarModoFijarClic("epicentro")
    });
    document.getElementById("btn-cerrar").addEventListener("click", ui.cerrarTarjeta);
    // Hook de verificación (sondas de prueba; no afecta comportamiento)
    window.__sami = {
        mapa: ui.mapa,
        demo: activarDemo,
        ondas: obtenerEstado,
        simular: activarSimulacion,
        alcance: obtenerAlcance,
        ambito: () => ambitoActual,
        cambiarAmbito
    };
} catch (e) {
    console.error(e);
    mostrarError("Error al iniciar motor 3D: " + e.message);
}

async function cargarSismos(mapa) {
    const estado = document.getElementById("estado");
    const ambitoConsulta = ambitoActual;
    try {
        const { sismos, fuente, ambito } = await obtenerSismos({ ambito: ambitoConsulta });
        // Si el usuario cambió de ámbito mientras llegaba la respuesta, no se
        // pisa el estado con datos del ámbito anterior.
        if (ambito !== ambitoActual) return;
        sismosActuales = sismos; // (M4) disponible para el tick de ondas

        if (sismos.length === 0) {
            estado.textContent = ambito === "ecuador"
                ? TEXTO_SIN_SISMOS_ECUADOR
                : TEXTO_SIN_SISMOS_MUNDO;
        } else {
            const hora = new Date().toLocaleTimeString("es-EC", { timeZone: "America/Guayaquil" });
            estado.textContent = sismos.length + " sismos de " + etiquetaAmbito(ambito)
                + " cargados. Actualizado a las " + hora + ". Fuente: " + fuente + ".";
        }

        // Conteo por clase de MAGNITUD (M2: rojo/naranja/verde ya vienen de sismos-source)
        const contadores = contarPorClase(sismos);
        for (const clase of Object.keys(contadores)) {
            const el = document.getElementById("cuenta-" + clase);
            if (el) el.textContent = String(contadores[clase]);
        }

        const geo = mapa.getSource ? mapa.getSource("sismos") : null;
        if (geo) {
            geo.setData({
                type: "FeatureCollection",
                features: sismos.map(s => ({
                    type: "Feature",
                    geometry: { type: "Point", coordinates: [s.lng, s.lat] },
                    properties: { id: s.id, mag: s.mag, clase: s.clase, lugar: s.lugar, profundidad: s.profundidad, tiempo: s.tiempo, antiguedad: s.antiguedad ?? bucketAntiguedad(s.tiempo) }
                }))
            });
        }
        actualizarAlcance();
    } catch (error) {
        console.error(error);
        estado.textContent = "Error al actualizar sismos. Se reintentará automáticamente.";
    }
}

async function arrancarCarga(mapa) {
    // Primera carga completa (sismos → ubicación → tick de ondas)
    await cargarSismos(mapa);
    await iniciarUbicacion();
    setInterval(tickOndas, TICK_ONDAS_MS);
    setInterval(() => cargarSismos(mapa), REFRESCO_MS);
}
