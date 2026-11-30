package lpda.SistemaHotelero;

import jakarta.persistence.EntityManager;
import lpda.SistemaHotelero.exceptions.BadRequestException;
import lpda.SistemaHotelero.features.canalesReservas.*;
import lpda.SistemaHotelero.features.habitaciones.*;
import lpda.SistemaHotelero.features.habitaciones.enums.*;
import lpda.SistemaHotelero.features.huespedes.HuespedEntity;
import lpda.SistemaHotelero.features.reservas.*;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import lpda.SistemaHotelero.features.checkIn.CheckInEntity;
import lpda.SistemaHotelero.features.checkOut.CheckOutService;
import lpda.SistemaHotelero.features.checkOut.Dto.CheckOutRequestDTO;
import lpda.SistemaHotelero.features.consumos.ConsumoEntity;
import lpda.SistemaHotelero.features.pagos.PagoEntity;
import lpda.SistemaHotelero.features.productos.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.transaction.TransactionalTestExecutionListener;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:extensiones;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=", "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "jwt.secret=MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI="
})
@Transactional
@TestExecutionListeners({DependencyInjectionTestExecutionListener.class, TransactionalTestExecutionListener.class})
class ExtensionReservaTest {
    @Autowired EntityManager em;
    @Autowired ExtensionService extension;
    @Autowired ReservaRepository reservas;
    @Autowired HabitacionRepository habitaciones;
    @Autowired ReservaHabitacionRepository periodos;
    @Autowired CheckOutService checkout;

    private HabitacionEntity habitacion(String numero, int precio) {
        HabitacionEntity h = HabitacionEntity.builder().numero(numero).tipo(TipoHabitacion.DOBLE).capacidad(2)
                .precioPorNoche(BigDecimal.valueOf(precio)).estadoOcupacion(EstadoOcupacion.DISPONIBLE)
                .estadoLimpieza(EstadoLimpieza.LIMPIA).activa(true).build();
        em.persist(h); return h;
    }
    private ReservaEntity reserva(HabitacionEntity h, LocalDate entrada, LocalDate salida) {
        HuespedEntity huesped = new HuespedEntity(); huesped.setNombre("Ana"); huesped.setApellido("Perez"); huesped.setDni(java.util.UUID.randomUUID().toString()); em.persist(huesped);
        UsuarioEntity usuario = new UsuarioEntity(); usuario.setNombre("Juan"); usuario.setApellido("Perez"); usuario.setEmail(java.util.UUID.randomUUID()+"@hotel.com"); usuario.setPassword("clave"); em.persist(usuario);
        CanalReservaEntity canal = new CanalReservaEntity(); canal.setTipo(TipoCanal.HOTEL); em.persist(canal);
        ReservaEntity r = new ReservaEntity(); r.setHabitacion(h); r.setHuesped(huesped); r.setUsuarioCreador(usuario); r.setCanalReserva(canal);
        r.setFechaEntrada(entrada); r.setFechaSalida(salida); r.setCantidadPersonas(1); r.setEstado("CONFIRMADA");
        r.setTotalEstadia(BigDecimal.valueOf(100)); r.setAnticipo(BigDecimal.ZERO); em.persist(r); em.flush(); return r;
    }

    @Test
    void extensionConCambioMantieneUnaReservaYBloqueaLaHabitacionNueva() {
        LocalDate hoy = LocalDate.now();
        HabitacionEntity original = habitacion("101", 100); HabitacionEntity alternativa = habitacion("102", 150);
        ReservaEntity r = reserva(original, hoy, hoy.plusDays(1));
        reserva(original, hoy.plusDays(1), hoy.plusDays(3));

        var simulacion = extension.simular(r.getIdExterno(), hoy.plusDays(3));
        assertNull(simulacion.actual());
        assertEquals("102", simulacion.alternativas().get(0).numero());
        extension.confirmar(r.getIdExterno(), hoy.plusDays(1), hoy.plusDays(3), "102", BigDecimal.valueOf(150), r.getUsuarioCreador());
        em.flush(); em.clear();

        ReservaEntity actualizada = reservas.findByIdExterno(r.getIdExterno()).orElseThrow();
        assertEquals(0, new BigDecimal("400.00").compareTo(actualizada.getTotalEstadia()));
        assertEquals("101", actualizada.getHabitacion().getNumero());
        assertEquals(2, periodos.findByReservaIdReservaOrderByFechaEntradaAsc(actualizada.getIdReserva()).size());
        assertTrue(reservas.existePeriodoSolapado(alternativa.getIdHabitacion(), null, hoy.plusDays(2), hoy.plusDays(3)));
        assertFalse(habitaciones.findDisponiblesPorRangoDeFechas(hoy.plusDays(2), hoy.plusDays(3)).stream().anyMatch(h -> h.getNumero().equals("102")));
    }

    @Test
    void evitaConfirmarUnaConsultaDesactualizada() {
        LocalDate hoy = LocalDate.now(); ReservaEntity r = reserva(habitacion("201", 100), hoy, hoy.plusDays(1));
        assertThrows(BadRequestException.class, () -> extension.confirmar(r.getIdExterno(), hoy, hoy.plusDays(2), "201", BigDecimal.valueOf(100), r.getUsuarioCreador()));
        assertTrue(periodos.findByReservaIdReservaOrderByFechaEntradaAsc(r.getIdReserva()).isEmpty());
    }

