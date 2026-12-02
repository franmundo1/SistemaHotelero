package lpda.SistemaHotelero.features.habitaciones;

import lpda.SistemaHotelero.features.habitaciones.enums.EstadoLimpieza;
import lpda.SistemaHotelero.features.habitaciones.enums.EstadoOcupacion;
import lpda.SistemaHotelero.features.habitaciones.enums.TipoHabitacion;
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
public interface HabitacionRepository extends JpaRepository<HabitacionEntity, Long> {

    Optional<HabitacionEntity> findByNumero(String numero);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<HabitacionEntity> findLockedByNumero(String numero);

    boolean existsByNumero(String numero);

    Optional<HabitacionEntity> findByIdExterno(UUID idExterno);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<HabitacionEntity> findLockedByIdExterno(UUID idExterno);

    boolean existsByIdExterno(UUID idExterno);

    void deleteByIdExterno(UUID idExterno);

    @Query("""
        SELECT h FROM HabitacionEntity h
        WHERE (:numero IS NULL OR h.numero = :numero)
        AND(:tipo IS NULL OR h.tipo = :tipo)
        AND (:capacidad IS NULL OR h.capacidad >= :capacidad)
        AND (:estadoOcupacion IS NULL OR h.estadoOcupacion = :estadoOcupacion)
        AND (:estadoLimpieza IS NULL OR h.estadoLimpieza = :estadoLimpieza)
        AND (:activa IS NULL OR h.activa = :activa)
        """)
    List<HabitacionEntity> filtrarHabitaciones(
            @Param("numero") String numero,
            @Param("tipo") TipoHabitacion tipo,
            @Param("capacidad") Integer capacidad,
            @Param("estadoOcupacion") EstadoOcupacion estadoOcupacion,
            @Param("estadoLimpieza") EstadoLimpieza estadoLimpieza,
            @Param("activa") Boolean activa
    );

    List<HabitacionEntity> findByEstadoLimpieza(EstadoLimpieza estadoLimpieza);

    List<HabitacionEntity> findByActivaTrueAndEstadoLimpiezaInOrderByNumeroAsc(List<EstadoLimpieza> estados);

    List<HabitacionEntity> findByActivaTrue();

    long countByActivaTrueAndEstadoOcupacion(EstadoOcupacion estadoOcupacion);

    long countByActivaTrueAndEstadoLimpieza(EstadoLimpieza estadoLimpieza);

    long countByActivaTrue();

    @Query("""
    SELECT h FROM HabitacionEntity h
    WHERE h.activa = true
    AND h.estadoOcupacion <> 'MANTENIMIENTO'
    AND (:fechaEntrada > :hoy OR (h.estadoLimpieza = 'LIMPIA' AND h.estadoOcupacion = 'DISPONIBLE'))
    AND h.idHabitacion NOT IN (
        SELECT r.habitacion.idHabitacion
        FROM ReservaEntity r
        WHERE r.estado NOT IN ('CANCELADA', 'FINALIZADA')
        AND NOT EXISTS (SELECT p.id FROM ReservaHabitacionEntity p WHERE p.reserva = r)
        AND :fechaEntrada < r.fechaSalida
        AND :fechaSalida > r.fechaEntrada
    )
    AND NOT EXISTS (SELECT p.id FROM ReservaHabitacionEntity p WHERE p.habitacion = h
        AND p.reserva.estado NOT IN ('CANCELADA', 'FINALIZADA')
        AND :fechaEntrada < p.fechaSalida AND :fechaSalida > p.fechaEntrada)
    """)
    List<HabitacionEntity> findDisponiblesPorRangoDeFechas(
            @Param("fechaEntrada") LocalDate fechaEntrada,
            @Param("fechaSalida") LocalDate fechaSalida,
            @Param("hoy") LocalDate hoy
    );

    default List<HabitacionEntity> findDisponiblesPorRangoDeFechas(LocalDate fechaEntrada, LocalDate fechaSalida) {
        return findDisponiblesPorRangoDeFechas(fechaEntrada, fechaSalida, LocalDate.now());
    }

}
