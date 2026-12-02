package lpda.SistemaHotelero.features.reclamos;

import lpda.SistemaHotelero.features.reclamos.enums.CategoriaReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.EstadoReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.PrioridadReclamo;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class ReclamoSpecification {

    public static Specification<ReclamoEntity> estadoEquals(
            EstadoReclamo estado
    ) {
        return (root, query, cb) ->
                estado == null
                        ? cb.conjunction()
                        : cb.equal(root.get("estado"), estado);
    }

    public static Specification<ReclamoEntity> prioridadEquals(
            PrioridadReclamo prioridad
    ) {
        return (root, query, cb) ->
                prioridad == null
                        ? cb.conjunction()
                        : cb.equal(root.get("prioridad"), prioridad);
    }

    public static Specification<ReclamoEntity> categoriaEquals(
            CategoriaReclamo categoria
    ) {
        return (root, query, cb) ->
                categoria == null
                        ? cb.conjunction()
                        : cb.equal(root.get("categoria"), categoria);
    }

    public static Specification<ReclamoEntity> responsableEquals(
            UUID idResponsable
    ) {
        return (root, query, cb) ->
                idResponsable == null
                        ? cb.conjunction()
                        : cb.equal(
                        root.get("responsable").get("idExterno"),
                        idResponsable
                );
    }

    public static Specification<ReclamoEntity> sinResponsable(
            Boolean sinResponsable
    ) {
        return (root, query, cb) ->
                Boolean.TRUE.equals(sinResponsable)
                        ? cb.isNull(root.get("responsable"))
                        : cb.conjunction();
    }

    public static Specification<ReclamoEntity> asignadoAUsuario(
            Long idUsuario
    ) {
        return (root, query, cb) ->
                cb.equal(
                        root.get("responsable").get("idUsuario"),
                        idUsuario
                );
    }

    public static Specification<ReclamoEntity> fechaDesde(
            LocalDate desde
    ) {
        return (root, query, cb) -> {
            if (desde == null) {
                return cb.conjunction();
            }

            LocalDateTime inicio = desde.atStartOfDay();

            return cb.greaterThanOrEqualTo(
                    root.get("fechaCreacion"),
                    inicio
            );
        };
    }

    public static Specification<ReclamoEntity> fechaHasta(
            LocalDate hasta
    ) {
        return (root, query, cb) -> {
            if (hasta == null) {
                return cb.conjunction();
            }

            LocalDateTime inicioDiaSiguiente =
                    hasta.plusDays(1).atStartOfDay();

            return cb.lessThan(
                    root.get("fechaCreacion"),
                    inicioDiaSiguiente
            );
        };
    }
}
