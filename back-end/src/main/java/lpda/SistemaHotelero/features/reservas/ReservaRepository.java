package lpda.SistemaHotelero.features.reservas;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

@Repository
public interface ReservaRepository extends JpaRepository<ReservaEntity, Long> {

    Optional<ReservaEntity> findByIdExterno(UUID idExterno);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ReservaEntity> findLockedByIdExterno(UUID idExterno);

    boolean existsByIdExterno(UUID idExterno);

    List<ReservaEntity> findAllByOrderByFechaCreacionDescIdReservaDesc();

    @Query("""
        SELECT COUNT(r) > 0
        FROM ReservaEntity r
        WHERE r.habitacion.idHabitacion = :idHabitacion
        AND NOT EXISTS (SELECT p.id FROM ReservaHabitacionEntity p WHERE p.reserva = r)
        AND r.estado NOT IN ('CANCELADA', 'FINALIZADA')
        AND :fechaEntrada < r.fechaSalida
        AND :fechaSalida > r.fechaEntrada
        """)
    boolean existsReservaSolapada(
            @Param("idHabitacion") Long idHabitacion,
            @Param("fechaEntrada") LocalDate fechaEntrada,
            @Param("fechaSalida") LocalDate fechaSalida
    );

    @Query("""
        SELECT COUNT(p) > 0 FROM ReservaHabitacionEntity p
        WHERE p.habitacion.idHabitacion = :idHabitacion
        AND (:idReserva IS NULL OR p.reserva.idReserva <> :idReserva)
        AND p.reserva.estado NOT IN ('CANCELADA', 'FINALIZADA')
        AND :entrada < p.fechaSalida AND :salida > p.fechaEntrada
        """)
    boolean existePeriodoSolapado(@Param("idHabitacion") Long habitacion, @Param("idReserva") Long reserva,
            @Param("entrada") LocalDate entrada, @Param("salida") LocalDate salida);

    @Query("SELECT COUNT(p) > 0 FROM ReservaHabitacionEntity p WHERE p.reserva.idReserva = :id")
    boolean tienePeriodos(@Param("id") Long id);

    @Query("""
    SELECT COUNT(r) > 0
    FROM ReservaEntity r
    WHERE r.habitacion.idHabitacion = :idHabitacion
    AND NOT EXISTS (SELECT p.id FROM ReservaHabitacionEntity p WHERE p.reserva = r)
    AND r.idReserva <> :idReservaActual
    AND r.estado NOT IN ('CANCELADA', 'FINALIZADA')
    AND :fechaEntrada < r.fechaSalida
    AND :fechaSalida > r.fechaEntrada
    """)
    boolean existsReservaSolapadaExcluyendoReservaActual(
            @Param("idHabitacion") Long idHabitacion,
            @Param("idReservaActual") Long idReservaActual,
            @Param("fechaEntrada") LocalDate fechaEntrada,
            @Param("fechaSalida") LocalDate fechaSalida
    );
    @Query("""
    SELECT COUNT(r) > 0
    FROM ReservaEntity r
    WHERE r.estado NOT IN ('CANCELADA', 'FINALIZADA')
    AND (r.habitacion.idHabitacion = :idHabitacion OR EXISTS (
      SELECT p.id FROM ReservaHabitacionEntity p WHERE p.reserva = r AND p.habitacion.idHabitacion = :idHabitacion
    ))
    """)
    boolean existsReservaActivaOFutura(@Param("idHabitacion") Long idHabitacion);

    List<ReservaEntity> findByEstadoIgnoreCase(String estado);

    long countByEstadoIgnoreCase(String estado);

    List<ReservaEntity> findByFechaEntradaBetween(LocalDate desde, LocalDate hasta);

    @Query("""
        SELECT r FROM ReservaEntity r WHERE r.estado <> 'CANCELADA'
        AND r.fechaEntrada <= :hasta AND r.fechaSalida > :desde
        """)
    List<ReservaEntity> findReservasConNochesEnPeriodo(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
