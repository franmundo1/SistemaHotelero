package lpda.SistemaHotelero.features.reservas;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lpda.SistemaHotelero.features.habitaciones.HabitacionEntity;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "reservas_habitaciones")
@Getter @Setter
public class ReservaHabitacionEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "id_reserva", nullable = false)
    private ReservaEntity reserva;
    @ManyToOne(optional = false) @JoinColumn(name = "id_habitacion", nullable = false)
    private HabitacionEntity habitacion;
    @ManyToOne @JoinColumn(name = "id_usuario")
    private UsuarioEntity usuario;
    @Column(nullable = false) private LocalDate fechaEntrada;
    @Column(nullable = false) private LocalDate fechaSalida;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal precioPorNoche;
    @Column(nullable = false) private boolean trasladoConfirmado;
}
