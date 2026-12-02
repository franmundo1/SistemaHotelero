package lpda.SistemaHotelero.features.reclamos.DTO;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SeguimientoRequestDTO {

    @NotBlank(message = "El comentario es obligatorio")
    private String comentario;
}