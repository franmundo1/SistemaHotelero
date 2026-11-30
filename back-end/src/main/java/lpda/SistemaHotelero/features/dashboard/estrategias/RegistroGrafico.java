package lpda.SistemaHotelero.features.dashboard.estrategias;

import lpda.SistemaHotelero.features.consumos.ConsumoEntity;
import lpda.SistemaHotelero.features.pagos.PagoEntity;
import lpda.SistemaHotelero.features.reservas.ReservaEntity;
import lpda.SistemaHotelero.features.habitaciones.HabitacionEntity;

import java.math.BigDecimal;

// Un dato que aporta una metrica: la reserva de origen, el pago o consumo si corresponde, y su valor
public record RegistroGrafico(ReservaEntity reserva, PagoEntity pago, ConsumoEntity consumo, BigDecimal valor,
                              HabitacionEntity habitacion, boolean sinHabitacion) {
    public RegistroGrafico(ReservaEntity reserva, PagoEntity pago, ConsumoEntity consumo, BigDecimal valor) {
        this(reserva, pago, consumo, valor, reserva.getHabitacion(), false);
    }
}
