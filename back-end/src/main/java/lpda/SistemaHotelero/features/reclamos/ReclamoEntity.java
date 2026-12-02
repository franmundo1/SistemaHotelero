package lpda.SistemaHotelero.features.reclamos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lpda.SistemaHotelero.features.huespedes.HuespedEntity;
import lpda.SistemaHotelero.features.reclamos.enums.CategoriaReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.EstadoReclamo;
import lpda.SistemaHotelero.features.reclamos.enums.PrioridadReclamo;
import lpda.SistemaHotelero.features.reservas.ReservaEntity;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "reclamos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReclamoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reclamo")
    private Long idReclamo;

    @Column(name = "id_externo", nullable = false, unique = true, length = 36)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID idExterno;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_reserva", nullable = false)
    private ReservaEntity reserva;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_huesped", nullable = false)
    private HuespedEntity huesped;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario_creador", nullable = false)
    private UsuarioEntity usuarioCreador;

    @ManyToOne
    @JoinColumn(name = "id_usuario_responsable")
    private UsuarioEntity responsable;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CategoriaReclamo categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PrioridadReclamo prioridad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoReclamo estado;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @OneToMany(
            mappedBy = "reclamo",
            cascade = CascadeType.ALL,
            orphanRemoval = false
    )
    @OrderBy("fechaCreacion ASC")
    private List<ReclamoSeguimientoEntity> seguimientos = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (idExterno == null) {
            idExterno = UUID.randomUUID();
        }

        if (estado == null) {
            estado = EstadoReclamo.REGISTRADO;
        }

        if (prioridad == null) {
            prioridad = PrioridadReclamo.MEDIA;
        }

        fechaCreacion = LocalDateTime.now();
        fechaActualizacion = fechaCreacion;
    }

    @PreUpdate
    public void preUpdate() {
        fechaActualizacion = LocalDateTime.now();
    }
}