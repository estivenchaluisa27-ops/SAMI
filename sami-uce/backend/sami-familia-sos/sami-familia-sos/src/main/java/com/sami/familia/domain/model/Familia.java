package com.sami.familia.domain.model;

import com.sami.familia.domain.event.ConsentimientoRevocado;
import com.sami.familia.domain.event.EventoDominio;
import com.sami.familia.domain.event.FamiliaRegistrada;
import com.sami.familia.domain.event.MiembroAgregado;
import com.sami.familia.domain.exception.MaximoMiembrosExcedidoException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Agregado raiz del contexto Familia y SOS.
 *
 * <p>Protege sus invariantes: el nombre y el propietario son obligatorios y el
 * circulo familiar admite como maximo tres miembros (Mama, Papa, Hermano en el
 * prototipo). El consentimiento de ubicacion es explicito por miembro y puede
 * revocarse en cualquier momento (LOPDP). El agregado registra sus eventos de
 * dominio y la capa de aplicacion los publica despues de persistir.</p>
 *
 * <p>No depende de Spring, JPA ni de la base de datos.</p>
 */
public final class Familia {

    public static final int MAXIMO_MIEMBROS = 3;

    private final FamiliaId id;
    private final NombreFamilia nombre;
    private final Email propietario;
    private final List<Miembro> miembros;
    private final List<EventoDominio> eventos = new ArrayList<>();

    private Familia(FamiliaId id,
                    NombreFamilia nombre,
                    Email propietario,
                    List<Miembro> miembros) {
        this.id = Objects.requireNonNull(id, "El id de la familia es obligatorio");
        this.nombre = Objects.requireNonNull(nombre, "El nombre de la familia es obligatorio");
        this.propietario = Objects.requireNonNull(propietario,
                "El email del propietario es obligatorio");
        List<Miembro> iniciales = miembros == null ? List.of() : miembros;
        if (iniciales.size() > MAXIMO_MIEMBROS) {
            throw new MaximoMiembrosExcedidoException(
                    "Una familia puede tener como maximo " + MAXIMO_MIEMBROS + " miembros");
        }
        this.miembros = new ArrayList<>(iniciales);
    }

    /**
     * Fabrica de una familia nueva. Registra el evento FamiliaRegistrada.
     */
    public static Familia registrar(FamiliaId id, NombreFamilia nombre, Email propietario) {
        Familia familia = new Familia(id, nombre, propietario, List.of());
        familia.eventos.add(new FamiliaRegistrada(id, nombre, propietario, Instant.now()));
        return familia;
    }

    /**
     * Reconstruye una familia ya persistida. No genera eventos: la
     * rehidratacion no es un cambio de negocio.
     */
    public static Familia rehidratar(FamiliaId id,
                                     NombreFamilia nombre,
                                     Email propietario,
                                     List<Miembro> miembros) {
        return new Familia(id, nombre, propietario, miembros);
    }

    /**
     * Agrega un miembro al circulo familiar. Maximo tres miembros.
     * Registra el evento MiembroAgregado.
     */
    public void agregarMiembro(Miembro miembro) {
        Objects.requireNonNull(miembro, "El miembro es obligatorio");
        if (miembros.size() >= MAXIMO_MIEMBROS) {
            throw new MaximoMiembrosExcedidoException(
                    "Una familia puede tener como maximo " + MAXIMO_MIEMBROS + " miembros");
        }
        if (buscarMiembro(miembro.getId()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un miembro con ese id en la familia");
        }
        miembros.add(miembro);
        eventos.add(new MiembroAgregado(id, miembro.getId(), miembro.getNombre(), Instant.now()));
    }

    /**
     * Quita un miembro del circulo familiar. Si no existe, la operacion es
     * idempotente. Al quitarlo se revoca su acceso automaticamente.
     */
    public void eliminarMiembro(MiembroId miembroId) {
        Objects.requireNonNull(miembroId, "El id del miembro es obligatorio");
        miembros.removeIf(miembro -> miembro.getId().equals(miembroId));
    }

    /**
     * LOPDP: el miembro deja de compartir su ubicacion. Solo el primer cambio
     * genera ConsentimientoRevocado; revocar dos veces no duplica el evento.
     */
    public void revocarConsentimiento(MiembroId miembroId) {
        Miembro actual = exigirMiembro(miembroId);
        if (!actual.getConsentimiento().otorgado()) {
            return;
        }
        reemplazar(actual, actual.conConsentimiento(ConsentimientoUbicacion.revocado()));
        eventos.add(new ConsentimientoRevocado(id, miembroId, Instant.now()));
    }

    /** Vuelve a autorizar el uso de la ubicacion (la LOPDP lo permite). */
    public void otorgarConsentimiento(MiembroId miembroId) {
        Miembro actual = exigirMiembro(miembroId);
        if (actual.getConsentimiento().otorgado()) {
            return;
        }
        reemplazar(actual, actual.conConsentimiento(ConsentimientoUbicacion.concedido()));
    }

    /**
     * Actualiza la ultima ubicacion compartida. La frescura se deriva del
     * Instant, no se guarda como campo.
     */
    public void actualizarUbicacion(MiembroId miembroId, Coordenada coordenada, Instant momento) {
        Objects.requireNonNull(coordenada, "La coordenada es obligatoria");
        Objects.requireNonNull(momento, "La fecha de la ubicacion es obligatoria");
        Miembro actual = exigirMiembro(miembroId);
        if (!actual.getConsentimiento().otorgado()) {
            throw new IllegalArgumentException(
                    "El miembro revoco su consentimiento y no comparte ubicacion");
        }
        reemplazar(actual, actual.conUbicacion(coordenada, momento));
    }

    public Optional<Miembro> buscarMiembro(MiembroId miembroId) {
        Objects.requireNonNull(miembroId, "El id del miembro es obligatorio");
        return miembros.stream()
                .filter(miembro -> miembro.getId().equals(miembroId))
                .findFirst();
    }

    /** Copia inmutable de los miembros del circulo familiar. */
    public List<Miembro> miembros() {
        return List.copyOf(miembros);
    }

    /**
     * Destinatarios permitidos para el SOS masivo: solo quienes otorgaron el
     * consentimiento de ubicacion (LOPDP).
     */
    public List<Miembro> miembrosConConsentimiento() {
        return miembros.stream()
                .filter(miembro -> miembro.getConsentimiento().permiteCompartir())
                .toList();
    }

    /** Copia inmutable de los eventos pendientes de publicar. */
    public List<EventoDominio> eventosDominio() {
        return List.copyOf(eventos);
    }

    /** La aplicacion limpia los eventos una vez publicados. */
    public void limpiarEventos() {
        eventos.clear();
    }

    private Miembro exigirMiembro(MiembroId miembroId) {
        Objects.requireNonNull(miembroId, "El id del miembro es obligatorio");
        return buscarMiembro(miembroId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El miembro no pertenece a la familia"));
    }

    private void reemplazar(Miembro actual, Miembro nuevo) {
        int indice = miembros.indexOf(actual);
        miembros.set(indice, nuevo);
    }

    public FamiliaId getId() {
        return id;
    }

    public NombreFamilia getNombre() {
        return nombre;
    }

    public Email getPropietario() {
        return propietario;
    }
}
