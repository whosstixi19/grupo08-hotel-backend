# Sistema de Gestión y Reserva de Hoteles — Backend (Grupo 08)

Backend REST desarrollado en **Spring Boot 3.3.5** para la asignatura de **Ingeniería de Software (Tarea T02.03)** — Universidad Politécnica Salesiana (UPS).

---

## 1. Integrantes, Issues y Distribución de Tareas

| Integrante | Usuario GitHub | Rama | Issue / PR | Módulo / Responsabilidades |
|---|---|---|---|---|
| **Auquilla Daniela** | `@dani5G` | `feature/habitaciones` | `#1` / PR `#6` | Entidad `Habitacion`, `HabitacionRepository`, `HabitacionService`/`Impl`, `HabitacionRestController`, gestión de estado físico y pruebas de integración. |
| **Salamea José** | `@Daft4Less` | `feature/clientes` | `#2` / PR `#7` | Entidad `Cliente`, `ClienteRepository`, `ClienteService`/`Impl`, `ClienteRestController`, validaciones de documento/correo único y pruebas de integración. |
| **Cárdenas Ángel** | `@Angel19823` | `feature/reservas` | `#3` / PR `#8` | Entidad `Reserva`, `ReservaRepository`, disponibilidad anti-overbooking, Soft Lock de 10 min, Check-In/Out, cancelaciones, No-Show y pruebas de integración. |
| **Tixi José** | `@whosstixi19` | `feature/pagos-reportes` | `#4` / PR `#5` | Base Spring Boot + Swagger, `ResponseRest`/`ErrorRest`, entidades `Factura` y `Pago` (IVA + PCI-DSS), reportes de ingresos, `GlobalExceptionHandler`, pruebas y `README.md`. |

---

## 2. Documentación de Ingeniería (SRS y SDD)

Los artefactos formales del proyecto se encuentran en la carpeta [`/docs`](./docs):

- **SRS (T02.01 — IEEE 830 / ISO/IEC/IEEE 29148):** [`docs/T02_01_Grupo08_AuquillaDaiela_SalameaJose_CardenasAngel_TixiJose.pdf`](./docs/T02_01_Grupo08_AuquillaDaiela_SalameaJose_CardenasAngel_TixiJose.pdf)
- **SDD (T02.02 — IEEE 1016:2009):** [`docs/T02_02_Grupo08_AuquillaDaniela_SalameaJose_CardenasAngel_TixiJose.pdf`](./docs/T02_02_Grupo08_AuquillaDaniela_SalameaJose_CardenasAngel_TixiJose.pdf)

### Resumen de Requerimientos Funcionales (SRS)

| Módulo | Requerimientos | Descripción |
|---|---|---|
| 1. Configuración y Seguridad | RF-01, RF-02 | Autenticación RBAC (Administrador, Recepcionista, Limpieza), parámetros fiscales (RUC, IVA) y plan de cuentas. |
| 2. Clientes | RF-03, RF-04 | Registro de huéspedes (documento único, nombres, correo, teléfono, procedencia) e historial cronológico de reservas. |
| 3. Habitaciones y Reservas | RF-05 a RF-10 | Consulta de disponibilidad, bloqueo temporal (Soft Lock 10 min), Check-In/Check-Out, cancelaciones, estado físico y No-Show. |
| 4. Facturación y Pagos | RF-11, RF-12 | Registro de pagos (`TARJETA`, `EFECTIVO`, `TRANSFERENCIA`) con referencia transaccional y emisión de facturas con desglose de subtotal e IVA. |
| 5. Ingresos, Egresos y Contabilidad | RF-13, RF-14 | Registro automático de ingresos por reservas, gastos operativos y asientos en libro diario. |
| 6. Reportería | RF-15 a RF-17 | Libro diario / resumen financiero de ingresos, padrón de huéspedes y tasa de ocupación. |

### Requerimientos No Funcionales y Decisiones Arquitectónicas (SDD)

