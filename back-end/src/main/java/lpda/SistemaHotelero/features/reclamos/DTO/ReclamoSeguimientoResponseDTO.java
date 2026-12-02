package lpda.SistemaHotelero.features.reclamos.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lpda.SistemaHotelero.features.reclamos.enums.EstadoReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.TipoSeguimiento;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReclamoSeguimientoResponseDTO {

    private UUID idExterno;

    private TipoSeguimiento tipo;

    private EstadoReclamo estadoAnterior;
    private EstadoReclamo estadoNuevo;

    private String comentario;

    private UUID idUsuarioExterno;
    private String usuario;

    private LocalDateTime fechaCreacion;
}