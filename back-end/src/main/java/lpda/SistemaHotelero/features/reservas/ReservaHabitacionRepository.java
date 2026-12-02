package lpda.SistemaHotelero.features.reservas;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReservaHabitacionRepository extends JpaRepository<ReservaHabitacionEntity, Long> {
    List<ReservaHabitacionEntity> findByReservaIdReservaOrderByFechaEntradaAsc(Long idReserva);
}