- **Estilo arquitectónico:** Arquitectura en **3 Capas (N-Tier)** + **API REST** desacoplada (Presentación, Lógica de Negocio Spring Boot, Persistencia Relacional).
- **Decisión 1 — Anti-Overbooking (RNF-01):** Bloqueo temporal (*Soft Lock* de 10 minutos) en estado `PRE_RESERVA` respaldado por consultas transaccionales de solapamiento.
- **Decisión 2 — Máquinas de estado ortogonales:** Separación entre estado comercial de la reserva (`PRE_RESERVA`, `CONFIRMADA`, `EN_HOSPEDAJE`, `FINALIZADA`, `CANCELADA`, `NO_SHOW`) y estado físico de la habitación (`LIMPIA`, `SUCIA`, `EN_MANTENIMIENTO`).
- **Seguridad PCI-DSS (RNF-03):** Nunca se almacenan números de tarjeta en la base de datos; solo se aceptan tokens o referencias de pasarela.
- **Resiliencia On-Premise / LAN (RNF-02, RNF-04):** Operación local con tiempos de respuesta < 1.5 s en red interna.

---

## 3. Arquitectura del Backend

El proyecto sigue el patrón en capas definido para la tarea (`controller` / `service` / `model` + `model/repository` / `response` / `exception`):

```text
src/
├── main/java/ec/edu/ups/hotel/
│   ├── HotelApplication.java
│   ├── controller/
│   │   ├── ClienteRestController.java
│   │   ├── FacturaRestController.java
│   │   ├── HabitacionRestController.java
│   │   ├── PagoRestController.java
│   │   ├── ReporteRestController.java
│   │   └── ReservaRestController.java
│   ├── exception/
│   │   └── GlobalExceptionHandler.java
│   ├── model/
│   │   ├── Cliente.java
│   │   ├── Factura.java
│   │   ├── Habitacion.java
│   │   ├── Pago.java
│   │   ├── Reserva.java
│   │   └── repository/
│   │       ├── ClienteRepository.java
│   │       ├── FacturaRepository.java
│   │       ├── HabitacionRepository.java
│   │       ├── PagoRepository.java
│   │       └── ReservaRepository.java
│   ├── response/
│   │   ├── DisponibilidadReservaResponse.java
│   │   ├── ErrorRest.java
│   │   ├── ReportePagosResponse.java
│   │   └── ResponseRest.java
│   └── service/
│       ├── ClienteService.java
│       ├── ClienteServiceImpl.java
│       ├── FacturaService.java
│       ├── FacturaServiceImpl.java
│       ├── HabitacionService.java
│       ├── HabitacionServiceImpl.java
│       ├── PagoService.java
│       ├── PagoServiceImpl.java
│       ├── ReservaService.java
│       └── ReservaServiceImpl.java
└── test/java/ec/edu/ups/hotel/
    ├── ClienteIntegrationTest.java
    ├── HabitacionIntegrationTest.java
    ├── PagoFacturacionIntegrationTest.java
    └── ReservaIntegrationTest.java
```

### Contrato estándar de respuesta

Todas las respuestas exitosas y de error (incluyendo excepciones capturadas por `GlobalExceptionHandler`) utilizan la envoltura `ResponseRest<T>`:

```json
{
  "data": [ ... ],
  "errors": [
    {
      "codigo": 400,
      "mensaje": "Descripción del error",
      "campo": "nombreDelCampo"
    }
  ]
}
```

---

## 4. Requisitos Previos y Ejecución

### Requisitos
- **Java JDK 17** o superior
- **Apache Maven 3.9+**
- *(Opcional)* **PostgreSQL 15+** si se ejecuta con el perfil `postgres`

### Ejecutar en modo desarrollo (H2 en memoria — recomendado para pruebas en Swagger)

```bash
mvn spring-boot:run
```

