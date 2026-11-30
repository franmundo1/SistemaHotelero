package lpda.SistemaHotelero.features.reservas;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/reservas/{id}/extension")
@RequiredArgsConstructor
public class ExtensionController {
    private final ExtensionService servicio;
    public record Confirmacion(@NotNull LocalDate fechaSalidaActual, @NotNull LocalDate fechaSalida,
                               @NotBlank String numeroHabitacion, @NotNull BigDecimal precioPorNoche) {}

    @GetMapping
    public ExtensionService.Simulacion simular(@PathVariable UUID id, @RequestParam LocalDate fechaSalida) {
        return servicio.simular(id, fechaSalida);
    }
    @GetMapping("/periodos")
    public List<ExtensionService.Periodo> periodos(@PathVariable UUID id) { return servicio.listar(id); }
    @PostMapping
    public void confirmar(@PathVariable UUID id, @Valid @RequestBody Confirmacion dto,
                          @AuthenticationPrincipal UsuarioEntity usuario) {
        servicio.confirmar(id, dto.fechaSalidaActual(), dto.fechaSalida(), dto.numeroHabitacion(), dto.precioPorNoche(), usuario);
    }
    @PostMapping("/traslado")
    public void traslado(@PathVariable UUID id) { servicio.trasladar(id); }
}
