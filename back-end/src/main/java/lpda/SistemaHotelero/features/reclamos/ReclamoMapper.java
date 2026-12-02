package lpda.SistemaHotelero.features.reclamos;

import lpda.SistemaHotelero.features.reclamos.DTO.ReclamoResponseDTO;
import lpda.SistemaHotelero.features.reclamos.DTO.ReclamoSeguimientoResponseDTO;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ReclamoMapper {

    public ReclamoResponseDTO toResponseDTO(ReclamoEntity reclamo) {
        if (reclamo == null) {
            return null;
        }

        UsuarioEntity responsable = reclamo.getResponsable();

        List<ReclamoSeguimientoResponseDTO> seguimientos =
                reclamo.getSeguimientos()
                        .stream()
                        .map(this::toSeguimientoResponseDTO)
                        .toList();

        return ReclamoResponseDTO.builder()
                .idExterno(reclamo.getIdExterno())

                .idReservaExterno(
                        reclamo.getReserva().getIdExterno()
                )

                .idHuespedExterno(
                        reclamo.getHuesped().getIdExterno()
                )
                .huesped(nombreCompleto(reclamo.getHuesped().getNombre(),
                        reclamo.getHuesped().getApellido()))

                .numeroHabitacion(
                        reclamo.getReserva().getHabitacion().getNumero()
                )

                .idUsuarioCreador(
                        reclamo.getUsuarioCreador().getIdExterno()
                )
                .usuarioCreador(
                        nombreCompleto(
                                reclamo.getUsuarioCreador().getNombre(),
                                reclamo.getUsuarioCreador().getApellido()
                        )
                )

                .idResponsable(
                        responsable != null
                                ? responsable.getIdExterno()
                                : null
                )
                .responsable(
                        responsable != null
                                ? nombreCompleto(
                                responsable.getNombre(),
                                responsable.getApellido()
                        )
                                : null
                )

                .categoria(reclamo.getCategoria())
                .prioridad(reclamo.getPrioridad())
                .estado(reclamo.getEstado())
                .descripcion(reclamo.getDescripcion())

                .fechaCreacion(reclamo.getFechaCreacion())
                .fechaActualizacion(reclamo.getFechaActualizacion())

                .seguimientos(seguimientos)
                .build();
    }

    public ReclamoSeguimientoResponseDTO toSeguimientoResponseDTO(
            ReclamoSeguimientoEntity seguimiento
    ) {
        if (seguimiento == null) {
            return null;
        }

        return ReclamoSeguimientoResponseDTO.builder()
                .idExterno(seguimiento.getIdExterno())
                .tipo(seguimiento.getTipo())
                .estadoAnterior(seguimiento.getEstadoAnterior())
                .estadoNuevo(seguimiento.getEstadoNuevo())
                .comentario(seguimiento.getComentario())

                .idUsuarioExterno(
                        seguimiento.getUsuario().getIdExterno()
                )
                .usuario(
                        nombreCompleto(
                                seguimiento.getUsuario().getNombre(),
                                seguimiento.getUsuario().getApellido()
                        )
                )

                .fechaCreacion(seguimiento.getFechaCreacion())
                .build();
    }

    private String nombreCompleto(String nombre, String apellido) {
        return nombre + " " + apellido;
    }
}