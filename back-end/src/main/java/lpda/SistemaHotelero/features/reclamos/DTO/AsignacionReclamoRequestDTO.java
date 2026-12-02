package lpda.SistemaHotelero.features.reclamos.DTO;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class AsignacionReclamoRequestDTO {

    @NotNull(message = "El responsable es obligatorio")
    private UUID idResponsableExterno;
}