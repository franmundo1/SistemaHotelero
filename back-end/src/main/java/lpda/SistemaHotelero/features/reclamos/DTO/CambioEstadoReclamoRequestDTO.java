package lpda.SistemaHotelero.features.reclamos.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lpda.SistemaHotelero.features.reclamos.enums.EstadoReclamo;

@Getter
@Setter
public class CambioEstadoReclamoRequestDTO {

    @NotNull(message = "El nuevo estado es obligatorio")
    private EstadoReclamo nuevoEstado;

    @NotBlank(message = "Debe indicar el detalle del cambio")
    private String detalle;
}