// =====================================================
// PUNTO DE ENTRADA: sesión (JWT) + orquestación
// =====================================================
import { REFRESCO_MS } from "./config.js";
import { obtenerSismos } from "./sismos-source.js";
import { iniciar as iniciarMapa } from "./mapa.js";
import { mostrarError, ocultarDetalle, ocultarPanelMovil, mostrarDetalle, configurarPanelFlotante } from "./paneles.js";
import { bucketAntiguedad } from "./semaphore.js";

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
        ocultarPanelMovil
    });

    configurarPanelFlotante();
    document.getElementById("btn-cerrar").addEventListener("click", ui.cerrarTarjeta);
    // Hook de verificación (sondas de prueba; no afecta comportamiento)
    window.__sami = { mapa: ui.mapa };
} catch (e) {
    console.error(e);
    mostrarError("Error al iniciar motor 3D: " + e.message);
}

async function cargarSismos(mapa) {
    const estado = document.getElementById("estado");
    try {
        const { sismos, fuente } = await obtenerSismos();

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

function arrancarCarga(mapa) {
    cargarSismos(mapa);
    setInterval(() => cargarSismos(mapa), REFRESCO_MS);
}
