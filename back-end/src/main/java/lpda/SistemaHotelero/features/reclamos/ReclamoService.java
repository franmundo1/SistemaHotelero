package lpda.SistemaHotelero.features.reclamos;

import lpda.SistemaHotelero.exceptions.BadRequestException;
import lpda.SistemaHotelero.exceptions.ResourceNotFoundException;
import lpda.SistemaHotelero.features.huespedes.HuespedEntity;
import lpda.SistemaHotelero.features.huespedes.HuespedRepository;
import lpda.SistemaHotelero.features.reclamos.DTO.ReclamoRequestDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.ReclamoResponseDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.AsignacionReclamoRequestDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.CambioPrioridadReclamoRequestDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.SeguimientoRequestDTO;
import lpda.SistemaHotelero.features.usuarios.UsuarioRepository;
import lpda.SistemaHotelero.features.reclamos.enums.CategoriaReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.EstadoReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.PrioridadReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.TipoSeguimiento;
import lpda.SistemaHotelero.features.reservas.ReservaEntity;
import lpda.SistemaHotelero.features.reservas.ReservaRepository;
import lpda.SistemaHotelero.features.reclamos.DTO.CambioEstadoReclamoRequestDTO;
import lpda.SistemaHotelero.features.roles.enums.Rol;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReclamoService {

    private final ReclamoRepository reclamoRepository;
    private final ReclamoSeguimientoRepository seguimientoRepository;
    private final ReservaRepository reservaRepository;
    private final HuespedRepository huespedRepository;
    private final ReclamoMapper reclamoMapper;
    private final UsuarioRepository usuarioRepository;



    public ReclamoService(
            ReclamoRepository reclamoRepository,
            ReclamoSeguimientoRepository seguimientoRepository,
            ReservaRepository reservaRepository,
            HuespedRepository huespedRepository,
            UsuarioRepository usuarioRepository,
            ReclamoMapper reclamoMapper
    ) {
        this.reclamoRepository = reclamoRepository;
        this.seguimientoRepository = seguimientoRepository;
        this.reservaRepository = reservaRepository;
        this.huespedRepository = huespedRepository;
        this.usuarioRepository = usuarioRepository;
        this.reclamoMapper = reclamoMapper;
    }



    @Transactional
    public ReclamoResponseDTO crear(ReclamoRequestDTO dto) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado();

        ReservaEntity reserva = reservaRepository
                .findByIdExterno(dto.getIdReservaExterno())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reserva no encontrada"
                ));

        HuespedEntity huesped = huespedRepository
                .findByIdExterno(dto.getIdHuespedExterno())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Huésped no encontrado"
                ));

        validarReservaDelHuesped(reserva, huesped);
        validarEstadoReserva(reserva);

        ReclamoEntity reclamo = new ReclamoEntity();

        reclamo.setReserva(reserva);
        reclamo.setHuesped(huesped);
        reclamo.setUsuarioCreador(usuario);
        reclamo.setCategoria(dto.getCategoria());
        reclamo.setPrioridad(dto.getPrioridad());
        reclamo.setEstado(EstadoReclamo.REGISTRADO);
        reclamo.setDescripcion(dto.getDescripcion().trim());

        ReclamoEntity guardado = reclamoRepository.save(reclamo);

        registrarSeguimiento(
                guardado,
                usuario,
                TipoSeguimiento.CREACION,
                null,
                EstadoReclamo.REGISTRADO,
                "Reclamo registrado: " + dto.getDescripcion().trim()
        );

        return reclamoMapper.toResponseDTO(guardado);
    }

    @Transactional(readOnly = true)
    public List<ReclamoResponseDTO> listar(
            EstadoReclamo estado,
            PrioridadReclamo prioridad,
            CategoriaReclamo categoria,
            UUID idResponsable,
            Boolean sinResponsable,
            LocalDate desde,
            LocalDate hasta
    ) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado();

        Specification<ReclamoEntity> specification =
                Specification
                        .where(ReclamoSpecification.estadoEquals(estado))
                        .and(ReclamoSpecification.prioridadEquals(prioridad))
                        .and(ReclamoSpecification.categoriaEquals(categoria))
                        .and(ReclamoSpecification.responsableEquals(idResponsable))
                        .and(ReclamoSpecification.sinResponsable(sinResponsable))
                        .and(ReclamoSpecification.fechaDesde(desde))
                        .and(ReclamoSpecification.fechaHasta(hasta));

        if (!esAdmin(usuario) && !esRecepcionista(usuario)) {
            specification = specification.and(
                    ReclamoSpecification.asignadoAUsuario(
                            usuario.getIdUsuario()
                    )
            );
        }

        return reclamoRepository
                .findAll(
                        specification,
                        Sort.by(
                                Sort.Direction.DESC,
                                "fechaCreacion"
                        )
                )
                .stream()
                .map(reclamoMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReclamoResponseDTO buscarPorId(UUID idExterno) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado();

        ReclamoEntity reclamo = buscarReclamo(idExterno);

        validarPermisoDeConsulta(reclamo, usuario);

        return reclamoMapper.toResponseDTO(reclamo);
    }
    @Transactional
    public ReclamoResponseDTO asignarResponsable(
            UUID idReclamo,
            AsignacionReclamoRequestDTO dto
    ) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado();
        validarAdmin(usuario);

        ReclamoEntity reclamo = buscarReclamo(idReclamo);
        validarNoCerrado(reclamo);

        UsuarioEntity nuevoResponsable = usuarioRepository
                .findByIdExterno(dto.getIdResponsableExterno())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario responsable no encontrado"
                ));

        if (!Boolean.TRUE.equals(nuevoResponsable.getActivo())) {
            throw new BadRequestException(
                    "No se puede asignar un usuario inactivo"
            );
        }

        UsuarioEntity responsableAnterior =
                reclamo.getResponsable();

        if (responsableAnterior != null
                && responsableAnterior.getIdUsuario()
                .equals(nuevoResponsable.getIdUsuario())) {
            throw new BadRequestException(
                    "El usuario seleccionado ya es responsable del reclamo"
            );
        }

        TipoSeguimiento tipo =
                responsableAnterior == null
                        ? TipoSeguimiento.ASIGNACION
                        : TipoSeguimiento.REASIGNACION;

        String comentario;

        if (responsableAnterior == null) {
            comentario =
                    "Responsable asignado: "
                            + nombreCompleto(nuevoResponsable);
        } else {
            comentario =
                    "Responsable reasignado de "
                            + nombreCompleto(responsableAnterior)
                            + " a "
                            + nombreCompleto(nuevoResponsable);
        }

        reclamo.setResponsable(nuevoResponsable);
        reclamoRepository.save(reclamo);

        registrarSeguimiento(
                reclamo,
                usuario,
                tipo,
                null,
                null,
                comentario
        );

        return reclamoMapper.toResponseDTO(reclamo);
    }

    @Transactional
    public ReclamoResponseDTO cambiarPrioridad(
            UUID idReclamo,
            CambioPrioridadReclamoRequestDTO dto
    ) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado();
        validarAdmin(usuario);

        ReclamoEntity reclamo = buscarReclamo(idReclamo);
        validarNoCerrado(reclamo);

        PrioridadReclamo prioridadAnterior =
                reclamo.getPrioridad();

        if (prioridadAnterior == dto.getPrioridad()) {
            throw new BadRequestException(
                    "El reclamo ya tiene la prioridad indicada"
            );
        }

        reclamo.setPrioridad(dto.getPrioridad());
        reclamoRepository.save(reclamo);

        registrarSeguimiento(
                reclamo,
                usuario,
                TipoSeguimiento.CAMBIO_PRIORIDAD,
                null,
                null,
                "Prioridad cambiada de "
                        + prioridadAnterior
                        + " a "
                        + dto.getPrioridad()
        );

        return reclamoMapper.toResponseDTO(reclamo);
    }

    @Transactional
    public ReclamoResponseDTO agregarSeguimiento(
            UUID idReclamo,
            SeguimientoRequestDTO dto
    ) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado();

        ReclamoEntity reclamo = buscarReclamo(idReclamo);

        validarResponsableOAdmin(reclamo, usuario);
        validarNoCerrado(reclamo);

        if (reclamo.getEstado() != EstadoReclamo.EN_TRATAMIENTO) {
            throw new BadRequestException(
                    "Solo se pueden registrar avances cuando el reclamo está en tratamiento"
            );
        }

        registrarSeguimiento(
                reclamo,
                usuario,
                TipoSeguimiento.COMENTARIO,
                null,
                null,
                dto.getComentario().trim()
        );

        return reclamoMapper.toResponseDTO(reclamo);
    }

    @Transactional
    public ReclamoResponseDTO cambiarEstado(
            UUID idReclamo,
            CambioEstadoReclamoRequestDTO dto
    ) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado();
        ReclamoEntity reclamo = buscarReclamo(idReclamo);

        validarNoCerrado(reclamo);

        EstadoReclamo estadoAnterior = reclamo.getEstado();
        EstadoReclamo estadoNuevo = dto.getNuevoEstado();

        if (estadoAnterior == estadoNuevo) {
            throw new BadRequestException(
                    "El reclamo ya se encuentra en el estado indicado"
            );
        }

        validarTransicionDeEstado(
                reclamo,
                estadoAnterior,
                estadoNuevo
        );

        validarPermisoCambioEstado(
                reclamo,
                usuario,
                estadoNuevo
        );

        TipoSeguimiento tipo =
                obtenerTipoSeguimiento(
                        estadoAnterior,
                        estadoNuevo
                );


        if (estadoNuevo == EstadoReclamo.CERRADO) {
            boolean tieneSolucion =
                    seguimientoRepository
                            .existsByReclamo_IdReclamoAndTipo(
                                    reclamo.getIdReclamo(),
                                    TipoSeguimiento.SOLUCION
                            );

            if (!tieneSolucion) {
                throw new BadRequestException(
                        "No se puede cerrar el reclamo sin una solución registrada"
                );
            }
        }

        reclamo.setEstado(estadoNuevo);
        reclamoRepository.save(reclamo);

        registrarSeguimiento(
                reclamo,
                usuario,
                tipo,
                estadoAnterior,
                estadoNuevo,
                dto.getDetalle().trim()
        );

        return reclamoMapper.toResponseDTO(reclamo);
    }

    private ReclamoEntity buscarReclamo(UUID idExterno) {
        return reclamoRepository
                .findByIdExterno(idExterno)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reclamo no encontrado"
                ));
    }

    private void validarReservaDelHuesped(
            ReservaEntity reserva,
            HuespedEntity huesped
    ) {
        UUID idHuespedReserva =
                reserva.getHuesped().getIdExterno();

        if (!idHuespedReserva.equals(huesped.getIdExterno())) {
            throw new BadRequestException(
                    "La reserva seleccionada no pertenece al huésped indicado"
            );
        }
    }

    private void validarEstadoReserva(ReservaEntity reserva) {
        String estado = reserva.getEstado();

        boolean estadoPermitido =
                "EN_CURSO".equalsIgnoreCase(estado)
                        || "FINALIZADA".equalsIgnoreCase(estado);

        if (!estadoPermitido) {
            throw new BadRequestException(
                    "Solo se pueden registrar reclamos de reservas en curso o finalizadas"
            );
        }
    }

    private void validarPermisoDeConsulta(
            ReclamoEntity reclamo,
            UsuarioEntity usuario
    ) {
        if (esAdmin(usuario) || esRecepcionista(usuario)) {
            return;
        }

        UsuarioEntity responsable = reclamo.getResponsable();

        boolean esResponsable =
                responsable != null
                        && responsable.getIdUsuario()
                        .equals(usuario.getIdUsuario());

        if (!esResponsable) {
            throw new AccessDeniedException(
                    "No tenés permiso para consultar este reclamo"
            );
        }
    }

    private void registrarSeguimiento(
            ReclamoEntity reclamo,
            UsuarioEntity usuario,
            TipoSeguimiento tipo,
            EstadoReclamo estadoAnterior,
            EstadoReclamo estadoNuevo,
            String comentario
    ) {
        ReclamoSeguimientoEntity seguimiento =
                new ReclamoSeguimientoEntity();

        seguimiento.setReclamo(reclamo);
        seguimiento.setUsuario(usuario);
        seguimiento.setTipo(tipo);
        seguimiento.setEstadoAnterior(estadoAnterior);
        seguimiento.setEstadoNuevo(estadoNuevo);
        seguimiento.setComentario(comentario);

        seguimientoRepository.save(seguimiento);
        reclamo.getSeguimientos().add(seguimiento);

        reclamo.setFechaActualizacion(LocalDateTime.now());
        reclamoRepository.save(reclamo);
    }
    private void validarAdmin(UsuarioEntity usuario) {
        if (!esAdmin(usuario)) {
            throw new AccessDeniedException(
                    "Solo un administrador puede realizar esta operación"
            );
        }
    }

    private void validarResponsableOAdmin(
            ReclamoEntity reclamo,
            UsuarioEntity usuario
    ) {
        if (esAdmin(usuario)) {
            return;
        }

        UsuarioEntity responsable = reclamo.getResponsable();

        boolean esResponsable =
                responsable != null
                        && responsable.getIdUsuario()
                        .equals(usuario.getIdUsuario());

        if (!esResponsable) {
            throw new AccessDeniedException(
                    "Solo el responsable o un administrador puede modificar el reclamo"
            );
        }
    }

    private void validarNoCerrado(ReclamoEntity reclamo) {
        if (reclamo.getEstado() == EstadoReclamo.CERRADO) {
            throw new BadRequestException(
                    "No se puede modificar un reclamo cerrado"
            );
        }
    }

    private void validarTransicionDeEstado(
            ReclamoEntity reclamo,
            EstadoReclamo estadoAnterior,
            EstadoReclamo estadoNuevo
    ) {
        boolean transicionValida = false;

        if (estadoAnterior == EstadoReclamo.REGISTRADO
                && estadoNuevo == EstadoReclamo.EN_TRATAMIENTO) {
            transicionValida = true;

            if (reclamo.getResponsable() == null) {
                throw new BadRequestException(
                        "Debe asignarse un responsable antes de iniciar el tratamiento"
                );
            }
        }

        if (estadoAnterior == EstadoReclamo.EN_TRATAMIENTO
                && estadoNuevo == EstadoReclamo.RESUELTO) {
            transicionValida = true;
        }

        if (estadoAnterior == EstadoReclamo.RESUELTO
                && estadoNuevo == EstadoReclamo.EN_TRATAMIENTO) {
            transicionValida = true;
        }

        if (estadoAnterior == EstadoReclamo.RESUELTO
                && estadoNuevo == EstadoReclamo.CERRADO) {
            transicionValida = true;
        }

        if (!transicionValida) {
            throw new BadRequestException(
                    "No se permite cambiar el reclamo de "
                            + estadoAnterior
                            + " a "
                            + estadoNuevo
            );
        }
    }

    private void validarPermisoCambioEstado(
            ReclamoEntity reclamo,
            UsuarioEntity usuario,
            EstadoReclamo estadoNuevo
    ) {

        if (estadoNuevo == EstadoReclamo.CERRADO) {
            if (!esAdmin(usuario) && !esRecepcionista(usuario)) {
                throw new AccessDeniedException(
                        "Solo recepción o administración pueden cerrar el reclamo"
                );
            }

            return;
        }


        validarResponsableOAdmin(reclamo, usuario);
    }

    private TipoSeguimiento obtenerTipoSeguimiento(
            EstadoReclamo estadoAnterior,
            EstadoReclamo estadoNuevo
    ) {
        if (estadoAnterior == EstadoReclamo.EN_TRATAMIENTO
                && estadoNuevo == EstadoReclamo.RESUELTO) {
            return TipoSeguimiento.SOLUCION;
        }

        if (estadoAnterior == EstadoReclamo.RESUELTO
                && estadoNuevo == EstadoReclamo.EN_TRATAMIENTO) {
            return TipoSeguimiento.REAPERTURA;
        }

        if (estadoNuevo == EstadoReclamo.CERRADO) {
            return TipoSeguimiento.RESPUESTA_HUESPED;
        }

        return TipoSeguimiento.CAMBIO_ESTADO;
    }

    private String nombreCompleto(UsuarioEntity usuario) {
        return usuario.getNombre() + " " + usuario.getApellido();
    }

    private UsuarioEntity obtenerUsuarioAutenticado() {
        return (UsuarioEntity) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();
    }

    private boolean esAdmin(UsuarioEntity usuario) {
        return usuario.getRoles()
                .stream()
                .anyMatch(rol ->
                        rol.getNombre() == Rol.ROLE_ADMIN
                );
    }

    private boolean esRecepcionista(UsuarioEntity usuario) {
        return usuario.getRoles()
                .stream()
                .anyMatch(rol ->
                        rol.getNombre() == Rol.ROLE_RECEPCIONISTA
                );
    }
}
