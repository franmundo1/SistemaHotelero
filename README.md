# Faro Gestión - Sistema Hotelero

## Descripción

Faro Gestión es una aplicación web para la administración de un hotel. Permite gestionar habitaciones, huéspedes, reservas, estadías, consumos, pagos y reclamos. Cuenta con inicio de sesión mediante JWT y acceso según roles y permisos.

El proyecto tiene un back-end con Java y Spring Boot y un front-end con Angular.

## Integrantes

- Francisco Mandolino
- Mauro Massi
- Joaquín Ortiz Martínez
- Gonzalo Gavilondo

## Tecnologías

- **Back-end:** Java 21, Spring Boot 4, Spring Data JPA, Spring Security, JWT, MySQL, Maven, Lombok y Swagger/OpenAPI.
- **Front-end:** Angular 22, TypeScript, HTML, CSS, RxJS y Chart.js.

## Estructura

```text
SistemaHotelero/
├── back-end/     API REST con Spring Boot
└── front-end/    Aplicación web con Angular
```

En el back-end, `features` agrupa el código por funcionalidad. En cada una se encuentran, según corresponda, controladores, servicios, repositorios, entidades y DTOs.

En `front-end/src/app` se encuentran:

- `core`: autenticación, guards, interceptors, layout y servicio base para la API.
- `features`: pantallas, componentes, servicios y modelos de cada funcionalidad.
- `shared`: elementos que se comparten entre funcionalidades.

## Funcionalidades

- Gestión de habitaciones, disponibilidad, limpieza, huéspedes y acompañantes.
- Creación, consulta, modificación, cancelación y extensión de reservas.
- Registro de check-in y check-out.
- Administración de productos, ingreso de stock y registro de consumos.
- Registro y consulta de pagos.
- Registro y seguimiento de reclamos de huéspedes.
- Dashboard con indicadores y gráficos personalizados.
- Administración de usuarios y acceso según roles y permisos.

## Roles

- **Administrador:** administra usuarios y productos y accede a las funciones del sistema según sus permisos.
- **Recepcionista:** gestiona la recepción, las reservas y las estadías; también puede registrar consumos e ingresos de stock.
- **Limpieza:** consulta y actualiza el estado de limpieza de las habitaciones y accede a las opciones de reclamos habilitadas para su rol.

## Requisitos

- Git.
- JDK 21.
- MySQL Server.
- Node.js y npm. La versión de Angular CLI instalada admite Node.js `^22.22.3`, `^24.15.0` o `>=26.0.0`.

El proyecto incluye Maven Wrapper, por lo que no hace falta instalar Maven por separado.

## Ejecución en modo de prueba

### 1. Clonar el repositorio

```powershell
git clone https://github.com/franmundo1/SistemaHotelero.git
cd SistemaHotelero
```

### 2. Crear la base de datos

Con MySQL Server en ejecución, crear una base vacía desde MySQL Workbench o desde la consola:

```sql
CREATE DATABASE sistema_hotelero;
```

### 3. Configurar y ejecutar el back-end

Abrir una terminal PowerShell en la carpeta `back-end`:

```powershell
cd back-end
```

Configurar las siguientes variables usando el usuario y la contraseña locales de MySQL:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/sistema_hotelero"
$env:DB_USER="root"
$env:DB_PASSWORD="tu_contraseña_de_mysql"
$env:JWT_SECRET="MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI="
```

La clave JWT indicada es un ejemplo para pruebas locales. Las variables configuradas en PowerShell se aplican a la sesión actual y a los procesos iniciados desde esa terminal.

#### Activar el administrador de prueba

El modo de prueba **no viene activado**. Para crear automáticamente el administrador, ejecutar este comando en la misma terminal, antes de iniciar el back-end:

```powershell
$env:DEMO_ENABLED="true"
```

Esta variable activa la creación del usuario de prueba para esa terminal. Si se cierra la terminal y se abre otra, hay que volver a configurarla antes de iniciar el back-end. El usuario creado queda guardado en la base de datos, así que puede seguir iniciando sesión aunque después se arranque sin activar el modo de prueba.

Ejecutar en la misma terminal:

```powershell
.\mvnw.cmd spring-boot:run
```

La API estará disponible en `http://localhost:8080`. En Linux o macOS se puede ejecutar `./mvnw spring-boot:run` y configurar las variables de entorno con la sintaxis de la terminal correspondiente.