    @Test
    void extiendeEnLaMismaHabitacionYRechazaTarifaDesactualizada() {
        LocalDate hoy = LocalDate.now();
        ReservaEntity r = reserva(habitacion("401", 100), hoy, hoy.plusDays(1));
        assertThrows(BadRequestException.class, () -> extension.confirmar(r.getIdExterno(), hoy.plusDays(1), hoy.plusDays(3), "401", BigDecimal.valueOf(90), r.getUsuarioCreador()));
        extension.confirmar(r.getIdExterno(), hoy.plusDays(1), hoy.plusDays(3), "401", BigDecimal.valueOf(100), r.getUsuarioCreador());
        assertEquals(hoy.plusDays(3), r.getFechaSalida());
        assertEquals(0, BigDecimal.valueOf(300).compareTo(r.getTotalEstadia()));
        assertTrue(periodos.findByReservaIdReservaOrderByFechaEntradaAsc(r.getIdReserva()).stream().allMatch(ReservaHabitacionEntity::isTrasladoConfirmado));
    }

    @Test
    void trasladoConservaReservaYExigeHabitacionLimpia() {
        LocalDate hoy = LocalDate.now();
        HabitacionEntity original = habitacion("301", 100); original.setEstadoOcupacion(EstadoOcupacion.OCUPADA);
        HabitacionEntity alternativa = habitacion("302", 150);
        ReservaEntity r = reserva(original, hoy.minusDays(1), hoy); r.setEstado("EN_CURSO");
        reserva(original, hoy, hoy.plusDays(2));
        extension.confirmar(r.getIdExterno(), hoy, hoy.plusDays(2), "302", BigDecimal.valueOf(150), r.getUsuarioCreador());

        alternativa.setEstadoLimpieza(EstadoLimpieza.SUCIA);
        assertThrows(BadRequestException.class, () -> extension.trasladar(r.getIdExterno()));
        alternativa.setEstadoLimpieza(EstadoLimpieza.LIMPIA);
        extension.trasladar(r.getIdExterno());
        assertEquals("302", r.getHabitacion().getNumero());
        assertEquals("EN_CURSO", r.getEstado());
        assertEquals(EstadoLimpieza.SUCIA, original.getEstadoLimpieza());
        assertEquals(EstadoOcupacion.OCUPADA, alternativa.getEstadoOcupacion());
    }

    @Test
    void checkoutReuneConsumosYTodosLosPagosEnUnaCuenta() {
        LocalDate hoy = LocalDate.now();
        HabitacionEntity habitacion = habitacion("501", 100);
        habitacion.setEstadoOcupacion(EstadoOcupacion.OCUPADA);
        ReservaEntity r = reserva(habitacion, hoy.minusDays(1), hoy.plusDays(1));
        r.setEstado("EN_CURSO");
        extension.confirmar(r.getIdExterno(), hoy.plusDays(1), hoy.plusDays(2), "501", BigDecimal.valueOf(100), r.getUsuarioCreador());
        CheckInEntity checkIn = new CheckInEntity(); checkIn.setReserva(r); checkIn.setUsuario(r.getUsuarioCreador());
        checkIn.setFechaHora(java.time.LocalDateTime.now()); em.persist(checkIn);
        ProductoEntity producto = ProductoEntity.builder().nombre("Agua").categoria(CategoriaProducto.BEBIDA)
                .precio(BigDecimal.valueOf(30)).stock(10).activo(true).build(); em.persist(producto);
        ConsumoEntity consumo = ConsumoEntity.builder().reserva(r).producto(producto).cantidad(1)
                .precioUnitario(BigDecimal.valueOf(30)).subtotal(BigDecimal.valueOf(30)).build(); em.persist(consumo);
        PagoEntity pago = new PagoEntity(); pago.setReserva(r); pago.setUsuario(r.getUsuarioCreador()); pago.setMonto(BigDecimal.valueOf(70));
        pago.setMetodoPago("EFECTIVO"); pago.setTipoPago("ANTICIPO"); em.persist(pago); em.flush();
        var resumen = checkout.obtenerResumen(r.getIdExterno());
        assertEquals(0, BigDecimal.valueOf(160).compareTo(resumen.getSaldoPendiente()));
        assertEquals(2, resumen.getPeriodos().size());

        CheckOutRequestDTO dto = new CheckOutRequestDTO(); dto.setIdReservaExterno(r.getIdExterno());
        dto.setMontoAbonado(BigDecimal.valueOf(160)); dto.setMetodoPago("EFECTIVO");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(r.getUsuarioCreador(), null));
        try {
            checkout.registrar(dto);
            assertEquals("FINALIZADA", r.getEstado());
            assertEquals(EstadoOcupacion.DISPONIBLE, habitacion.getEstadoOcupacion());
            assertEquals(EstadoLimpieza.SUCIA, habitacion.getEstadoLimpieza());
            assertThrows(BadRequestException.class, () -> checkout.registrar(dto));
        } finally { SecurityContextHolder.clearContext(); }
    }

    @Test
    void noPermiteCheckoutConTrasladoPendiente() {
        LocalDate hoy = LocalDate.now();
        HabitacionEntity original = habitacion("601", 100); habitacion("602", 150);
        ReservaEntity r = reserva(original, hoy.minusDays(1), hoy); r.setEstado("EN_CURSO");
        reserva(original, hoy, hoy.plusDays(1));
        extension.confirmar(r.getIdExterno(), hoy, hoy.plusDays(1), "602", BigDecimal.valueOf(150), r.getUsuarioCreador());
        CheckOutRequestDTO dto = new CheckOutRequestDTO(); dto.setIdReservaExterno(r.getIdExterno()); dto.setMontoAbonado(BigDecimal.ZERO); dto.setMetodoPago("EFECTIVO");
        assertThrows(BadRequestException.class, () -> checkout.registrar(dto));
        assertEquals("EN_CURSO", r.getEstado());
    }
}
