// =====================================================
// PUNTO DE ENTRADA: sesión (JWT) + orquestación
// =====================================================
import { REFRESCO_MS, TICK_ONDAS_MS, V_S_KMS, DEMO_ARRIBA_S, DEMO_MAGNITUD, DEMO_DISTANCIA_GRADOS, DEMO_RUMBO_GRADOS, ANILLO_SUPERAR_KMS } from "./config.js";
import { obtenerSismos } from "./sismos-source.js";
import { iniciar as iniciarMapa } from "./mapa.js";
import { mostrarError, ocultarDetalle, ocultarPanelMovil, mostrarDetalle, configurarPanelFlotante, configurarControlesUbicacion, setBotonFijarClic, toast } from "./paneles.js";
import { bucketAntiguedad } from "./semaphore.js";
import { distanciaKm, estadoOnda, anillosGeoJSON } from "./waves.js";
import { obtenerUbicacion, leerUbicacionGuardada } from "./usuario.js";

// =====================================================
// VERIFICACIÓN DE SESIÓN (JWT)
// =====================================================
const tokenSesion = localStorage.getItem("sami_jwt");
const usuarioGuardado = localStorage.getItem("sami_usuario");

if (!tokenSesion || !usuarioGuardado) {
    // No ha iniciado sesión → redirigir al login
    window.location.href = "auth.html";
} else {
    // Sí inició sesión → mostrar saludo en el panel
    try {
        const u = JSON.parse(usuarioGuardado);
        document.getElementById("user-nombre").textContent = u.nombre;
        document.getElementById("user-rol").textContent = u.rol;
        document.getElementById("user-info").style.display = "block";
    } catch (e) {
        console.warn("Error al leer datos de sesión:", e);
        window.location.href = "auth.html";
    }
}

function cerrarSesionMapa() {
    localStorage.removeItem("sami_jwt");
    localStorage.removeItem("sami_usuario");
    window.location.href = "auth.html";
}

document.getElementById("btn-cerrar-sesion").addEventListener("click", cerrarSesionMapa);

// =====================================================
// M4: ONDAS, UBICACIÓN DEL USUARIO Y MODO DEMO
// =====================================================
let sismosActuales = [];      // últimos sismos cargados (fuente real)
let ubicacion = null;         // {lng, lat, fuente} o null
let eventoDemo = null;        // evento sintético {id:'demo', ...} o null
const avisados = new Set();   // ids de eventos cuyo paso del frente S ya avisó
let uiMapa = null;            // accesos del mapa ({setOndas, setUsuario, ...})

// Un evento (real o demo) atraviesa al usuario ahora mismo.
function hayAlertaActiva() {
    if (!ubicacion) return false;
    const ahora = Date.now();
    const eventos = eventoDemo ? [...sismosActuales, eventoDemo] : sismosActuales;
    return eventos.some(ev => estadoOnda(ev, ubicacion, ahora).pasoUsuarioS);
}

