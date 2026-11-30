package lpda.SistemaHotelero.features.dashboard.estrategias;

import lombok.RequiredArgsConstructor;
import lpda.SistemaHotelero.features.dashboard.enums.TipoAgrupacion;
import lpda.SistemaHotelero.features.habitaciones.HabitacionEntity;
import lpda.SistemaHotelero.features.reservas.ReservaEntity;
import lpda.SistemaHotelero.features.reservas.ReservaHabitacionEntity;
import lpda.SistemaHotelero.features.reservas.ReservaHabitacionRepository;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@RequiredArgsConstructor
public class HabitacionesGrafico {
    private final ReservaHabitacionRepository periodos;

    public boolean agrupaHabitacion(AgrupacionStrategy agrupacion) {
        return agrupacion.tipo() == TipoAgrupacion.HABITACION || agrupacion.tipo() == TipoAgrupacion.TIPO_HABITACION;
    }

    public List<RegistroGrafico> porReserva(ReservaEntity reserva, AgrupacionStrategy agrupacion, boolean noches, LocalDate desde, LocalDate hasta) {
        List<ReservaHabitacionEntity> lista = periodos.findByReservaIdReservaOrderByFechaEntradaAsc(reserva.getIdReserva());
        if (lista.isEmpty()) {
            BigDecimal valor = noches ? contarNoches(reserva.getFechaEntrada(), reserva.getFechaSalida(), desde, hasta) : BigDecimal.ONE;
            return List.of(new RegistroGrafico(reserva, null, null, valor));
        }
        List<RegistroGrafico> resultado = new ArrayList<>();
        Set<String> categorias = new HashSet<>();
        for (ReservaHabitacionEntity tramo : lista) {
            HabitacionEntity habitacion = tramo.getHabitacion();
            String clave = agrupacion.tipo() == TipoAgrupacion.HABITACION ? habitacion.getNumero() : habitacion.getTipo().name();
            if (!noches && !categorias.add(clave)) continue;
            BigDecimal valor = noches ? contarNoches(tramo.getFechaEntrada(), tramo.getFechaSalida(), desde, hasta) : BigDecimal.ONE;
            if (valor.signum() == 0) continue;
            resultado.add(new RegistroGrafico(reserva, null, null, valor, habitacion, false));
        }
        return resultado;
    }

    public BigDecimal contarNoches(LocalDate entrada, LocalDate salida, LocalDate desde, LocalDate hasta) {
        LocalDate inicio = entrada.isAfter(desde) ? entrada : desde;
        LocalDate limite = hasta.plusDays(1);
        LocalDate fin = salida.isBefore(limite) ? salida : limite;
        return BigDecimal.valueOf(Math.max(0, ChronoUnit.DAYS.between(inicio, fin)));
    }

    public RegistroGrafico pago(RegistroGrafico registro) {
        List<ReservaHabitacionEntity> lista = periodos.findByReservaIdReservaOrderByFechaEntradaAsc(registro.reserva().getIdReserva());
        long habitacionesDistintas = lista.stream().map(p -> p.getHabitacion().getIdHabitacion()).distinct().count();
        if (habitacionesDistintas > 1) {
            return new RegistroGrafico(registro.reserva(), registro.pago(), null, registro.valor(), null, true);
        }
        HabitacionEntity habitacion = lista.isEmpty() ? registro.reserva().getHabitacion() : lista.get(0).getHabitacion();
        return new RegistroGrafico(registro.reserva(), registro.pago(), null, registro.valor(), habitacion, false);
    }

    public RegistroGrafico consumo(RegistroGrafico registro) {
        List<ReservaHabitacionEntity> lista = periodos.findByReservaIdReservaOrderByFechaEntradaAsc(registro.reserva().getIdReserva());
        if (lista.isEmpty()) return registro;
        LocalDate fecha = registro.consumo().getFechaConsumo().toLocalDate();
        for (int i = 0; i < lista.size(); i++) {
            ReservaHabitacionEntity tramo = lista.get(i);
            if (!fecha.isBefore(tramo.getFechaEntrada()) && fecha.isBefore(tramo.getFechaSalida())) {
                boolean cambioEseDia = i > 0 && fecha.equals(tramo.getFechaEntrada())
                        && !tramo.getHabitacion().getIdHabitacion().equals(lista.get(i - 1).getHabitacion().getIdHabitacion());
                boolean incierto = cambioEseDia || !tramo.isTrasladoConfirmado();
                return new RegistroGrafico(registro.reserva(), null, registro.consumo(), registro.valor(), incierto ? null : tramo.getHabitacion(), incierto);
            }
        }
        return new RegistroGrafico(registro.reserva(), null, registro.consumo(), registro.valor(), null, true);
    }
}
