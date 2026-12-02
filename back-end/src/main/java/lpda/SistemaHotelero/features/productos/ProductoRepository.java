package lpda.SistemaHotelero.features.productos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

@Repository
public interface ProductoRepository extends JpaRepository<ProductoEntity, Long> {

    Optional<ProductoEntity> findByIdExterno(UUID idExterno);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProductoEntity> findLockedByIdExterno(UUID idExterno);

    boolean existsByIdExterno(UUID idExterno);

    List<ProductoEntity> findByActivoTrue();

    boolean existsByNombreIgnoreCase(String nombre);

    long countByActivoTrue();
}
