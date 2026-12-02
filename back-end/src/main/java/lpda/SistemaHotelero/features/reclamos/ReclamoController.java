package lpda.SistemaHotelero.features.reclamos;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lpda.SistemaHotelero.features.reclamos.DTO.AsignacionReclamoRequestDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.CambioEstadoReclamoRequestDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.CambioPrioridadReclamoRequestDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.ReclamoRequestDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.ReclamoResponseDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.SeguimientoRequestDTO;
import lpda.SistemaHotelero.features.reclamos.enums.CategoriaReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.EstadoReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.PrioridadReclamo;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reclamos")
@RequiredArgsConstructor
public class ReclamoController {

    private final ReclamoService reclamoService;

    @PostMapping
    public ResponseEntity<ReclamoResponseDTO> crear(
            @Valid @RequestBody ReclamoRequestDTO dto
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(reclamoService.crear(dto));
    }

    @GetMapping
    public ResponseEntity<List<ReclamoResponseDTO>> listar(
            @RequestParam(required = false)
            EstadoReclamo estado,

            @RequestParam(required = false)
            PrioridadReclamo prioridad,

            @RequestParam(required = false)
            CategoriaReclamo categoria,

            @RequestParam(required = false)
            UUID idResponsable,

            @RequestParam(required = false)
            Boolean sinResponsable,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate hasta
    ) {
        return ResponseEntity.ok(
                reclamoService.listar(
                        estado,
                        prioridad,
                        categoria,
                        idResponsable,
                        sinResponsable,
                        desde,
                        hasta
                )
        );
    }

    @GetMapping("/{idExterno}")
    public ResponseEntity<ReclamoResponseDTO> buscarPorId(
            @PathVariable UUID idExterno
    ) {
        return ResponseEntity.ok(
                reclamoService.buscarPorId(idExterno)
        );
    }

    @PatchMapping("/{idExterno}/asignacion")
    public ResponseEntity<ReclamoResponseDTO> asignarResponsable(
            @PathVariable UUID idExterno,
            @Valid @RequestBody AsignacionReclamoRequestDTO dto
    ) {
        return ResponseEntity.ok(
                reclamoService.asignarResponsable(
                        idExterno,
                        dto
                )
        );
    }

    @PatchMapping("/{idExterno}/prioridad")
    public ResponseEntity<ReclamoResponseDTO> cambiarPrioridad(
            @PathVariable UUID idExterno,
            @Valid @RequestBody CambioPrioridadReclamoRequestDTO dto
    ) {
        return ResponseEntity.ok(
                reclamoService.cambiarPrioridad(
                        idExterno,
                        dto
                )
        );
    }

    @PatchMapping("/{idExterno}/estado")
    public ResponseEntity<ReclamoResponseDTO> cambiarEstado(
            @PathVariable UUID idExterno,
            @Valid @RequestBody CambioEstadoReclamoRequestDTO dto
    ) {
        return ResponseEntity.ok(
                reclamoService.cambiarEstado(
                        idExterno,
                        dto
                )
        );
    }

    @PostMapping("/{idExterno}/seguimientos")
    public ResponseEntity<ReclamoResponseDTO> agregarSeguimiento(
            @PathVariable UUID idExterno,
            @Valid @RequestBody SeguimientoRequestDTO dto
    ) {
        return ResponseEntity.ok(
                reclamoService.agregarSeguimiento(
                        idExterno,
                        dto
                )
        );
    }
}
