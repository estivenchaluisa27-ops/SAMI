package com.sami.orion.infrastructure.outbound.conocimiento;

import com.sami.orion.application.service.RecuperadorConocimiento;
import com.sami.orion.domain.model.FragmentoConocimiento;
import com.sami.orion.domain.port.ConocimientoPort;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Carga la base de conocimiento Markdown desde el classpath y expone sus
 * fragmentos al dominio. El formato esperado es un encabezado con titulo,
 * fuente, url y version, seguido de secciones iniciadas con "## ".
 */
public class ConocimientoMarkdownAdapter implements ConocimientoPort {

    private static final Set<String> CLAVES = Set.of("titulo", "fuente", "url", "version");

    private final List<FragmentoConocimiento> fragmentos;
    private final RecuperadorConocimiento recuperador;

    public ConocimientoMarkdownAdapter(List<FragmentoConocimiento> fragmentos,
                                       RecuperadorConocimiento recuperador) {
        this.fragmentos = List.copyOf(fragmentos == null ? List.of() : fragmentos);
        this.recuperador = recuperador == null ? new RecuperadorConocimiento() : recuperador;
    }

    public static ConocimientoMarkdownAdapter desdeRecursos(Resource[] recursos) throws IOException {
        if (recursos == null || recursos.length == 0) {
            return new ConocimientoMarkdownAdapter(List.of(), new RecuperadorConocimiento());
        }
        List<Resource> ordenados = new ArrayList<>(Arrays.asList(recursos));
        ordenados.sort(Comparator.comparing(recurso -> {
            String nombre = recurso.getFilename();
            return nombre == null ? "" : nombre;
        }));

        List<FragmentoConocimiento> cargados = new ArrayList<>();
        for (Resource recurso : ordenados) {
            String archivo = recurso.getFilename() == null ? "conocimiento.md" : recurso.getFilename();
            cargados.addAll(parsear(archivo, recurso.getContentAsString(StandardCharsets.UTF_8)));
        }
        return new ConocimientoMarkdownAdapter(cargados, new RecuperadorConocimiento());
    }

    /** Parsea un archivo Markdown en fragmentos; es estático para probar sin red. */
    public static List<FragmentoConocimiento> parsear(String archivo, String markdown) {
        String contenido = (markdown == null ? "" : markdown)
                .replace("\r\n", "\n")
                .replace('\r', '\n');
        String[] lineas = contenido.split("\n", -1);

        Map<String, String> metadatos = new HashMap<>();
        int indice = 0;
        while (indice < lineas.length) {
            String linea = lineas[indice].trim();
            if (linea.startsWith("# ") || linea.startsWith("## ")) {
                break;
            }
            if (!linea.isEmpty()) {
                int dosPuntos = linea.indexOf(':');
                if (dosPuntos > 0) {
                    String clave = normalizarClave(linea.substring(0, dosPuntos));
                    if (CLAVES.contains(clave)) {
                        metadatos.put(clave, linea.substring(dosPuntos + 1).trim());
                    }
                }
            }
            indice++;
        }

        String titulo = metadatos.getOrDefault("titulo", archivo);
        String fuente = metadatos.getOrDefault("fuente", "");
        String url = metadatos.getOrDefault("url", "");
        String version = metadatos.getOrDefault("version", "");

        List<FragmentoConocimiento> fragmentos = new ArrayList<>();
        String seccion = null;
        StringBuilder cuerpo = new StringBuilder();
        for (; indice < lineas.length; indice++) {
            String linea = lineas[indice];
            if (linea.startsWith("## ")) {
                agregar(fragmentos, archivo, titulo, fuente, url, version, seccion, cuerpo);
                seccion = linea.substring(3).trim();
                cuerpo.setLength(0);
            } else if (seccion != null) {
                cuerpo.append(linea).append('\n');
            }
        }
        agregar(fragmentos, archivo, titulo, fuente, url, version, seccion, cuerpo);
        return fragmentos;
    }

    private static void agregar(List<FragmentoConocimiento> fragmentos, String archivo,
                                String titulo, String fuente, String url, String version,
                                String seccion, StringBuilder cuerpo) {
        if (seccion == null) {
            return;
        }
        String texto = cuerpo.toString().trim();
        if (!texto.isEmpty()) {
            fragmentos.add(new FragmentoConocimiento(
                    archivo, titulo, fuente, url, version, seccion, texto));
        }
    }

    private static String normalizarClave(String clave) {
        return Normalizer.normalize(clave == null ? "" : clave, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    @Override
    public List<FragmentoConocimiento> todos() {
        return fragmentos;
    }

    public List<FragmentoConocimiento> buscar(String consulta, int limite) {
        return recuperador.recuperar(consulta, fragmentos, limite);
    }
}
