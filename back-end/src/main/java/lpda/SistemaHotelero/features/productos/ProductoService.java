package lpda.SistemaHotelero.features.productos;

import lombok.RequiredArgsConstructor;
import lpda.SistemaHotelero.exceptions.BadRequestException;
import lpda.SistemaHotelero.exceptions.ResourceNotFoundException;
import lpda.SistemaHotelero.features.productos.DTO.ProductoRequestDTO;
import lpda.SistemaHotelero.features.productos.DTO.ProductoResponseDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final ProductoMapper productoMapper;
    private final IngresoStockRepository ingresoStockRepository;

    @Transactional
    public ProductoResponseDTO crear(ProductoRequestDTO dto) {
        if (productoRepository.existsByNombreIgnoreCase(dto.getNombre())) {
            throw new BadRequestException("Ya existe un producto con el nombre: " + dto.getNombre());
        }

        ProductoEntity producto = productoMapper.toEntity(dto);
        ProductoEntity guardado = productoRepository.save(producto);

        return productoMapper.toResponseDTO(guardado);
    }

    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> listar() {
        return productoRepository.findByActivoTrue()
                .stream()
                .map(productoMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> listarAdministracion() {
        return productoRepository.findAll().stream().map(productoMapper::toResponseDTO).toList();
    }

    @Transactional
    public ProductoResponseDTO ingresarStock(UUID idExterno, int cantidad, UsuarioEntity usuario) {
        if (cantidad <= 0) throw new BadRequestException("La cantidad debe ser mayor a cero");
        ProductoEntity producto = buscarParaActualizar(idExterno);
        if (!Boolean.TRUE.equals(producto.getActivo())) throw new BadRequestException("El producto no está activo");
        if ((long) producto.getStock() + cantidad > Integer.MAX_VALUE) throw new BadRequestException("La cantidad supera el stock permitido");
        producto.setStock(producto.getStock() + cantidad);
        IngresoStockEntity ingreso = new IngresoStockEntity();
        ingreso.setProducto(producto);
        ingreso.setUsuario(usuario);
        ingreso.setCantidad(cantidad);
        ingresoStockRepository.save(ingreso);
        return productoMapper.toResponseDTO(producto);
    }

    @Transactional(readOnly = true)
    public ProductoResponseDTO buscarPorIdExterno(UUID idExterno) {
        return productoMapper.toResponseDTO(buscarEntityPorIdExterno(idExterno));
    }

    @Transactional
    public ProductoResponseDTO actualizar(UUID idExterno, ProductoRequestDTO dto) {
        return actualizarProducto(idExterno, dto, true);
    }

    @Transactional
    public ProductoResponseDTO actualizarDatos(UUID idExterno, ProductoRequestDTO dto) {
        return actualizarProducto(idExterno, dto, false);
    }

    private ProductoResponseDTO actualizarProducto(UUID idExterno, ProductoRequestDTO dto, boolean incluirStock) {
        ProductoEntity producto = buscarParaActualizar(idExterno);

        productoRepository.findAll()
                .stream()
                .filter(p -> p.getNombre().equalsIgnoreCase(dto.getNombre()))
                .filter(p -> !p.getIdProducto().equals(producto.getIdProducto()))
                .findFirst()
                .ifPresent(p -> {
                    throw new BadRequestException("Ya existe otro producto con el nombre: " + dto.getNombre());
                });

        producto.setNombre(dto.getNombre());
        producto.setCategoria(dto.getCategoria());
        producto.setPrecio(dto.getPrecio());
        if (incluirStock) {
            producto.setStock(dto.getStock());
            producto.setActivo(dto.getActivo() != null ? dto.getActivo() : true);
        }

        ProductoEntity actualizado = productoRepository.save(producto);

        return productoMapper.toResponseDTO(actualizado);
    }

    @Transactional
    public ProductoResponseDTO cambiarActivo(UUID idExterno, Boolean activo) {
        ProductoEntity producto = buscarParaActualizar(idExterno);

        producto.setActivo(activo);

        return productoMapper.toResponseDTO(productoRepository.save(producto));
    }

    @Transactional
    public void eliminar(UUID idExterno) {
        ProductoEntity producto = buscarParaActualizar(idExterno);

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new BadRequestException("El producto ya se encuentra inactivo");
        }

        producto.setActivo(false);
        productoRepository.save(producto);
    }

    public ProductoEntity buscarEntityPorIdExterno(UUID idExterno) {
        return productoRepository.findByIdExterno(idExterno)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con ID externo: " + idExterno));
    }

    public ProductoEntity buscarParaActualizar(UUID idExterno) {
        return productoRepository.findLockedByIdExterno(idExterno)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con ID externo: " + idExterno));
    }
}
