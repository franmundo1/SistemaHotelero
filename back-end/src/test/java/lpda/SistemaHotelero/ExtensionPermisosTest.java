package lpda.SistemaHotelero;

import lpda.SistemaHotelero.features.roles.RolRepository;
import lpda.SistemaHotelero.features.roles.enums.Rol;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import lpda.SistemaHotelero.features.usuarios.UsuarioRepository;
import lpda.SistemaHotelero.seguridad.JwtService;
import jakarta.persistence.EntityManager;
import lpda.SistemaHotelero.features.canalesReservas.*;
import lpda.SistemaHotelero.features.habitaciones.HabitacionEntity;
import lpda.SistemaHotelero.features.habitaciones.enums.*;
import lpda.SistemaHotelero.features.huespedes.HuespedEntity;
import lpda.SistemaHotelero.features.reservas.ReservaEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:permisos;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=", "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "jwt.secret=MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI="
})
@TestExecutionListeners(DependencyInjectionTestExecutionListener.class)
class ExtensionPermisosTest {
    @LocalServerPort int puerto;
    @Autowired JwtService jwt;
    @Autowired RolRepository roles;
    @Autowired UsuarioRepository usuarios;
    @Autowired TransactionTemplate transaccion;
    @Autowired EntityManager em;

    private String token(Rol rol) {
        return transaccion.execute(status -> {
            UsuarioEntity usuario = new UsuarioEntity();
            usuario.setNombre("Prueba"); usuario.setApellido("Permisos");
            usuario.setEmail(UUID.randomUUID() + "@hotel.com"); usuario.setPassword("clave");
            usuario.getRoles().add(roles.findByNombre(rol).orElseThrow());
            return jwt.generateToken(usuarios.save(usuario));
        });
    }

    private int consultar(String token, boolean post) throws Exception {
        String ruta = "http://localhost:" + puerto + "/api/reservas/" + UUID.randomUUID() + "/extension";
        HttpRequest.Builder solicitud = HttpRequest.newBuilder(URI.create(post ? ruta : ruta + "?fechaSalida=2030-01-02"));
        if (token != null) solicitud.header("Authorization", "Bearer " + token);
        if (post) solicitud.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString("{}"));
        return HttpClient.newHttpClient().send(solicitud.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void validaPermisosRealesDeLaApi() throws Exception {
        assertEquals(401, consultar(null, false));
        String limpieza = token(Rol.ROLE_LIMPIEZA);
        assertEquals(403, consultar(limpieza, false));
        assertEquals(403, consultar(limpieza, true));
        String recepcion = token(Rol.ROLE_RECEPCIONISTA);
        assertEquals(404, consultar(recepcion, false));
        assertEquals(400, consultar(recepcion, true));
        String admin = token(Rol.ROLE_ADMIN);
        assertEquals(404, consultar(admin, false));
        assertEquals(400, consultar(admin, true));
    }

    @Test
    void extiendeUnaReservaPorHttp() throws Exception {
        String recepcion = token(Rol.ROLE_RECEPCIONISTA);
        UUID id = transaccion.execute(status -> {
            HabitacionEntity habitacion = HabitacionEntity.builder().numero("901").tipo(TipoHabitacion.DOBLE).capacidad(2)
                    .precioPorNoche(BigDecimal.valueOf(100)).estadoOcupacion(EstadoOcupacion.DISPONIBLE)
                    .estadoLimpieza(EstadoLimpieza.LIMPIA).activa(true).build(); em.persist(habitacion);
            HuespedEntity huesped = new HuespedEntity(); huesped.setNombre("Ana"); huesped.setApellido("Prueba"); huesped.setDni(UUID.randomUUID().toString()); em.persist(huesped);
            UsuarioEntity creador = new UsuarioEntity(); creador.setNombre("Juan"); creador.setApellido("Prueba"); creador.setEmail(UUID.randomUUID()+"@hotel.com"); creador.setPassword("clave"); em.persist(creador);
            CanalReservaEntity canal = new CanalReservaEntity(); canal.setTipo(TipoCanal.HOTEL); em.persist(canal);
            ReservaEntity reserva = new ReservaEntity(); reserva.setHabitacion(habitacion); reserva.setHuesped(huesped); reserva.setUsuarioCreador(creador); reserva.setCanalReserva(canal);
            reserva.setFechaEntrada(LocalDate.now()); reserva.setFechaSalida(LocalDate.now().plusDays(1)); reserva.setCantidadPersonas(1);
            reserva.setTotalEstadia(BigDecimal.valueOf(100)); reserva.setAnticipo(BigDecimal.ZERO); reserva.setEstado("CONFIRMADA"); em.persist(reserva); em.flush();
            return reserva.getIdExterno();
        });
        String ruta = "http://localhost:" + puerto + "/api/reservas/" + id + "/extension";
        HttpClient cliente = HttpClient.newHttpClient();
        HttpRequest consulta = HttpRequest.newBuilder(URI.create(ruta + "?fechaSalida=" + LocalDate.now().plusDays(3)))
                .header("Authorization", "Bearer " + recepcion).build();
        var respuesta = cliente.send(consulta, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, respuesta.statusCode()); assertTrue(respuesta.body().contains("\"numero\":\"901\""));
        String cuerpo = "{\"fechaSalidaActual\":\"" + LocalDate.now().plusDays(1) + "\",\"fechaSalida\":\"" + LocalDate.now().plusDays(3) + "\",\"numeroHabitacion\":\"901\",\"precioPorNoche\":100}";
        HttpRequest confirmar = HttpRequest.newBuilder(URI.create(ruta)).header("Authorization", "Bearer " + recepcion)
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build();
        var primera = cliente.sendAsync(confirmar, HttpResponse.BodyHandlers.discarding());
        var segunda = cliente.sendAsync(confirmar, HttpResponse.BodyHandlers.discarding());
        var estados = java.util.List.of(primera.join().statusCode(), segunda.join().statusCode());
        assertTrue(estados.contains(200));
        assertTrue(estados.contains(400));
        HttpRequest periodos = HttpRequest.newBuilder(URI.create(ruta + "/periodos")).header("Authorization", "Bearer " + recepcion).build();
        var respuestaPeriodos = cliente.send(periodos, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, respuestaPeriodos.statusCode()); assertTrue(respuestaPeriodos.body().contains(LocalDate.now().plusDays(3).toString()));
    }
}
