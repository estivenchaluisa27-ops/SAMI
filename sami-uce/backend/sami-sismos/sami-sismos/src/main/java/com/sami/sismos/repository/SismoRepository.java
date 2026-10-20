package com.sami.sismos.repository;

import com.sami.sismos.model.Sismo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SismoRepository extends JpaRepository<Sismo, Long> {

    Optional<Sismo> findByIdUsgs(String idUsgs);

    /** Sismos ocurridos después de cierta fecha, del más reciente al más antiguo. */
    List<Sismo> findByTiempoAfterOrderByTiempoDesc(Instant desde);
}