Una vez iniciado el servidor en el puerto `8080`:
- **Swagger UI:** http://localhost:8080/swagger-ui/index.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs
- **Consola H2:** http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:hoteldb`, usuario: `sa`, contraseña vacía)

### Ejecutar con PostgreSQL (perfil SDD)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Variables configurables en [`application-postgres.properties`](./src/main/resources/application-postgres.properties): `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`.

### Ejecutar pruebas automatizadas (4 suites — 12 pruebas de integración)

```bash
mvn test
```

---

## 5. Endpoints y Guía de Pruebas en Swagger (26 endpoints)

Abrir http://localhost:8080/swagger-ui/index.html y probar el flujo completo del hotel en este orden:

### 5.1 Habitaciones (`/api/v1/habitaciones` — RF-05, RF-09)

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/v1/habitaciones` | Crea una habitación (inicia en `LIMPIA` si no se envía `estadoFisico`). |
| `GET` | `/api/v1/habitaciones` | Lista habitaciones con filtros opcionales `tipo` (`SIMPLE`, `DOBLE`, `SUITE`) y `capacidad`. |
| `GET` | `/api/v1/habitaciones/{id}` | Consulta una habitación por ID. |
| `GET` | `/api/v1/habitaciones/estado/{estadoFisico}` | Lista habitaciones por estado físico (`LIMPIA`, `SUCIA`, `EN_MANTENIMIENTO`). |
| `PUT` | `/api/v1/habitaciones/{id}` | Actualiza una habitación existente. |
| `PATCH` | `/api/v1/habitaciones/{id}/estado` | Cambia el estado físico (`estadoFisico` como query param). |
| `DELETE` | `/api/v1/habitaciones/{id}` | Elimina una habitación por ID. |

**Ejemplo `POST /api/v1/habitaciones` (201 Created):**
```json
{
  "numero": "101",
  "tipo": "DOBLE",
  "capacidad": 2,
  "precioPorNoche": 80.00,
  "descripcion": "Vista al jardín, cama matrimonial"
}
```

### 5.2 Clientes (`/api/v1/clientes` — RF-03)

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/v1/clientes` | Registra un huésped validando formato y unicidad de documento y correo. |
| `GET` | `/api/v1/clientes` | Lista clientes o filtra por nombre/apellido con `?q=`. |
| `GET` | `/api/v1/clientes/{id}` | Consulta un cliente por ID. |
| `GET` | `/api/v1/clientes/documento/{numeroDocumento}` | Busca un cliente por cédula, pasaporte o RUC. |
| `PUT` | `/api/v1/clientes/{id}` | Actualiza los datos de un huésped. |
| `DELETE` | `/api/v1/clientes/{id}` | Elimina un cliente por ID. |

**Ejemplo `POST /api/v1/clientes` (201 Created):**
```json
{
  "tipoDocumento": "CEDULA",
  "numeroDocumento": "0102030405",
  "nombres": "María José",
  "apellidos": "López Gómez",
  "email": "maria.lopez@ups.edu.ec",
  "telefono": "0991234567",
  "procedencia": "Cuenca, Ecuador"
}
```

### 5.3 Reservas (`/api/v1/reservas` — RF-04 a RF-10, RNF-01)

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/v1/reservas/disponibilidad` | Evalúa disponibilidad anti-overbooking (`checkIn`, `checkOut`, opcional `habitacionId`). |
| `POST` | `/api/v1/reservas` | Crea una `PRE_RESERVA` con bloqueo temporal (Soft Lock de 10 minutos). |
| `GET` | `/api/v1/reservas` | Lista reservas con filtro opcional `?estado=`. |
| `GET` | `/api/v1/reservas/{id}` | Consulta una reserva por ID. |
| `GET` | `/api/v1/reservas/codigo/{codigoReserva}` | Consulta una reserva por código único. |
| `GET` | `/api/v1/reservas/cliente/{clienteId}` | Historial cronológico de reservas de un cliente (RF-04). |
| `PATCH` | `/api/v1/reservas/{id}/confirmar` | Pasa de `PRE_RESERVA` a `CONFIRMADA` si el Soft Lock sigue vigente. |
| `PATCH` | `/api/v1/reservas/{id}/check-in` | Registra Check-In (`EN_HOSPEDAJE`) exigiendo habitación `LIMPIA`. |
| `PATCH` | `/api/v1/reservas/{id}/check-out` | Registra Check-Out (`FINALIZADA`). |
| `PATCH` | `/api/v1/reservas/{id}/cancelar` | Cancela antes de la fecha de llegada liberando las fechas. |
| `PATCH` | `/api/v1/reservas/{id}/no-show` | Marca como `NO_SHOW` una reserva confirmada sin Check-In. |
| `POST` | `/api/v1/reservas/expirar-bloqueos` | Libera automáticamente pre-reservas cuyo Soft Lock expiró. |

