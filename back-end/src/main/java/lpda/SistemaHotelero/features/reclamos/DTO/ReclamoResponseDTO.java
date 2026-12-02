package lpda.SistemaHotelero.features.reclamos.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lpda.SistemaHotelero.features.reclamos.enums.CategoriaReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.EstadoReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.PrioridadReclamo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReclamoResponseDTO {

    private UUID idExterno;

    private UUID idReservaExterno;

    private UUID idHuespedExterno;
    private String huesped;

    private String numeroHabitacion;

    private UUID idUsuarioCreador;
    private String usuarioCreador;

    private UUID idResponsable;
    private String responsable;

    private CategoriaReclamo categoria;
    private PrioridadReclamo prioridad;
    private EstadoReclamo estado;

    private String descripcion;

    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;

    private List<ReclamoSeguimientoResponseDTO> seguimientos;
}