package lpda.SistemaHotelero.features.reclamos.DTO;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lpda.SistemaHotelero.features.reclamos.enums.PrioridadReclamo;

@Getter
@Setter
public class CambioPrioridadReclamoRequestDTO {

    @NotNull(message = "La prioridad es obligatoria")
    private PrioridadReclamo prioridad;
}