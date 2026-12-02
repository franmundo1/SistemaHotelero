package lpda.SistemaHotelero.features.reclamos.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lpda.SistemaHotelero.features.reclamos.enums.CategoriaReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.PrioridadReclamo;

import java.util.UUID;

@Getter
@Setter
public class ReclamoRequestDTO {

    @NotNull(message = "El huésped es obligatorio")
    private UUID idHuespedExterno;

    @NotNull(message = "La reserva es obligatoria")
    private UUID idReservaExterno;

    @NotNull(message = "La categoría es obligatoria")
    private CategoriaReclamo categoria;

    @NotNull(message = "La prioridad es obligatoria")
    private PrioridadReclamo prioridad;

    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;
}