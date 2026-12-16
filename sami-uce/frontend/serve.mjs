// ============================================================
// Servidor estatico de desarrollo para el frontend de SAMI.
// Node.js no depende del registro de MIME de Windows: algunos
// equipos registran .js como "text/plain" y el navegador bloquea
// los <script type="module">. Por eso servimos los tipos aqui.
// Uso: node serve.mjs [puerto]   (por defecto 5500)
// ============================================================
import { createServer } from "node:http";
import { readFile, stat } from "node:fs/promises";
import { extname, isAbsolute, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const RAIZ = fileURLToPath(new URL(".", import.meta.url));
const PUERTO = Number(process.argv[2] || process.env.PORT || 5500);

const TIPOS = {
    ".html": "text/html; charset=utf-8",
    ".js": "text/javascript; charset=utf-8",
    ".mjs": "text/javascript; charset=utf-8",
    ".css": "text/css; charset=utf-8",
    ".json": "application/json; charset=utf-8",
    ".geojson": "application/geo+json; charset=utf-8",
    ".png": "image/png",
    ".jpg": "image/jpeg",
    ".jpeg": "image/jpeg",
    ".gif": "image/gif",
    ".svg": "image/svg+xml",
    ".webp": "image/webp",
    ".ico": "image/x-icon",
    ".woff": "font/woff",
    ".woff2": "font/woff2",
    ".ttf": "font/ttf",
    ".map": "application/json; charset=utf-8",
    ".txt": "text/plain; charset=utf-8"
};

function responder(res, codigo, texto) {
    res.writeHead(codigo, { "Content-Type": "text/plain; charset=utf-8" });
    res.end(texto);
}

const servidor = createServer(async (req, res) => {
    try {
        const url = new URL(req.url, "http://localhost");
        let ruta = decodeURIComponent(url.pathname);
        if (ruta.endsWith("/")) ruta += "index.html";

        // Resolver dentro de la raiz y rechazar rutas que se escapen.
        const destino = join(RAIZ, ruta.replace(/^[/\\]+/, ""));
        const relativa = relative(RAIZ, destino);
        if (relativa.startsWith("..") || isAbsolute(relativa)) {
            responder(res, 403, "Prohibido");
            return;
        }

        let info;
        try {
            info = await stat(destino);
        } catch {
            responder(res, 404, "No encontrado: " + ruta);
            return;
        }
        if (info.isDirectory()) {
            responder(res, 404, "No encontrado: " + ruta);
            return;
        }

        const datos = await readFile(destino);
        const tipo = TIPOS[extname(destino).toLowerCase()] || "application/octet-stream";
        res.writeHead(200, {
            "Content-Type": tipo,
            "Content-Length": datos.length,
            "Cache-Control": "no-store"
        });
        res.end(datos);
    } catch (error) {
        console.error("Error sirviendo", req.url, error);
        responder(res, 500, "Error interno");
    }
});

servidor.listen(PUERTO, "127.0.0.1", () => {
    console.log(`Frontend SAMI en http://127.0.0.1:${PUERTO}/auth.html`);
});
