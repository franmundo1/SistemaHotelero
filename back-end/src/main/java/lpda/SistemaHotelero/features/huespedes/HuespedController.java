package lpda.SistemaHotelero.features.huespedes;

import lpda.SistemaHotelero.features.huespedes.DTO.BajaHuespedResponseDTO;

import jakarta.validation.Valid;
import lpda.SistemaHotelero.features.acompanantes.AcompananteResponseDTO;
import lpda.SistemaHotelero.features.huespedes.DTO.HuespedRequestDTO;
import lpda.SistemaHotelero.features.huespedes.DTO.HuespedResponseDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;

@Controller
@RestController
@RequestMapping("/api/huespedes")
@Tag(
        name = "Huéspedes",
        description = "Gestión de huéspedes registrados en el sistema hotelero"
)
public class HuespedController {

    private final HuespedService huespedService;

    public HuespedController(HuespedService huespedService) {
        this.huespedService = huespedService;
    }
    @Operation(
            summary = "Buscar huéspedes",
            description = "Obtiene huéspedes registrados permitiendo filtrar por nombre y DNI"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Consulta realizada correctamente")
    })
    @GetMapping
    public ResponseEntity<List<HuespedResponseDTO>> obtenerHuesped(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String dni) {


        return ResponseEntity.ok(huespedService.buscarConFiltros(nombre,dni));
    }

    @Operation(
            summary = "Listar todos los huéspedes",
            description = "Obtiene huéspedes activos e inactivos para consultar reservas históricas"
    )
    @GetMapping("/todos")
    public ResponseEntity<List<HuespedResponseDTO>> listarTodos() {
        return ResponseEntity.ok(huespedService.listarTodos());
    }

    @Operation(
            summary = "Buscar huésped por ID",
            description = "Obtiene la información de un huésped utilizando su identificador externo"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Huésped encontrado"),
            @ApiResponse(responseCode = "404", description = "Huésped no encontrado")
    })
    @GetMapping("/{idExterno}")
    public ResponseEntity<HuespedResponseDTO> getById(
            @PathVariable UUID idExterno){
        return ResponseEntity.ok(huespedService.getById(idExterno)
        );
    }
    @Operation(
            summary = "Registrar huésped",
            description = "Crea un nuevo huésped en el sistema"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Huésped registrado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos")
    })
    @PostMapping
    public ResponseEntity<HuespedResponseDTO> registrar(@Valid @RequestBody HuespedRequestDTO request) {
       HuespedResponseDTO respons = huespedService.guardarHuesped(request);
       return ResponseEntity.status(HttpStatus.CREATED).body(respons);
    }
    @Operation(
            summary = "Actualizar huésped",
            description = "Actualiza los datos de un huésped utilizando su identificador externo"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Huésped actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "Huésped no encontrado")
    })
    @PutMapping("/{idExterno}")
    public ResponseEntity<HuespedResponseDTO> actualizar(
            @PathVariable UUID idExterno,
            @Valid @RequestBody HuespedRequestDTO request) {
        return ResponseEntity.ok(huespedService.actualizarHuesped(idExterno, request));
    }
    @Operation(
            summary = "Eliminar huésped",
            description = "Elimina un huésped utilizando su identificador externo"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Huésped eliminado (FISICA) o dado de baja (LOGICA)"),
            @ApiResponse(responseCode = "404", description = "Huésped no encontrado"),
            @ApiResponse(responseCode = "409", description = "Tiene una reserva confirmada o en curso")
    })
    @DeleteMapping("/{idExterno}")
    public ResponseEntity<BajaHuespedResponseDTO> delete(
            @PathVariable UUID idExterno)
    {
        return ResponseEntity.ok(huespedService.delete(idExterno));
    }

}
