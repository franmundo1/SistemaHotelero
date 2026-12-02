package lpda.SistemaHotelero.features.reclamos;

import lpda.SistemaHotelero.features.reclamos.enums.EstadoReclamo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReclamoRepository
        extends JpaRepository<ReclamoEntity, Long>,
        JpaSpecificationExecutor<ReclamoEntity> {

    Optional<ReclamoEntity> findByIdExterno(UUID idExterno);

    boolean existsByIdExterno(UUID idExterno);

    List<ReclamoEntity> findAllByOrderByFechaCreacionDesc();

    List<ReclamoEntity>
    findByResponsable_IdExternoOrderByFechaCreacionDesc(UUID idResponsable);

    List<ReclamoEntity>
    findByResponsableIsNullOrderByFechaCreacionDesc();

    boolean existsByResponsable_IdUsuarioAndEstadoNot(
            Long idUsuario,
            EstadoReclamo estado
    );
}