// Tick de ondas: refresca anillos, avisa el paso del frente S y expira el demo.
function tickOndas() {
    if (!uiMapa) return;
    const ahora = Date.now();

    // Expiración del demo: el frente S lo superó de largo → fuera de la lista y de los avisados
    if (eventoDemo && ubicacion) {
        const est = estadoOnda(eventoDemo, ubicacion, ahora);
        if (est.radioS > est.distKm + ANILLO_SUPERAR_KMS) {
            eventoDemo = null;
            avisados.delete("demo");
        }
    }

    const eventos = eventoDemo ? [...sismosActuales, eventoDemo] : sismosActuales;
    uiMapa.setOndas(anillosGeoJSON(eventos, ubicacion, ahora));

    if (ubicacion) {
        for (const ev of eventos) {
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
}

async function iniciarUbicacion() {
    ubicacion = await obtenerUbicacion();
    if (ubicacion && uiMapa) uiMapa.setUsuario(ubicacion);
}

// Modo demo: evento sintético a ~5° hacia el sureste (~550 km), con el
// origen retrocalculado para que el frente S llegue en DEMO_ARRIBA_S.
// Siempre etiquetado como SIMULACIÓN; vive aparte de los sismos reales.
function activarDemo() {
    if (!ubicacion) {
        toast("Primero ubícate: usa 'Usar mi ubicación' o 'Fijar con clic'.");
        return;
    }
    const rad = Math.PI / 180;
    const rumbo = DEMO_RUMBO_GRADOS * rad;
    // Desplazamiento geodésico aprox: dLat = d·cos(rumbo)/R, dLng = d·sin(rumbo)/(R·cos(lat))
    const epicentroDemo = {
        lng: ubicacion.lng + DEMO_DISTANCIA_GRADOS * Math.sin(rumbo) / Math.max(0.01, Math.cos(ubicacion.lat * rad)),
        lat: ubicacion.lat + DEMO_DISTANCIA_GRADOS * Math.cos(rumbo)
    };
    const distKm = distanciaKm(ubicacion, epicentroDemo);
    eventoDemo = {
        id: "demo",
        demo: true,
        mag: DEMO_MAGNITUD,
        lng: epicentroDemo.lng,
        lat: epicentroDemo.lat,
        profundidad: 10,
        lugar: "Evento de prueba (SIMULACIÓN)",
        // Origen retrocalculado: llegada del frente S en DEMO_ARRIBA_S segundos
        tiempo: Date.now() - ((distKm / V_S_KMS) - DEMO_ARRIBA_S) * 1000
    };
    avisados.delete("demo");
    tickOndas();
}

// Estado para sondas de verificación (window.__sami.ondas)
function obtenerEstado() {
    const estado = {
        usuario: ubicacion,
        anillos: numAnillos,
        alertaActiva: hayAlertaActiva(),
        demoActivo: !!eventoDemo,
        distKmDemo: null,
        radioS: null
    };
    if (ubicacion && eventoDemo) {
        const est = estadoOnda(eventoDemo, ubicacion, Date.now());
        estado.distKmDemo = est.distKm;
        estado.radioS = est.radioS;
    }
    return estado;
}

let numAnillos = 0;

// =====================================================
// ORQUESTACIÓN: mapa + datos
// =====================================================
try {
    const ui = iniciarMapa("globo", {
        motorListo() {
            document.getElementById("estado").textContent = "Motor listo. Cargando sismos...";
        },
        cargarSismos: arrancarCarga,
        mostrarDetalle,
        ocultarDetalle,
        ocultarPanelMovil,
        // (M4) El clic manual del mapa fijó la ubicación: sincronizar estado
        ubicacionFijada(lngLat) {
            ubicacion = { lng: lngLat.lng, lat: lngLat.lat, fuente: "manual" };
            setBotonFijarClic(false);
            toast("Ubicación fijada manualmente en el mapa.");
        },
        ondaActualizada(fc) {
            // Nº de anillos visibles, para la sonda de verificación
            numAnillos = fc && fc.features ? fc.features.length : 0;
        }
    });

    uiMapa = ui;
    // (M4) Restaurar ubicación persistida al arrancar (sin pedir permiso GPS;
    // el permiso solo se pide desde el botón "Usar mi ubicación").
    const guardada = leerUbicacionGuardada();
    if (guardada) {
        ubicacion = guardada;
        uiMapa.setUsuario(guardada);
    }
    configurarPanelFlotante();
    configurarControlesUbicacion({
        onUsarMiUbicacion: iniciarUbicacion,
        onFijarClic: ui.activarModoFijarClic,
        onProbarAlerta: activarDemo
    });
    document.getElementById("btn-cerrar").addEventListener("click", ui.cerrarTarjeta);
    // Hook de verificación (sondas de prueba; no afecta comportamiento)
    window.__sami = {
        mapa: ui.mapa,
        demo: activarDemo,
        ondas: obtenerEstado
    };
} catch (e) {
    console.error(e);
    mostrarError("Error al iniciar motor 3D: " + e.message);
}

async function cargarSismos(mapa) {
    const estado = document.getElementById("estado");
    try {
        const { sismos, fuente } = await obtenerSismos();
        sismosActuales = sismos; // (M4) disponible para el tick de ondas

        const hora = new Date().toLocaleTimeString("es-EC", { timeZone: "America/Guayaquil" });
        estado.textContent = sismos.length + " sismos cargados. Actualizado a las " + hora + ". Fuente: " + fuente + ".";

        // Conteo por clase de MAGNITUD (M2: rojo/naranja/verde ya vienen de sismos-source)
        const contadores = { rojo: 0, naranja: 0, verde: 0 };
        for (const s of sismos) {
            if (s.clase in contadores) contadores[s.clase]++;
        }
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
                    properties: { id: s.id, mag: s.mag, clase: s.clase, lugar: s.lugar, profundidad: s.profundidad, tiempo: s.tiempo, antiguedad: bucketAntiguedad(s.tiempo) }
                }))
            });
        }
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
