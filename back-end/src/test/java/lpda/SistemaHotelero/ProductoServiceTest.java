package lpda.SistemaHotelero;

import lpda.SistemaHotelero.exceptions.BadRequestException;
import lpda.SistemaHotelero.features.productos.*;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ProductoServiceTest {
    private ProductoEntity producto;
    private IngresoStockEntity ingreso;
    private final ProductoRepository productos = (ProductoRepository) Proxy.newProxyInstance(
            ProductoRepository.class.getClassLoader(), new Class[]{ProductoRepository.class},
            (proxy, metodo, args) -> {
                if (metodo.getName().equals("findLockedByIdExterno")) return Optional.ofNullable(producto);
                throw new UnsupportedOperationException(metodo.getName());
            });
    private final IngresoStockRepository ingresos = (IngresoStockRepository) Proxy.newProxyInstance(
            IngresoStockRepository.class.getClassLoader(), new Class[]{IngresoStockRepository.class},
            (proxy, metodo, args) -> {
                if (metodo.getName().equals("save")) return ingreso = (IngresoStockEntity) args[0];
                throw new UnsupportedOperationException(metodo.getName());
            });
    private final ProductoService servicio = new ProductoService(productos, new ProductoMapper(), ingresos);

    @Test
    void sumaStockYRegistraElUsuario() {
        producto = ProductoEntity.builder().stock(5).activo(true).build();
        UsuarioEntity usuario = new UsuarioEntity();
        servicio.ingresarStock(UUID.randomUUID(), 12, usuario);
        assertEquals(17, producto.getStock());
        assertEquals(12, ingreso.getCantidad());
        assertSame(usuario, ingreso.getUsuario());
        assertSame(producto, ingreso.getProducto());
    }

    @Test
    void noAgregaStockAUnProductoInactivo() {
        producto = ProductoEntity.builder().stock(5).activo(false).build();
        assertThrows(BadRequestException.class, () -> servicio.ingresarStock(UUID.randomUUID(), 3, new UsuarioEntity()));
        assertEquals(5, producto.getStock());
        assertNull(ingreso);
    }

    @Test
    void rechazaCantidadCero() {
        assertThrows(BadRequestException.class, () -> servicio.ingresarStock(UUID.randomUUID(), 0, new UsuarioEntity()));
        assertNull(ingreso);
    }
}
