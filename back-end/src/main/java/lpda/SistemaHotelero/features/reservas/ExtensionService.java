package lpda.SistemaHotelero.features.reservas;

import lombok.RequiredArgsConstructor;
import lpda.SistemaHotelero.exceptions.BadRequestException;
import lpda.SistemaHotelero.exceptions.ResourceNotFoundException;
import lpda.SistemaHotelero.features.canalesReservas.TipoCanal;
import lpda.SistemaHotelero.features.habitaciones.*;
import lpda.SistemaHotelero.features.habitaciones.enums.*;
import lpda.SistemaHotelero.features.consumos.ConsumoService;
import lpda.SistemaHotelero.features.pagos.PagoRepository;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.math.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ExtensionService {
    private final ReservaRepository reservas;
    private final ReservaHabitacionRepository periodos;
    private final HabitacionRepository habitaciones;
    private final ConsumoService consumos;
    private final PagoRepository pagos;

    public record Opcion(String numero, String tipo, int capacidad, BigDecimal precioPorNoche,
                         BigDecimal diferenciaPorNoche, BigDecimal adicional, BigDecimal totalEstadia, BigDecimal saldoPendiente) {}
    public record Simulacion(LocalDate salidaActual, LocalDate salidaNueva, long noches,
                             Opcion actual, List<Opcion> alternativas) {}
    public record Periodo(String habitacion, LocalDate entrada, LocalDate salida,
                          BigDecimal precioPorNoche, boolean trasladoConfirmado) {}

    private ReservaEntity reserva(UUID id, boolean bloquear) {
        return (bloquear ? reservas.findLockedByIdExterno(id) : reservas.findByIdExterno(id))
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada"));
    }

    private void validar(ReservaEntity r, LocalDate fecha) {
        if (!"CONFIRMADA".equalsIgnoreCase(r.getEstado()) && !"EN_CURSO".equalsIgnoreCase(r.getEstado()))
            throw new BadRequestException("Solo se pueden extender reservas confirmadas o en curso");
        if (fecha == null || !fecha.isAfter(r.getFechaSalida()))
            throw new BadRequestException("La nueva salida debe ser posterior a la salida actual");
        if (r.getFechaSalida().isBefore(LocalDate.now()))
            throw new BadRequestException("No se puede extender una reserva cuya salida ya pasó");
    }

    private BigDecimal precio(HabitacionEntity h, ReservaEntity r) {
        return (r.getCanalReserva().getTipo() == TipoCanal.BOOKING ? h.getPrecioPorNoche().multiply(new BigDecimal("1.20")) : h.getPrecioPorNoche()).setScale(2, RoundingMode.HALF_UP);
    }

    private boolean libre(HabitacionEntity h, ReservaEntity r, LocalDate entrada, LocalDate salida) {
        // Las reservas viejas tienen una habitacion; las extendidas tienen periodos.
        return !reservas.existsReservaSolapadaExcluyendoReservaActual(h.getIdHabitacion(), r.getIdReserva(), entrada, salida)
                && !reservas.existePeriodoSolapado(h.getIdHabitacion(), r.getIdReserva(), entrada, salida);
    }

    private Opcion opcion(HabitacionEntity h, HabitacionEntity actual, ReservaEntity r, long noches, BigDecimal deudaExtra) {
        BigDecimal tarifa = precio(h, r);
        BigDecimal adicional = tarifa.multiply(BigDecimal.valueOf(noches));
        BigDecimal total = r.getTotalEstadia().add(adicional);
        return new Opcion(h.getNumero(), h.getTipo().name(), h.getCapacidad(), tarifa, tarifa.subtract(precio(actual, r)), adicional, total, total.add(deudaExtra));
    }

    @Transactional(readOnly = true)
    public Simulacion simular(UUID id, LocalDate fecha) {
        ReservaEntity r = reserva(id, false);
        validar(r, fecha);
        List<ReservaHabitacionEntity> existentes = periodos.findByReservaIdReservaOrderByFechaEntradaAsc(r.getIdReserva());
        HabitacionEntity actual = existentes.isEmpty() ? r.getHabitacion() : existentes.get(existentes.size() - 1).getHabitacion();
        long noches = ChronoUnit.DAYS.between(r.getFechaSalida(), fecha);
        BigDecimal abonado = pagos.findByReserva_IdExterno(id).stream().map(p -> p.getMonto()).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal deudaExtra = consumos.calcularTotalConsumosPorReserva(id).subtract(abonado);
        Opcion misma = Boolean.TRUE.equals(actual.getActiva()) && actual.getEstadoOcupacion() != EstadoOcupacion.MANTENIMIENTO
                && libre(actual, r, r.getFechaSalida(), fecha) ? opcion(actual, actual, r, noches, deudaExtra) : null;
        List<Opcion> alternativas = misma != null ? List.of() : habitaciones.findByActivaTrue().stream()
                .filter(h -> !h.getIdHabitacion().equals(actual.getIdHabitacion()) && h.getCapacidad() >= r.getCantidadPersonas())
                .filter(h -> h.getEstadoOcupacion() != EstadoOcupacion.MANTENIMIENTO && libre(h, r, r.getFechaSalida(), fecha))
                .sorted(Comparator.comparing((HabitacionEntity h) -> h.getTipo() != actual.getTipo()).thenComparing(HabitacionEntity::getNumero))
                .map(h -> opcion(h, actual, r, noches, deudaExtra)).toList();
        return new Simulacion(r.getFechaSalida(), fecha, noches, misma, alternativas);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void confirmar(UUID id, LocalDate salidaActual, LocalDate salida, String numero, BigDecimal precioEsperado, UsuarioEntity usuario) {
        ReservaEntity r = reserva(id, true);
        if (!r.getFechaSalida().equals(salidaActual)) throw new BadRequestException("La reserva cambió. Volvé a consultar la disponibilidad");
        validar(r, salida);
        List<ReservaHabitacionEntity> lista = periodos.findByReservaIdReservaOrderByFechaEntradaAsc(r.getIdReserva());
        HabitacionEntity anterior = lista.isEmpty() ? r.getHabitacion() : lista.get(lista.size() - 1).getHabitacion();
        HabitacionEntity elegida = habitaciones.findLockedByNumero(numero).orElseThrow(() -> new ResourceNotFoundException("Habitación no encontrada"));
        if (precioEsperado == null || precio(elegida, r).compareTo(precioEsperado) != 0)
            throw new BadRequestException("La tarifa cambió. Volvé a consultar la disponibilidad");
        if (!Boolean.TRUE.equals(elegida.getActiva()) || elegida.getEstadoOcupacion() == EstadoOcupacion.MANTENIMIENTO || elegida.getCapacidad() < r.getCantidadPersonas())
            throw new BadRequestException("La habitación elegida no está habilitada o no tiene capacidad suficiente");
        if (!libre(elegida, r, r.getFechaSalida(), salida)) throw new BadRequestException("La habitación ya no está disponible para esas fechas");
        if (!elegida.getIdHabitacion().equals(anterior.getIdHabitacion()) && Boolean.TRUE.equals(anterior.getActiva())
                && anterior.getEstadoOcupacion() != EstadoOcupacion.MANTENIMIENTO && libre(anterior, r, r.getFechaSalida(), salida))
            throw new BadRequestException("La habitación actual está disponible; debe extenderse en ella");
        if (lista.isEmpty()) {
            // Guardamos el tramo original la primera vez que se extiende.
            ReservaHabitacionEntity original = new ReservaHabitacionEntity();
            original.setReserva(r); original.setHabitacion(anterior); original.setFechaEntrada(r.getFechaEntrada()); original.setFechaSalida(r.getFechaSalida());
            long nochesOriginales = ChronoUnit.DAYS.between(r.getFechaEntrada(), r.getFechaSalida());
            original.setPrecioPorNoche(r.getTotalEstadia().divide(BigDecimal.valueOf(nochesOriginales), 2, RoundingMode.HALF_UP));
            original.setTrasladoConfirmado(true); periodos.save(original);
        }
        ReservaHabitacionEntity nuevo = new ReservaHabitacionEntity();
        nuevo.setReserva(r); nuevo.setHabitacion(elegida); nuevo.setUsuario(usuario); nuevo.setFechaEntrada(r.getFechaSalida()); nuevo.setFechaSalida(salida);
        nuevo.setPrecioPorNoche(precio(elegida, r));
        nuevo.setTrasladoConfirmado(elegida.getIdHabitacion().equals(anterior.getIdHabitacion()));
        periodos.save(nuevo);
        r.setTotalEstadia(r.getTotalEstadia().add(nuevo.getPrecioPorNoche().multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(r.getFechaSalida(), salida)))));
        r.setFechaSalida(salida);
    }

    @Transactional(readOnly = true)
    public List<Periodo> listar(UUID id) {
        ReservaEntity r = reserva(id, false);
        return periodos.findByReservaIdReservaOrderByFechaEntradaAsc(r.getIdReserva()).stream()
                .map(p -> new Periodo(p.getHabitacion().getNumero(), p.getFechaEntrada(), p.getFechaSalida(), p.getPrecioPorNoche(), p.isTrasladoConfirmado())).toList();
    }

    @Transactional
    public void trasladar(UUID id) {
        ReservaEntity r = reserva(id, true);
        if (!"EN_CURSO".equalsIgnoreCase(r.getEstado())) throw new BadRequestException("El traslado requiere una reserva en curso");
        ReservaHabitacionEntity siguiente = periodos.findByReservaIdReservaOrderByFechaEntradaAsc(r.getIdReserva()).stream()
                .filter(p -> !p.isTrasladoConfirmado()).findFirst().orElseThrow(() -> new BadRequestException("No hay traslados pendientes"));
        if (!LocalDate.now().equals(siguiente.getFechaEntrada())) throw new BadRequestException("El traslado solo puede confirmarse en la fecha prevista");
        HabitacionEntity anterior = habitaciones.findLockedByNumero(r.getHabitacion().getNumero()).orElseThrow();
        HabitacionEntity nueva = habitaciones.findLockedByNumero(siguiente.getHabitacion().getNumero()).orElseThrow();
        if (!Boolean.TRUE.equals(nueva.getActiva()) || nueva.getEstadoOcupacion() != EstadoOcupacion.DISPONIBLE || nueva.getEstadoLimpieza() != EstadoLimpieza.LIMPIA)
            throw new BadRequestException("La habitación de destino debe estar activa, limpia y disponible");
        anterior.setEstadoOcupacion(EstadoOcupacion.DISPONIBLE); anterior.setEstadoLimpieza(EstadoLimpieza.SUCIA);
        nueva.setEstadoOcupacion(EstadoOcupacion.OCUPADA); r.setHabitacion(nueva); siguiente.setTrasladoConfirmado(true);
    }
}
