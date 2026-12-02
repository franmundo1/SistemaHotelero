package lpda.SistemaHotelero.config;

import lpda.SistemaHotelero.features.canalesReservas.CanalReservaEntity;
import lpda.SistemaHotelero.features.canalesReservas.CanalReservaRepository;
import lpda.SistemaHotelero.features.canalesReservas.TipoCanal;
import lpda.SistemaHotelero.features.permisos.PermisoEntity;
import lpda.SistemaHotelero.features.permisos.PermisoRepository;
import lpda.SistemaHotelero.features.roles.RolEntity;
import lpda.SistemaHotelero.features.roles.RolRepository;
import lpda.SistemaHotelero.features.roles.enums.Permiso;
import lpda.SistemaHotelero.features.roles.enums.Rol;
import lpda.SistemaHotelero.features.usuarios.UsuarioEntity;
import lpda.SistemaHotelero.features.usuarios.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RolRepository rolRepository;
    private final PermisoRepository permisoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final CanalReservaRepository canalReservaRepository;

    @Value("${demo.enabled:false}")
    private boolean modoPrueba;

    public DataInitializer(RolRepository rolRepository, PermisoRepository permisoRepository,
                           UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                           CanalReservaRepository canalReservaRepository) {
        this.rolRepository = rolRepository;
        this.permisoRepository = permisoRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.canalReservaRepository = canalReservaRepository;
    }

    @Override
    public void run(String... args) {
        crearPermisos();
        crearCanales();

        asignarPermisos(Rol.ROLE_ADMIN, Set.of(Permiso.values()));

        asignarPermisos(Rol.ROLE_RECEPCIONISTA, Set.of(
                Permiso.VER_HABITACIONES,
                Permiso.CAMBIAR_ESTADO_OCUPACION,
                Permiso.VER_RESERVAS,
                Permiso.CREAR_RESERVA,
                Permiso.ACTUALIZAR_RESERVA,
                Permiso.CANCELAR_RESERVA,
                Permiso.VER_HUESPEDES,
                Permiso.CREAR_HUESPED,
                Permiso.ACTUALIZAR_HUESPED,
                Permiso.REALIZAR_CHECK_IN,
                Permiso.REALIZAR_CHECK_OUT,
                Permiso.VER_PAGOS,
                Permiso.REGISTRAR_PAGO
        ));

        asignarPermisos(Rol.ROLE_LIMPIEZA, Set.of(
                Permiso.CAMBIAR_ESTADO_LIMPIEZA
        ));

        if (modoPrueba) {
            crearAdministradorDePrueba();
        }
    }

    private void crearCanales() {
        // Agregamos los que falten sin tocar los canales que ya están cargados.
        for (TipoCanal tipo : TipoCanal.values()) {
            if (!canalReservaRepository.existsByTipo(tipo)) {
                CanalReservaEntity canal = new CanalReservaEntity();
                canal.setTipo(tipo);
                canalReservaRepository.save(canal);
            }
        }
    }

    private void crearAdministradorDePrueba() {
        String email = "admin@farogestion.com";
        // Si ya existe, dejamos la cuenta como está.
        if (usuarioRepository.existsByEmail(email)) {
            return;
        }

        RolEntity rolAdmin = rolRepository.findByNombre(Rol.ROLE_ADMIN).orElseThrow();
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setNombre("Administrador");
        usuario.setApellido("Prueba");
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode("Admin123!"));
        usuario.setActivo(true);
        usuario.setRoles(Set.of(rolAdmin));
        usuarioRepository.save(usuario);
    }

    private void crearPermisos() {
        Arrays.stream(Permiso.values()).forEach(permiso -> {
            if (!permisoRepository.existsByPermiso(permiso)) {
                PermisoEntity entity = new PermisoEntity();
                entity.setPermiso(permiso);
                permisoRepository.save(entity);
            }
        });
    }

    private void asignarPermisos(Rol rol, Set<Permiso> permisos) {
        RolEntity rolEntity = rolRepository.findByNombre(rol)
                .orElseGet(() -> {
                    RolEntity nuevoRol = new RolEntity();
                    nuevoRol.setNombre(rol);
                    return rolRepository.save(nuevoRol);
                });

        rolEntity.getPermisos().clear();

        permisos.forEach(permiso -> {
            PermisoEntity permisoEntity = permisoRepository.findByPermiso(permiso)
                    .orElseThrow();
            rolEntity.getPermisos().add(permisoEntity);
        });

        rolRepository.save(rolEntity);
    }
}
