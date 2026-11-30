package lpda.SistemaHotelero.features.dashboard.estrategias;

import lombok.RequiredArgsConstructor;
import lpda.SistemaHotelero.features.dashboard.GraficoRequestDTO;
import lpda.SistemaHotelero.features.dashboard.enums.TipoAgrupacion;
import lpda.SistemaHotelero.features.dashboard.enums.TipoMetrica;
import lpda.SistemaHotelero.features.reservas.ReservaRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class NochesMetrica implements MetricaStrategy {

    private final ReservaRepository reservaRepository;
    private final HabitacionesGrafico habitacionesGrafico;

    @Override
    public TipoMetrica tipo() {
        return TipoMetrica.NOCHES_VENDIDAS;
    }

    @Override
    public Set<TipoAgrupacion> agrupacionesValidas() {
        return Set.of(TipoAgrupacion.HABITACION, TipoAgrupacion.TIPO_HABITACION, TipoAgrupacion.CANAL);
    }

    // Noches vendidas: las reservas canceladas no cuentan
    @Override
    public List<PuntoDato> calcular(GraficoRequestDTO consulta, AgrupacionStrategy agrupacion) {
        List<RegistroGrafico> registros = reservaRepository.findReservasConNochesEnPeriodo(consulta.getFechaDesde(), consulta.getFechaHasta())
                .stream()
                .filter(reserva -> !"CANCELADA".equalsIgnoreCase(reserva.getEstado()))
                .flatMap(reserva -> (habitacionesGrafico.agrupaHabitacion(agrupacion)
                        ? habitacionesGrafico.porReserva(reserva, agrupacion, true, consulta.getFechaDesde(), consulta.getFechaHasta())
                        : List.of(new RegistroGrafico(reserva, null, null,
                        habitacionesGrafico.contarNoches(reserva.getFechaEntrada(), reserva.getFechaSalida(), consulta.getFechaDesde(), consulta.getFechaHasta())))).stream())
                .toList();

        return PuntoDato.agrupar(registros, agrupacion);
    }
}