**Ejemplo `POST /api/v1/reservas` (201 Created):**
```json
{
  "clienteId": 1,
  "habitacionId": 1,
  "fechaCheckIn": "2026-12-20",
  "fechaCheckOut": "2026-12-22",
  "montoTotal": 160.00
}
```

### 5.4 Facturación (`/api/v1/facturas` — RF-12)

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/v1/facturas` | Emite una factura y calcula automáticamente IVA (15%) y total. |
| `GET` | `/api/v1/facturas` | Lista todas las facturas. |
| `GET` | `/api/v1/facturas/{id}` | Consulta una factura por ID. |
| `GET` | `/api/v1/facturas/reserva/{reservaId}` | Consulta la factura de una reserva. |
| `PATCH` | `/api/v1/facturas/{id}/anular` | Anula una factura emitida (si no tiene pagos aprobados). |

**Ejemplo `POST /api/v1/facturas` (201 Created):**
```json
{
  "reservaId": 1,
  "noches": 2,
  "detalle": "Habitación 101 Doble - 2 noches",
  "subtotal": 160.00
}
```
Resultado esperado: `iva = 24.00`, `total = 184.00`, `estado = "EMITIDA"`, `numeroComprobante` autogenerado.

### 5.5 Pagos (`/api/v1/pagos` — RF-11, RNF-03)

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/v1/pagos` | Registra un pago (`TARJETA`, `EFECTIVO`, `TRANSFERENCIA`). Al cubrir el total, cambia la factura a `PAGADA`. |
| `GET` | `/api/v1/pagos` | Lista todos los pagos. |
| `GET` | `/api/v1/pagos/{id}` | Consulta un pago por ID. |
| `GET` | `/api/v1/pagos/factura/{facturaId}` | Lista los pagos de una factura. |

**Ejemplo `POST /api/v1/pagos` válido (201 Created):**
```json
{
  "factura": { "id": 1 },
  "metodoPago": "TARJETA",
  "monto": 184.00,
  "referencia": "TOK-PASARELA-987654"
}
```

**Prueba de validación PCI-DSS (400 Bad Request):** enviar `"referencia": "4111-1111-1111-1111"` es rechazado para impedir almacenar datos reales de tarjeta (RNF-03).

### 5.6 Reportes (`/api/v1/reportes` — RF-15)

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/v1/reportes/pagos?desde=2026-12-01&hasta=2026-12-31` | Consolida facturas por estado, pagos aprobados/rechazados e ingresos agrupados por método de pago. |

### 5.7 Prueba del Manejo Global de Excepciones (`GlobalExceptionHandler`)

- Enviar `GET /api/v1/facturas/abc` → retorna `400 Bad Request` con `ResponseRest` y `ErrorRest` indicando `campo: "id"`.
- Enviar JSON mal formado en `POST /api/v1/pagos` → retorna `400 Bad Request` con `campo: "body"`.

---

## 6. Flujo de Trabajo Git (Issues y Pull Requests)

1. Crear y asignar un **Issue** por módulo en GitHub (`#1` a `#4`).
2. Crear la rama asignada desde `main` (`feature/habitaciones`, `feature/clientes`, `feature/reservas`, `feature/pagos-reportes`).
3. Realizar commits atómicos referenciando el Issue correspondiente.
4. Abrir un **Pull Request** hacia `main` con `Closes #N` y fusionar mediante **Merge Commit** para conservar la trazabilidad completa de los 4 integrantes.
