// =====================================================
// PUNTO DE ENTRADA: sesión (JWT) + orquestación
// =====================================================
import { REFRESCO_MS } from "./config.js";
import { obtenerSismos } from "./sismos-source.js";
import { iniciar as iniciarMapa } from "./mapa.js";
import { mostrarError, ocultarDetalle, ocultarPanelMovil, mostrarDetalle, configurarPanelMovil } from "./paneles.js";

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
// ORQUESTACIÓN: mapa + datos + leyenda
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

    configurarPanelMovil(ui.cerrarTarjeta);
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

        const cuenta = { rojo: 0, naranja: 0, verde: 0 };
        sismos.forEach(s => cuenta[s.clase]++);
        document.getElementById("cuenta-rojo").textContent = cuenta.rojo;
        document.getElementById("cuenta-naranja").textContent = cuenta.naranja;
        document.getElementById("cuenta-verde").textContent = cuenta.verde;
        document.getElementById("mini-rojo").textContent = cuenta.rojo;
        document.getElementById("mini-naranja").textContent = cuenta.naranja;
        document.getElementById("mini-verde").textContent = cuenta.verde;

        const hora = new Date().toLocaleTimeString("es-EC", { timeZone: "America/Guayaquil" });
        estado.textContent = sismos.length + " sismos cargados. Actualizado a las " + hora + ". Fuente: " + fuente + ".";

        const geo = mapa.getSource ? mapa.getSource("sismos") : null;
        if (geo) {
            geo.setData({
                type: "FeatureCollection",
                features: sismos.map(s => ({
                    type: "Feature",
                    geometry: { type: "Point", coordinates: [s.lng, s.lat] },
                    properties: { id: s.id, mag: s.mag, clase: s.clase, lugar: s.lugar, profundidad: s.profundidad, tiempo: s.tiempo }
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
