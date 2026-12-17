package com.sami.orion.domain.port;

import com.sami.orion.domain.model.FragmentoConocimiento;

import java.util.List;

/** Fuente local de fragmentos verificados para las respuestas de ORION. */
public interface ConocimientoPort {

    /** Devuelve todos los fragmentos cargados de la base de conocimiento. */
    List<FragmentoConocimiento> todos();
}
