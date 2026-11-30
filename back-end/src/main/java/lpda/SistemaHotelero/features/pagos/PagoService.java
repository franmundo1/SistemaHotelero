package lpda.SistemaHotelero.features.pagos;

import lombok.RequiredArgsConstructor;
import lpda.SistemaHotelero.exceptions.BadRequestException;
import lpda.SistemaHotelero.exceptions.ResourceNotFoundException;
import lpda.SistemaHotelero.features.reservas.ReservaEntity;
import lpda.SistemaHotelero.features.reservas.ReservaRepository;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import lpda.SistemaHotelero.features.usuarios.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import lpda.SistemaHotelero.features.consumos.ConsumoService;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
@RequiredArgsConstructor
public class PagoService {

    private final PagoRepository pagoRepository;
    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PagoMapper pagoMapper;
    private final ConsumoService consumoService;

    @Transactional
    public PagoResponseDTO registrarPago(PagoRequestDTO dto) {
        ReservaEntity reserva = reservaRepository.findLockedByIdExterno(dto.getIdReserva())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reserva no encontrada con ID: " + dto.getIdReserva()));

        UsuarioEntity usuario = (UsuarioEntity) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if ("FINAL".equals(dto.getTipoPago()) &&
                pagoRepository.existsByReserva_IdExternoAndTipoPago(dto.getIdReserva(), "FINAL")) {
            throw new BadRequestException(
                    "Ya existe un pago FINAL registrado para la reserva con ID: " + dto.getIdReserva());
        }

        String estadoReserva = reserva.getEstado();
        if ("CANCELADA".equals(estadoReserva) || "FINALIZADA".equals(estadoReserva)) {
            throw new BadRequestException(
                    "No se puede registrar un pago para una reserva en estado: " + estadoReserva);
        }

        BigDecimal pagado = pagoRepository.findByReserva_IdExterno(dto.getIdReserva()).stream()
                .map(PagoEntity::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal saldo = reserva.getTotalEstadia().add(consumoService.calcularTotalConsumosPorReserva(dto.getIdReserva())).subtract(pagado);
        if (dto.getMonto() == null || dto.getMonto().compareTo(BigDecimal.ZERO) <= 0 || dto.getMonto().compareTo(saldo) != 0) {
            throw new BadRequestException("El monto debe coincidir con el saldo pendiente: " + saldo);
        }

        PagoEntity pago = pagoMapper.toEntity(dto, reserva, usuario);
        PagoEntity guardado = pagoRepository.save(pago);
        return pagoMapper.toResponse(guardado);
    }

    @Transactional(readOnly = true)
    public List<PagoResponseDTO> obtenerTodos() {
        return pagoRepository.findAll()
                .stream()
                .map(pagoMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PagoResponseDTO> obtenerPagosPorReserva(UUID idReserva) {
        if (!reservaRepository.existsByIdExterno(idReserva)) {
            throw new ResourceNotFoundException("Reserva no encontrada con ID: " + idReserva);
        }
        return pagoRepository.findByReserva_IdExterno(idReserva)
                .stream()
                .map(pagoMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PagoResponseDTO> obtenerPagosPorUsuario(UUID idUsuario) {
        if (!usuarioRepository.existsByIdExterno(idUsuario)) {
            throw new ResourceNotFoundException("Usuario no encontrado con ID: " + idUsuario);
        }
        return pagoRepository.findByUsuario_IdExterno(idUsuario)
                .stream()
                .map(pagoMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PagoResponseDTO obtenerPorIdExterno(UUID idExterno) {
        PagoEntity pago = pagoRepository.findByIdExterno(idExterno)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pago no encontrado con ID externo: " + idExterno));
        return pagoMapper.toResponse(pago);
    }
}
