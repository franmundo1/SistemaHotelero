package lpda.SistemaHotelero.features.reclamos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import lpda.SistemaHotelero.features.reclamos.enums.TipoSeguimiento;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReclamoSeguimientoRepository
        extends JpaRepository<ReclamoSeguimientoEntity, Long> {

    Optional<ReclamoSeguimientoEntity> findByIdExterno(UUID idExterno);

    List<ReclamoSeguimientoEntity>
    findByReclamo_IdExternoOrderByFechaCreacionAsc(UUID idReclamo);

    boolean existsByReclamo_IdReclamoAndTipo(
            Long idReclamo,
            TipoSeguimiento tipo
    );
}