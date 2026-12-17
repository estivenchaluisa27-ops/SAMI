package com.sami.orion.domain.model;

/**
 * Fragmento verificable de la base de conocimiento de ORION. Procede de un
 * archivo Markdown local (titulo, fuente, url y version) y se separa por
 * secciones para poder citarlo con su procedencia.
 */
public record FragmentoConocimiento(
        String archivo,
        String titulo,
        String fuente,
        String url,
        String version,
        String seccion,
        String texto) {

    public FragmentoConocimiento {
        archivo = archivo == null ? "" : archivo.trim();
        titulo = titulo == null ? "" : titulo.trim();
        fuente = fuente == null ? "" : fuente.trim();
        url = url == null ? "" : url.trim();
        version = version == null ? "" : version.trim();
        seccion = seccion == null ? "" : seccion.trim();
        texto = texto == null ? "" : texto.trim();
    }
}
