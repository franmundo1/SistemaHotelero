package lpda.SistemaHotelero.features.productos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import java.time.LocalDateTime;

@Entity
@Table(name = "ingresos_stock")
@Getter
@Setter
public class IngresoStockEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_producto", nullable = false)
    private ProductoEntity producto;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private UsuarioEntity usuario;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();
}