Al iniciar, el proyecto crea o actualiza las tablas e inicializa los roles y permisos. Con `DEMO_ENABLED=true`, también crea un administrador de prueba si todavía no existe:

```text
Correo: admin@farogestion.com
Contraseña: Admin123!
```

Si la cuenta ya existe, no se cambia su contraseña, estado ni roles. El modo de prueba no carga habitaciones, huéspedes, productos ni reservas: se pueden crear desde la aplicación. Estas credenciales y la clave JWT del ejemplo son para una base local de prueba. Sin `DEMO_ENABLED=true` no se crea esta cuenta.

### 4. Ejecutar el front-end

En otra terminal, desde la raíz del repositorio:

```powershell
cd front-end
npm install
npm start
```

Abrir `http://localhost:4200` e iniciar sesión con el administrador de prueba. La dirección de la API se configura en `front-end/src/environments/` y actualmente apunta a `http://localhost:8080`.

Para probar las distintas funciones se pueden cargar habitaciones, huéspedes, productos y reservas desde la aplicación. Algunas operaciones requieren pasos previos: por ejemplo, para hacer un check-out primero debe existir una estadía en curso.

## API y seguridad

Las solicitudes protegidas requieren el token obtenido al iniciar sesión, enviado mediante el encabezado:

```text
Authorization: Bearer <token>
```

El back-end usa Spring Security, JWT, BCrypt para las contraseñas y sesiones sin estado. CORS permite el acceso desde `http://localhost:4200`.

### Endpoints principales

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/auth/login` | Iniciar sesión |
| GET | `/api/habitaciones` | Consultar habitaciones |
| GET | `/api/habitaciones/limpieza` | Consultar habitaciones para limpieza |
| PATCH | `/api/habitaciones/limpieza/{numero}/estado-limpieza` | Cambiar el estado de limpieza |
| GET | `/api/huespedes` | Consultar huéspedes |
| GET / POST | `/api/reservas` | Consultar o crear reservas |
| PATCH | `/api/reservas/{id}/cancelar` | Cancelar una reserva |
| GET / POST | `/api/reservas/{id}/extension` | Consultar o confirmar una extensión |
| GET | `/api/reservas/{id}/extension/periodos` | Consultar períodos de una reserva |
| POST | `/api/reservas/{id}/extension/traslado` | Confirmar un traslado |
| POST | `/api/checkIn` | Registrar un check-in |
| GET | `/api/checkOut/resumen/{idReservaExterno}` | Consultar el resumen del check-out |
| POST | `/api/checkOut` | Registrar un check-out |
| GET | `/api/productos` | Consultar productos |
| POST | `/api/productos/{idExterno}/ingresos-stock` | Registrar ingreso de stock |
| POST | `/api/consumos` | Registrar un consumo |
| GET | `/pagos/reserva/{idReservaExterno}` | Consultar pagos de una reserva |
| GET | `/api/dashboard/resumen` | Consultar indicadores generales |
| GET | `/api/dashboard/grafico` | Consultar un gráfico personalizado |
| GET / POST | `/api/reclamos` | Consultar o registrar reclamos |
| POST | `/api/reclamos/{idExterno}/seguimientos` | Agregar seguimiento a un reclamo |
| GET / POST | `/api/usuarios` | Consultar o crear usuarios |

La documentación de la API está disponible con el back-end en ejecución en:

```text
http://localhost:8080/swagger-ui/index.html
```

## Trabajo académico

Proyecto desarrollado para Programación III y Programación IV y continuado como Trabajo Final Integrador de la Tecnicatura Universitaria en Programación, UTN Facultad Regional Mar del Plata.
