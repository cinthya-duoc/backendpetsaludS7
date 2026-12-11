# Backend Clínica PetSalud – Semana 8 (OpenAPI y HATEOAS)

Backend de la Clínica Veterinaria **PetSalud**, desarrollado para **Desarrollo Backend II (PBY2202)** de Duoc UC Online.

La entrega de Semana 8 amplía la documentación OpenAPI e incorpora navegación HATEOAS en **Mascotas, Citas, Expedientes médicos, Productos, Ventas y Recompensas**. Conserva JWT, permisos por rol y propiedad, validaciones y pruebas de las semanas anteriores.

El repositorio y la carpeta local se llaman `backendpetsaludS8`. La entrega de Semana 8 está integrada en [`main`](https://github.com/cinthya-duoc/backendpetsaludS8/tree/main); la rama [`documentacion-semana8`](https://github.com/cinthya-duoc/backendpetsaludS8/tree/documentacion-semana8) conserva su desarrollo. El aporte de Productos del equipo se integró desde `feature/s8` y se complementó con enlaces HAL y pruebas.

### Entrega actual y resultados

| Verificación | Resultado registrado el 10 de diciembre de 2026 |
|---|---|
| OpenAPI | 34 operaciones documentadas en las seis áreas requeridas |
| HATEOAS | `EntityModel` y `CollectionModel`, con respuestas `application/hal+json` y enlaces dinámicos |
| Swagger y Postman | Comprobaciones manuales de navegación, permisos, validación, creación, actualización y eliminación; colección importada desde la especificación final |
| Suite automatizada | 280 pruebas aprobadas, sin fallos, errores ni omitidas; contexto Spring con H2 |
| JaCoCo en ocho clases seleccionadas | 99,19 % de líneas (245/247) y 100 % de ramas (46/46); umbral de líneas del 80 % cumplido |
| Especificación entregable | [`openapi.json`](openapi.json), en la raíz del proyecto para facilitar la revisión docente |

Las comprobaciones manuales de Semana 8 no equivalen a una ejecución automática de Postman Runner. Las dos pruebas históricas de integración MySQL se ejecutan por separado y no se suman a las 280 pruebas de la suite habitual. El porcentaje de cobertura corresponde únicamente a las ocho clases indicadas más adelante.

El informe se entrega por separado en AVA, con las evidencias insertadas. Los archivos de [`docs/semana7`](docs/semana7) se conservan como antecedentes; para Semana 8 se utiliza `openapi.json` de la raíz.

Controles de seguridad implementados:

- **Autorización a nivel de objeto:** cada cliente solo puede ver y modificar *sus* datos (usuario, mascotas, citas, historial médico, compras, notificaciones y recompensas), aunque cambie los ids de la URL.
- **JWT reforzado:** el token incluye id único (`jti`), emisor (`iss`) y audiencia (`aud`), y se validan en cada petición.
- **Validación de entradas** con listas blancas (`@Pattern`, `@Size`, `@Min`, `@Max`...) contra inyección SQL y XSS.
- **Errores uniformes en JSON** (400, 401, 403, 404, 409, 429, 500) sin exponer detalles internos.
- **Secretos fuera del código** en un archivo `.env` que no se sube al repositorio.
- **Monitoreo de actividad sospechosa** en un log y **bloqueo del login** tras 5 intentos fallidos.
- **Pruebas automatizadas:** suite JUnit y Mockito, reporte JaCoCo y colección de Postman para comprobaciones de la API.

---

## Tecnologías

| Tecnología | Versión |
|---|---|
| Java | 17 (versión utilizada y verificada) |
| Spring Boot | 3.3.6 |
| Spring Security | 6.3 |
| Spring Data JPA / Hibernate | 6.5 |
| Bean Validation (`spring-boot-starter-validation`) | 3.x |
| jjwt (Java JWT) | 0.12.6 |
| MySQL | Integración de ventas verificada con 9.6.0 |
| H2 | Base en memoria, alcance `test` |
| JUnit Jupiter y Mockito | Incluidos mediante `spring-boot-starter-test` (alcance `test`) |
| Spring Security Test | Alcance `test` |
| JaCoCo | 0.8.13 |
| springdoc OpenAPI WebMVC UI | 2.6.0 |
| Spring HATEOAS (`spring-boot-starter-hateoas`) | Gestionada por Spring Boot 3.3.6 |
| Lombok | — |
| Maven (wrapper incluido) | — |

---

## Requisitos previos

- Java 17 (`java -version` y `mvn -version`)
- MySQL en ejecución (instalado localmente o en Docker); la integración de ventas se verificó con 9.6.0
- Postman, para ejecutar la colección de pruebas

---

## Instalación y ejecución

### 1. Ubicarse en el proyecto

Si ya tienes el proyecto, abre una terminal en su carpeta contenedora y entra en él (ajusta únicamente el nombre si tu carpeta es distinta):

```bash
cd backendpetsaludS8
```

Para una instalación nueva desde GitHub:

```bash
git clone --branch documentacion-semana8 https://github.com/cinthya-duoc/backendpetsaludS8.git backendpetsaludS8
cd backendpetsaludS8
```

### 2. Preparar MySQL

Inicia MySQL antes de levantar la API. La suite habitual usa H2 para cargar el contexto y no requiere MySQL; la integración opcional `VentaMysqlIT` sí requiere una base MySQL separada. Este entorno utiliza **`letrasypapeles_db`**: el nombre de la base no necesita coincidir con el del proyecto.

Si esa base ya existe y tienes una cuenta con permisos, conserva ambas. Solo para una instalación nueva, ejecuta en la consola MySQL con una cuenta administradora:

```sql
CREATE DATABASE IF NOT EXISTS letrasypapeles_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'petsalud_app'@'localhost' IDENTIFIED BY 'REEMPLAZAR_POR_UNA_CLAVE';
GRANT ALL PRIVILEGES ON letrasypapeles_db.* TO 'petsalud_app'@'localhost';
```

El nombre de usuario es un ejemplo y debe coincidir con `DB_USER`. No repitas `CREATE USER` si la cuenta ya existe. Estos permisos permiten la creación de tablas en el entorno local de desarrollo.

### 3. Configurar los secretos

Si ya tienes un `.env` funcional, consérvalo. Para una instalación nueva, copia `.env.example` como `.env` en la raíz del proyecto y completa:

```properties
DB_USER=petsalud_app
DB_PASSWORD=REEMPLAZAR_POR_LA_CLAVE_DE_MYSQL
JWT_SECRET=REEMPLAZAR_POR_UNA_CLAVE_BASE64_DE_32_BYTES
```

En macOS o Linux puedes generar una clave JWT con:

```bash
openssl rand -base64 32
```

Copia el resultado en `JWT_SECRET`. Spring importa el archivo mediante `spring.config.import`; no hace falta ejecutar `source .env` en la terminal. El archivo `.env` contiene secretos y queda excluido de Git.

### 4. Preparar las tablas e iniciar la aplicación

Para una instalación nueva, abre la consola MySQL desde la raíz del proyecto, selecciona la base y ejecuta los scripts de seguridad antes de iniciar la API. Las rutas siguientes son relativas a esa raíz:

```sql
USE letrasypapeles_db;
SOURCE src/main/resources/db/jwt-revocations.sql;
SOURCE src/main/resources/db/login-attempts.sql;
```

Si abriste MySQL desde otra carpeta, sal y vuelve a abrirlo desde la raíz del proyecto para resolver estas rutas relativas. Los scripts usan `CREATE TABLE IF NOT EXISTS`. La cuenta de la API necesita leer, insertar, actualizar y borrar en `jwt_revocations` y `auth_login_attempts`. Todas las instancias deben usar la misma base para compartir revocaciones y bloqueos.

En la **terminal de macOS**, desde la raíz del proyecto, inicia la aplicación así:

```bash
# Desde la raíz del proyecto
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/letrasypapeles_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
mvn spring-boot:run
```

`application.properties` conserva `petsalud_db` como valor predeterminado. El `export SPRING_DATASOURCE_URL` lo reemplaza por `letrasypapeles_db` en esta terminal. **Repite los dos comandos `export` al abrir una terminal nueva** antes de iniciar la API. Para la suite completa basta seleccionar Java 17; el perfil de pruebas utiliza H2. No uses `SPRING_JPA_HIBERNATE_DDL_AUTO=none` para la primera creación de tablas: al iniciar normalmente, Hibernate utiliza `update`.

Si la base existente tiene registros antiguos incompatibles con una modificación automática de columnas, inicia conservando el esquema actual:

```bash
SPRING_JPA_HIBERNATE_DDL_AUTO=none mvn spring-boot:run
```

Este es el comando utilizado en el entorno local actual. `none` requiere tablas ya creadas; las migraciones de datos se resuelven por separado. Si el puerto 8080 está ocupado, detén la instancia anterior con `Ctrl+C`.

Espera el mensaje `Started BackendpetsaludApplication`. La API estará disponible en `http://localhost:8080` y el log en `logs/petsalud.log`. Mantén esa terminal abierta mientras utilizas Postman y detén la aplicación con `Ctrl+C` cuando termines.

También puedes usar `./mvnw spring-boot:run` en macOS/Linux (antes, `chmod +x mvnw`) o `mvnw.cmd spring-boot:run` en Windows, configurando Java y la URL de la base en ese entorno.

### 5. Crear los usuarios de prueba

El registro público siempre asigna el rol `CLIENTE`. Para preparar cuentas con roles `ADMIN` y `VETERINARIO`:

1. Registrar ambos usuarios con `POST /api/usuarios/registro`:
   - `gerente@petsalud.cl` / `Gerente123`
   - `empleado@petsalud.cl` / `Empleado123`
2. Cambiar sus roles directamente en la base de datos:

```sql
UPDATE letrasypapeles_db.usuarios SET rol = 'ADMIN'  WHERE email = 'gerente@petsalud.cl';
UPDATE letrasypapeles_db.usuarios SET rol = 'VETERINARIO' WHERE email = 'empleado@petsalud.cl';
```

---

## Documentación OpenAPI y HATEOAS de Semana 8

Con la API iniciada:

- Swagger UI: <http://localhost:8080/swagger-ui/index.html> (también `/swagger-ui.html`).
- Especificación generada: <http://localhost:8080/v3/api-docs>.
- Copia exportada para la entrega: [`openapi.json`](openapi.json), en la raíz.

`OpenApiConfig` declara la información general y el esquema HTTP Bearer JWT. Los seis controladores usan anotaciones `@Operation` y `@ApiResponses`, con parámetros, ejemplos, respuestas de error y formatos acordes con la implementación.

| Área | Operaciones documentadas | Navegación principal |
|---|---:|---|
| Mascotas | 5 | Recurso individual, citas e historial médico |
| Citas | 8 | Recurso individual, mascota, citas e historial de la mascota |
| Expedientes médicos | 5 | Mascota, historial y citas; enlace individual solo para personal autorizado |
| Productos | 7 | Recurso individual, catálogo y filtro por categoría |
| Ventas | 4 | Recurso individual, compras del titular y productos asociados; listado general solo para ADMIN |
| Recompensas | 5 | Recurso individual, recompensas del titular y usuario |

### Formato y decisiones de navegación

Los ensambladores en `hateoas/` construyen enlaces con `linkTo(methodOn(...))` a partir de las rutas existentes, la petición y los identificadores reales. No concatenan una dirección fija de servidor. `EntityModel` representa un recurso y `CollectionModel` representa los listados; `@Relation` define nombres como `_embedded.productos`.

Envía `Accept: application/hal+json` para las respuestas HAL. Los cuerpos de entrada siguen siendo JSON convencional (`Content-Type: application/json`). Un ejemplo abreviado de producto es:

```json
{
  "id": 1,
  "nombre": "Producto de prueba",
  "precio": 1000.00,
  "stock": 3,
  "categoria": "Prueba",
  "_links": {
    "self": {"href": "http://localhost:8080/api/productos/1"},
    "productos": {"href": "http://localhost:8080/api/productos"},
    "categoria": {"href": "http://localhost:8080/api/productos/categoria?categoria=Prueba"}
  }
}
```

La dirección del ejemplo es ilustrativa. Una colección con resultados incluye `_embedded` y `_links.self`. Cuando está vacía responde **200** y conserva `self`, sin `_embedded`; no debe confundirse con un recurso individual inexistente. Las creaciones responden **201 Created** con `Location` apuntando al recurso creado. DELETE responde **204 sin cuerpo** cuando el recurso existe y **404 con ErrorResponse** si el ID está ausente. Los GET individuales que responden **404 sin cuerpo** mantienen ese contrato.

Los enlaces no sustituyen la autorización: cada destino comprueba nuevamente el token y los permisos. El historial médico del CLIENTE omite el enlace individual del expediente, ya que esa ruta está reservada a VETERINARIO y ADMIN. El listado general de ventas se enlaza solo para ADMIN. La ausencia de un enlace no constituye por sí sola una medida de seguridad.

El enlace `usuario` de una recompensa lleva a un endpoint que devuelve JSON convencional: usa `Accept: application/json` al seguirlo. Usuarios y Notificaciones quedan fuera de las seis áreas adaptadas a HAL. Recompensas permite asignar puntos y canjearlos mediante POST `/api/recompensas/{id}/canjes` con body `{"puntos":40}`. El titular o ADMIN puede descontar del saldo de una recompensa; se rechaza saldo insuficiente, se permite agotarlo y se omite el enlace `canjear` al llegar a cero. El servicio utiliza transacción y bloqueo pesimista del registro. El canje responde 200 porque modifica el saldo sin crear un comprobante independiente; no es idempotente y repetirlo descuenta nuevamente. No se agrega acumulación automática por venta ni un historial separado de canjes.

### Autenticación y uso de Swagger

En Swagger pulsa **Authorize** y pega únicamente el JWT vigente, sin `Bearer` ni comillas. En Postman selecciona **Authorization → Bearer Token**. Los tokens duran 15 minutos: inicia sesión nuevamente si vencen y cambia el token cuando pruebes otro rol.

Las rutas son plurales y las actualizaciones usan **PUT**. Agendar citas y cambiar su estado usan parámetros de consulta sin body. Registrar y actualizar mascotas o productos reciben JSON. Registrar una venta recibe una lista de IDs de productos y `usuarioId` por query. Crear un expediente recibe `mascotaId`, `veterinarioId` y un body JSON. Asignar una recompensa recibe el titular en la ruta y los puntos en el body.

### Exportar la especificación a la raíz

Desde la raíz del proyecto y con la API activa:

```bash
curl --fail --silent --show-error http://localhost:8080/v3/api-docs -o openapi.json
```

Regenera el archivo después de modificar las anotaciones o los contratos, revisa sus cambios y guárdalo junto con el código. El archivo exportado no es la fuente de configuración del servidor: se genera a partir de la aplicación. No incluyas tokens ni credenciales en los ejemplos.

### Exportar con validación del contrato

Para comprobar OAS 3.0, las referencias locales, la exclusión entre `example` y `examples` y los códigos de creación antes de sobrescribir el archivo:

```bash
python3 -m venv /tmp/petsalud-openapi-validator
/tmp/petsalud-openapi-validator/bin/python -m pip install -r scripts/requirements-openapi.txt
/tmp/petsalud-openapi-validator/bin/python scripts/exportar_openapi.py
```

Estos comandos son para macOS/Linux, desde la raíz del proyecto, con la API iniciada. El validador es una herramienta de desarrollo; no es una dependencia del servidor. El comando Maven habitual también ejecuta `OpenApiContractTest` sobre la especificación generada, con H2, para comprobar esquemas HAL, obligatoriedad de Cita y respuestas 201 con Location.

El patrón Java de letras Unicode continúa validándose en el servidor. Como no es portable al dialecto de expresiones de OAS 3.0, la especificación explica esa regla en la descripción y conserva sus límites de longitud, sin publicar ese patrón incompatible.

### Importar y comprobar en Postman

1. En **Import**, selecciona `openapi.json`. Si la interfaz solo ofrece un cuadro de texto, pega el contenido completo del archivo; una ruta local escrita como texto no importa el archivo.
2. Elige la creación de una colección cuando Postman ofrezca esa opción.
3. Configura `baseUrl` como `http://localhost:8080` si las solicitudes usan `{{baseUrl}}`.
4. Usa un JWT vigente del rol necesario y `Accept: application/hal+json` en las rutas HAL.
5. Ejecuta GET `/api/productos` desde la colección importada. Copia el enlace `self` de uno de sus elementos y solicita esa URL con el mismo token.
6. Comprueba estado, contenido y enlaces; verifica también los rechazos 401/403 y las entradas inválidas 400 según la operación. Los ejemplos de Swagger describen el contrato y no son ejecuciones reales.

La verificación final importó la especificación y obtuvo **200** tanto para el catálogo como para el producto enlazado. Las evidencias manuales se conservan en el material del informe, sin JWT visibles.

La aplicación es un único backend Spring Boot organizado en capas. OpenAPI y HATEOAS documentan y conectan sus recursos HTTP; no implican que los módulos estén desplegados como microservicios independientes.

## Cómo funciona la seguridad

1. **Login:** el usuario envía email y contraseña a `POST /auth/login`. Spring Security busca la cuenta en MySQL (`UsuarioDetailsService`) y compara la contraseña con **BCrypt**.
2. **Token:** si es correcta, `JwtUtil` entrega un **token JWT** firmado con HS256, válido por **15 minutos**, con los claims `jti`, `iss` (`petsalud-api`), `aud` (`petsalud-clientes`), `sub` (email), `iat`, `exp` y una versión derivada de las credenciales.
3. **Cada petición:** el cliente envía `Authorization: Bearer <token>`. `JwtAuthFilter` valida firma, emisor, audiencia, vencimiento y revocación por `jti`. Verifica también que la contraseña no haya cambiado y carga al usuario con su rol.
4. **Autorización por rol:** `SecurityConfig` decide qué rol puede usar cada ruta.
5. **Autorización por propiedad:** `@PreAuthorize` junto con el componente `Propiedad` verifica en la base de datos que el recurso pedido pertenezca al usuario logueado.

```java
@PreAuthorize("hasAnyAuthority('VETERINARIO','ADMIN') or @propiedad.esDuenoDeMascota(#id, authentication)")
@GetMapping("/{id}")
public ResponseEntity<EntityModel<Mascota>> obtenerMascotaPorId(@PathVariable Long id) { ... }
```

### Respuestas de error

Los errores manejados por la API usan el siguiente formato JSON; algunos GET responden `404` sin cuerpo cuando el recurso no existe:

```json
{
  "timestamp": "2026-11-06T12:30:24.220161200Z",
  "status": 401,
  "error": "Unauthorized",
  "message": "Token inválido o expirado",
  "path": "/api/usuarios/1"
}
```

| Código | Cuándo ocurre |
|---|---|
| `400 Bad Request` | Datos inválidos (falla una validación), JSON mal formado o parámetro faltante |
| `401 Unauthorized` | Sin token, token alterado o vencido, o email/contraseña incorrectos en el login |
| `403 Forbidden` | El rol no tiene permiso o el recurso pertenece a otra persona |
| `404 Not Found` | Recurso inexistente en una consulta autorizada o en una eliminación ADMIN; las consultas sujetas a propiedad pueden responder 403 |
| `405 Method Not Allowed` | Método HTTP no disponible para esa ruta |
| `406 Not Acceptable` | El encabezado Accept no admite el formato de respuesta |
| `409 Conflict` | El email ya está registrado |
| `429 Too Many Requests` | Login bloqueado por 15 minutos tras 5 intentos fallidos |
| `500 Internal Server Error` | Error inesperado (mensaje genérico; el detalle queda solo en el log) |

> En las operaciones protegidas por propiedad, un cliente que pide un recurso ajeno o inexistente recibe `403`. Esto no aplica al catálogo de productos, cuyo GET individual puede responder `404` a cualquier usuario autenticado.

---

## Roles y permisos

| Rol | Descripción |
|---|---|
| *Visitante* (sin login) | Registro, login y lectura de Swagger UI y OpenAPI; las rutas de negocio siguen protegidas |
| `CLIENTE` | Dueño de mascotas. Accede únicamente a sus propios datos y al catálogo de productos |
| `VETERINARIO` | Personal clínico. Consulta clientes y mascotas, gestiona expedientes médicos y el estado de las citas |
| `ADMIN` | Administración. Acceso total: usuarios, productos e inventario, ventas, notificaciones, recompensas y eliminaciones |

---

## Endpoints

**Propio** = el cliente solo puede usarlo con sus propios datos (verificado con `@PreAuthorize` y `Propiedad`).

### Públicos

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/usuarios/registro` | Registrar un usuario (siempre rol CLIENTE) |
| POST | `/auth/login` | Iniciar sesión y obtener el token |

### Sesión autenticada

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/auth/logout` | Revocar el JWT presentado en `Authorization` y responder `204` |

### Usuarios y mascotas

| Método | Ruta | CLIENTE | VETERINARIO | ADMIN |
|---|---|---|---|---|
| GET | `/api/usuarios` | — | — | ✅ |
| GET | `/api/usuarios/{id}` | Propio | ✅ | ✅ |
| PUT | `/api/usuarios/{id}` | Propio | — | ✅ |
| DELETE | `/api/usuarios/{id}` | — | — | ✅ |
| POST | `/api/mascotas/propietario/{propietarioId}` | Propio | ✅ | ✅ |
| GET | `/api/mascotas/propietario/{propietarioId}` | Propio | ✅ | ✅ |
| GET / PUT | `/api/mascotas/{id}` | Propio | ✅ | ✅ |
| DELETE | `/api/mascotas/{id}` | — | — | ✅ |

`PUT /api/usuarios/{id}` solo modifica nombre, apellido, teléfono y dirección (DTO `ActualizarUsuarioRequest`). No es posible cambiar el rol, el email ni la contraseña por esta vía.

### Citas y expedientes médicos

| Método | Ruta | CLIENTE | VETERINARIO | ADMIN |
|---|---|---|---|---|
| GET | `/api/citas` | — | ✅ | ✅ |
| POST | `/api/citas?mascotaId=&veterinarioId=&fechaHora=&motivo=` | Propio | ✅ | ✅ |
| GET | `/api/citas/{id}` | Propio | ✅ | ✅ |
| GET | `/api/citas/mascota/{mascotaId}` | Propio | ✅ | ✅ |
| PUT | `/api/citas/{id}/estado` | — | ✅ | ✅ |
| GET | `/api/citas/veterinario/{veterinarioId}` | — | ✅ | ✅ |
| GET | `/api/citas/entre-fechas?inicio=&fin=` | — | ✅ | ✅ |
| DELETE | `/api/citas/{id}` | — | — | ✅ |
| GET | `/api/expedientes/mascota/{mascotaId}` | Propio | ✅ | ✅ |
| GET | `/api/expedientes` | — | ✅ | ✅ |
| POST | `/api/expedientes?mascotaId=&veterinarioId=` | — | ✅ | ✅ |
| GET | `/api/expedientes/{id}` | — | ✅ | ✅ |
| DELETE | `/api/expedientes/{id}` | — | — | ✅ |

### Productos y ventas

| Método | Ruta | CLIENTE | VETERINARIO | ADMIN |
|---|---|---|---|---|
| GET | `/api/productos`, `/api/productos/{id}`, `/api/productos/categoria?categoria=` | ✅ | ✅ | ✅ |
| POST / PUT | `/api/productos`, `/api/productos/{id}` | — | — | ✅ |
| GET | `/api/productos/stock-bajo?cantidad=` | — | — | ✅ |
| DELETE | `/api/productos/{id}` | — | — | ✅ |
| POST | `/api/ventas?usuarioId=` | Propio | ✅ | ✅ |
| GET | `/api/ventas/{id}` | Propio | ✅ | ✅ |
| GET | `/api/ventas/usuario/{usuarioId}` | Propio | ✅ | ✅ |
| GET | `/api/ventas` | — | — | ✅ |

### Notificaciones y recompensas

| Método | Ruta | CLIENTE | VETERINARIO | ADMIN |
|---|---|---|---|---|
| POST | `/api/notificaciones/usuario/{usuarioId}` | — | — | ✅ |
| GET | `/api/notificaciones/{id}` | Propio | — | ✅ |
| GET | `/api/notificaciones/usuario/{usuarioId}` y `/no-leidas` | Propio | — | ✅ |
| PUT | `/api/notificaciones/{id}/leida` | Propio | — | ✅ |
| POST | `/api/recompensas/usuario/{usuarioId}` | — | — | ✅ |
| POST | `/api/recompensas/{id}/canjes` | Propio | Propio | ✅ |
| GET | `/api/recompensas/{id}` | Propio | Propio | ✅ |
| GET | `/api/recompensas/usuario/{usuarioId}` | Propio | Propio | ✅ |
| DELETE | `/api/notificaciones/{id}`, `/api/recompensas/{id}` | — | — | ✅ |

---

## Validación de entradas

Las reglas están en las entidades, en los DTO y en los parámetros de los controladores. Las expresiones reutilizables están en `validation/Patrones.java` y funcionan como **listas blancas**: definen qué caracteres se aceptan y rechazan el resto con `400`.

| Patrón | Acepta | Se usa en |
|---|---|---|
| `NOMBRE` | Solo letras (con tildes y ñ), separadas por espacio o guion | Nombres, apellidos, especie, raza, categoría |
| `TEXTO_SEGURO` | Texto libre **sin** `` < > " ' ` ; \ `` ni `--` | Dirección, descripciones, diagnósticos, mensajes, motivo de la cita |
| `TELEFONO` | `+` opcional y 8 a 12 dígitos | Teléfono |
| `PASSWORD` | 8 a 72 caracteres, con letras y números, sin espacios | Contraseña |

Además: `@Email`, `@Size`, `@Min`/`@Max` (stock, puntos), `@DecimalMin`/`@Digits` (precio), `@PastOrPresent` (fecha de nacimiento) y `@FutureOrPresent` (fecha de la cita).

**Ejemplo (XSS):** registrarse con `"nombre": "<script>alert(1)</script>"` responde `400` con `"nombre: Solo puede contener letras"`.

---

## Monitoreo de actividad sospechosa

MySQL guarda los intentos en `auth_login_attempts` bajo una clave derivada del correo canónico y la IP de la conexión. Se cuentan los fallos de los últimos 15 minutos. El quinto fallo responde `401` y activa un bloqueo de 15 minutos desde ese momento. Los siguientes intentos reciben `429`, incluso con la contraseña correcta. Un login exitoso antes del bloqueo elimina el contador. La hora y el bloqueo de fila de MySQL mantienen un conteo común entre instancias. Un proceso programado limpia registros vencidos.

`ActividadSospechosaService` escribe en el log con el nombre `SEGURIDAD` (en la consola y en `logs/petsalud.log`):

| Evento | Significado |
|---|---|
| `LOGIN_FALLIDO` | Email o contraseña incorrectos (con contador `n/5`) |
| `CUENTA_BLOQUEADA` | Se alcanzaron 5 fallos en 15 minutos |
| `LOGIN_RECHAZADO_POR_BLOQUEO` | Intento de login mientras la cuenta está bloqueada (responde `429`) |
| `LOGIN_EXITOSO` | Login correcto; reinicia el contador |
| `TOKEN_INVALIDO` | Token alterado, vencido o de un usuario eliminado |
| `ACCESO_SIN_TOKEN` | Petición a una ruta protegida sin token |
| `ACCESO_DENEGADO` | El rol no alcanza o el recurso pertenece a otra persona |

Ejemplo:

```
WARN ... SEGURIDAD : LOGIN_FALLIDO email=ge***@petsalud.cl ip=0:0:0:0:0:0:0:1 intentos=5/5
WARN ... SEGURIDAD : CUENTA_BLOQUEADA email=ge***@petsalud.cl ip=0:0:0:0:0:0:0:1 minutos=15
WARN ... SEGURIDAD : ACCESO_DENEGADO usuario=cl***@petsalud.cl ip=0:0:0:0:0:0:0:1 metodo=GET ruta=/api/usuarios
```

Cuidados del registro:

- Nunca se guardan contraseñas ni tokens.
- El email se oculta parcialmente.
- Se eliminan los saltos de línea de los datos recibidos, para evitar *log injection*.
- La IP se toma de la conexión real, no del encabezado `X-Forwarded-For`, que el cliente puede falsificar.

---

## Pruebas automatizadas y cobertura de Semana 8

Las clases están en `src/test/java/com/petsalud/backendpetsalud/`, organizadas por capa. `spring-boot-starter-test` incorpora JUnit Jupiter y Mockito con alcance `test`; `spring-security-test` aporta identidades de prueba y soporte de seguridad. No es necesario declarar versiones independientes de JUnit y Mockito.

### Qué se verifica

| Área | Escenarios principales |
|---|---|
| Citas | Fecha obligatoria y no pasada, estado inicial `Agendada`, mascota y propietario existentes, propietario con ID, profesional `VETERINARIO`, conflictos de horario, estados permitidos, consultas y eliminación |
| Expedientes | Asociación con mascota y veterinario, fecha, campos clínicos obligatorios, límite de 1000 caracteres, texto permitido, consultas y eliminación |
| Mascotas | Registro con propietario existente, actualización conservando propietario, citas y expedientes, consultas y eliminación |
| Ventas | Total con `BigDecimal`, distintas escalas, productos y usuario asociados, ficha completa, listas nulas o vacías, stock agotado y validación de todo el stock antes de descontar |
| Autorización | Accesos propios y ajenos, permisos de `CLIENTE`, `VETERINARIO` y `ADMIN`, restricciones de creación, consulta y eliminación |
| HAL y contrato OpenAPI | Enlaces dinámicos, listados vacíos, 201 con Location, esquemas de respuesta, campos obligatorios y referencias válidas |
| Seguridad HTTP | Respuestas `401`, `403`, `400` y `200`; filtro JWT, token revocado, identidad del veterinario y listado general de ventas reservado a ADMIN |
| JWT real | Firma correcta e incorrecta, expiración, emisor, audiencia y cambio de credenciales, usando claves exclusivas de prueba |

Los nombres `veterinarioId` y `veterinario` se conservan en el modelo y la API. El profesional asignado debe tener rol `VETERINARIO`; `ADMIN` representa al perfil administrativo. El permiso de quien solicita una operación es distinto del rol de la persona asignada al registro.

### Ejecutar las pruebas

Para comprobar una clase aislada, por ejemplo:

```bash
mvn -Dtest=ExpedienteMedicoServiceImplTest test
mvn -Dtest=MascotaServiceImplTest test
mvn -Dtest=VentaServiceImplTest test
mvn -Dtest=JwtUtilTest test
mvn -Dtest=ExpedienteMedicoHttpTest test
```

`ExpedienteMedicoHttpTest` cubre solicitudes HTTP de expedientes y del listado general de ventas. MockMvc usa la cadena de seguridad y el filtro reales, con servicios y dependencias simulados; `JwtUtilTest` prueba por separado la validación criptográfica real.

Para la **ejecución completa, los reportes y la comprobación del umbral**, ejecuta desde la raíz:

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
env -u SPRING_DATASOURCE_URL -u SPRING_JPA_HIBERNATE_DDL_AUTO mvn clean verify
```

`BackendpetsaludApplicationTests` activa el perfil `test`, definido en `src/test/resources/application-test.properties`. Usa `jdbc:h2:mem:petsalud_test`, usuario `sa`, una clave JWT artificial de prueba y `ddl-auto=create-drop`. No requiere MySQL ni sus credenciales para cargar el contexto. Las variables se retiran solo para este comando para que no sobrescriban la configuración H2; el entorno habitual de la terminal se conserva. No hace falta iniciar la API.

Para verificar únicamente el contexto:

```bash
env -u SPRING_DATASOURCE_URL -u SPRING_JPA_HIBERNATE_DDL_AUTO mvn -Dtest=BackendpetsaludApplicationTests test
```

H2 se utiliza únicamente en pruebas. La API normal sigue utilizando MySQL y `letrasypapeles_db` con los comandos de instalación. El modo de compatibilidad MySQL de H2 no demuestra que funcionen los scripts y consultas específicos de MySQL, ni sustituye pruebas de integración sobre ese motor.

### Resultados verificados

La ejecución final de Semana 8 registró **280 pruebas, 0 fallos, 0 errores y 0 omitidas** el 10 de diciembre de 2026. Incluye los casos anteriores y las pruebas nuevas de ensambladores, respuestas HAL, colecciones vacías, negociación de formato y permisos. Los casos parametrizados cuentan como ejecuciones independientes.

| Clase | Ejecuciones |
|---|---:|
| `BackendpetsaludApplicationTests` | 1 |
| `OpenApiContractTest` | 1 |
| `CitaControllerTest` | 8 |
| `CitaListadoGeneralTest` | 3 |
| `CitaPermisosTest` | 5 |
| `ExpedienteListadoGeneralTest` | 3 |
| `ExpedienteMedicoHttpTest` | 17 |
| `ExpedienteMedicoPermisosTest` | 13 |
| `MascotaNegociacionFormatoTest` | 2 |
| `MascotaPermisosTest` | 11 |
| `MetodoHttpNoPermitidoTest` | 1 |
| `ProductoHttpTest` | 10 |
| `RecompensaHttpTest` | 20 |
| `UsuarioControllerTest` | 3 |
| `UsuarioRegistroTest` | 4 |
| `VentaPermisosTest` | 12 |
| `ExpedienteMedicoValidacionTest` | 19 |
| `UsuarioMascotaTest` | 9 |
| `UsuarioValidacionTest` | 10 |
| `CitaModelAssemblerTest` | 3 |
| `ExpedienteMedicoModelAssemblerTest` | 6 |
| `MascotaModelAssemblerTest` | 2 |
| `ProductoModelAssemblerTest` | 2 |
| `RecompensaModelAssemblerTest` | 4 |
| `VentaModelAssemblerTest` | 5 |
| `JwtUtilTest` | 6 |
| `PropiedadMascotaTest` | 5 |
| `PropiedadTest` | 3 |
| `CitaServiceImplTest` | 23 |
| `EliminacionRecursoTest` | 10 |
| `ExpedienteMedicoServiceImplTest` | 11 |
| `MascotaServiceImplTest` | 9 |
| `RecompensaCanjeTest` | 8 |
| `UsuarioServiceImplTest` | 8 |
| `VentaServiceImplTest` | 23 |

### Reportes y cobertura

JaCoCo 0.8.13 conecta su agente con `prepare-agent` y genera reportes mediante `report` en la fase `verify`. Ejecutar únicamente `mvn test` no actualiza el HTML configurado para esa fase.

Después de la ejecución completa, abre en macOS:

```bash
open target/site/jacoco-semana6/index.html
```

| Reporte | Ubicación |
|---|---|
| Semana 6, citas, expedientes, mascotas y ventas | `target/site/jacoco-semana6/index.html` |
| Resultados XML y texto de Maven Surefire | `target/surefire-reports/` |
| Semana 5, citas y usuarios | `target/site/jacoco-citas-usuarios/index.html` |
| Semana 4, usuarios y ventas | `target/site/jacoco-usuarios-ventas/index.html` |

El resultado actual de Semana 8 es **245/247 líneas (99,19 %) y 46/46 ramas (100 %)**. Como antecedentes, el resultado histórico de Semana 6 fue **100 % de líneas (158/158) y ramas (46/46)**. La regresión de Semana 7 registró **162/162 líneas y 46/46 ramas**, también al 100 %, sobre el código actualizado. Se conserva el nombre `jacoco-semana6` para el reporte porque define el mismo alcance de ocho componentes, no la semana actual del proyecto. El alcance comprende exactamente:

- `CitaController` y `CitaServiceImpl`.
- `ExpedienteMedicoController` y `ExpedienteMedicoServiceImpl`.
- `MascotaController` y `MascotaServiceImpl`.
- `VentaController` y `VentaServiceImpl`.

**Este porcentaje no representa todo el backend.** Los nuevos controladores de Productos y Recompensas y los seis ensambladores tienen pruebas, pero no están incluidos en este reporte de ocho clases. JWT, propiedad, entidades y configuración de seguridad tienen pruebas, pero no forman parte del porcentaje de este reporte. Las columnas de instrucciones, ramas y líneas representan métricas diferentes. La ejecución `verificar-cobertura-semana6` de JaCoCo exige en `verify` una proporción de líneas cubiertas mínima de `0.80`, mediante `check`. La regla `BUNDLE` evalúa el conjunto de estas ocho clases, no cada clase individual. Si la cobertura conjunta baja del 80 %, `mvn verify` falla. `mvn test` no ejecuta esta comprobación.

Como antecedente, la entrega de Semana 5 registró 82 pruebas y 83,2 % de líneas en su propio alcance de cuatro clases de citas y usuarios. No debe compararse directamente con el porcentaje de Semana 6, que selecciona otras ocho clases. Los reportes anteriores se regeneran con el código actual y pueden diferir de sus resultados históricos.

Las evidencias finales posteriores al feedback son `S6_54_feedback_suite_completa_h2.png`, `S6_55_feedback_jacoco_umbral_80.png` y `S6_56_feedback_cobertura_final.png` en el material del informe. Conserva las capturas fuera del repositorio si no forman parte del código entregado. Revisa estas métricas después de cada modificación funcional.

### Mejoras derivadas de las pruebas

1. **Profesional del expediente:** se detectó que una cuenta CLIENTE podía quedar asociada como profesional. El servicio ahora exige `VETERINARIO` y rechaza también ADMIN y rol nulo. Esto es independiente de que ADMIN tenga permiso para solicitar la creación.
2. **Stock parcial:** se detectó que un producto disponible podía descontarse antes de descubrir otro agotado. Ahora se valida el stock de todos los productos antes de comenzar los descuentos.

### Feedback de Semana 5 incorporado

- **Roles del enunciado:** el código y las pruebas usan `CLIENTE`, `VETERINARIO` y `ADMIN`. Se adaptó la base local desde los nombres anteriores EMPLEADO y GERENTE y se verificó el enum de MySQL. Una copia antigua de la base debe migrar esos valores antes de iniciar esta versión; Hibernate no convierte automáticamente las cuentas existentes.
- **Fechas en el servicio:** `agendarCita` rechaza fechas nulas o pasadas antes de consultar repositorios. Dos ejecuciones nuevas comprueban el mensaje y la ausencia de consultas.
- **Contexto independiente de MySQL:** perfil `test`, dependencia H2 con alcance `test` y esquema temporal creado y eliminado durante las pruebas.
- **Cobertura exigida automáticamente:** JaCoCo `check` exige el mínimo del 80 % de líneas en las ocho clases declaradas.

### Alcance y límites de las evidencias

- Las pruebas unitarias de servicio usan repositorios simulados: comprueban reglas, asociaciones y llamadas. `VentaMysqlIT`, descrita por separado, añade persistencia real y rollback de ventas con MySQL; no verifica todas las cascadas JPA ni sustituye la suite unitaria.
- Las pruebas del modelo utilizan un Validator real. Las HTTP comprueban además el rechazo de un expediente sin diagnóstico y la aceptación de un cuerpo completo. No todas las llamadas directas al controlador activan `@Valid` o la cadena de seguridad.
- Las pruebas de permisos activan `@PreAuthorize` con identidades simuladas. La lógica real de propiedad se prueba por separado. Las pruebas HTTP del filtro simulan el validador JWT y el almacenamiento de revocaciones; no demuestran persistencia de revocaciones tras reinicios.
- La validación previa evita descontar stock si otro producto está agotado. Además, `@Transactional` y `VentaMysqlIT` verifican la reversión de ambas escrituras de inventario ante el rechazo de una venta en MySQL. Sigue pendiente comprobar y controlar las ventas concurrentes; la prueba no demuestra ese comportamiento.
- La disponibilidad de citas compara fecha y hora exactas; no modela intervalos de duración ni evita por sí sola reservas simultáneas entre instancias.
- `cancelarCita` elimina el registro mediante `deleteById`. Cambiar el estado a `Cancelada` conserva la cita: son operaciones diferentes.
- Un porcentaje de cobertura alto no demuestra ausencia de defectos ni cobertura de todos los escenarios posibles.

---

## Colección histórica de Postman de Semana 3

Para la actividad actual importa `openapi.json` de la raíz y sigue la sección **Documentación OpenAPI y HATEOAS de Semana 8**. La colección que sigue se conserva como antecedente y corresponde a la etapa de Semana 3. Después del cambio de roles, revisa sus datos y aserciones para usar `VETERINARIO` y `ADMIN`, y vuelve a ejecutarla antes de afirmar un resultado actual. Los nombres de variables como `emailGerente` y `emailEmpleado` son identificadores históricos de la colección.

La colección `postman/PetSalud_S3_Pruebas_Propiedad.postman_collection.json` tiene 41 peticiones ordenadas en 6 carpetas:

| Carpeta | Qué prueba |
|---|---|
| 0. Preparación | Login del gerente y del empleado; registro y login de dos clientes de prueba (A y B) y sus mascotas |
| 1. Usuarios | A ve y edita solo su usuario; intento de subirse a ADMIN (el rol se mantiene CLIENTE) |
| 2. Mascotas | A no ve ni edita la mascota de B; mascota inexistente: `403` para el cliente y `404` para el empleado |
| 3. Citas | A agenda citas solo para sus mascotas |
| 4. Historial médico | A ve el historial de su mascota; B no puede; un cliente no crea expedientes |
| 5. Compras, notificaciones y recompensas | Un cliente no compra a nombre de otro ni ve datos ajenos |

**Cómo ejecutarla:**

1. Postman → **Import** → seleccionar el archivo `.json`.
2. Revisar las variables de la colección `emailGerente`/`claveGerente` y `emailEmpleado`/`claveEmpleado` (deben ser usuarios existentes, ver paso 5 de la instalación).
3. Clic derecho en la colección → **Run collection** → **Run**.

Los tokens e ids se guardan automáticamente en variables. El resultado esperado documentado en la etapa original fue **43 pruebas aprobadas, 0 fallidas**; no corresponde a una nueva ejecución de Semana 6.

---

## Estructura del proyecto

```
src/main/java/com/petsalud/backendpetsalud/
├── config/              # Configuración de OpenAPI y ejemplos de errores
├── controller/          # Endpoints REST con @PreAuthorize y @Valid (incluye AuthController)
├── dto/                 # LoginRequest, AuthResponse, ActualizarUsuarioRequest, ErrorResponse
├── hateoas/             # Seis ensambladores de enlaces EntityModel/CollectionModel
├── entity/              # Entidades JPA con validaciones y enum Rol
├── exception/           # GlobalExceptionHandler, EmailDuplicadoException, CuentaBloqueadaException
├── jwt/                 # JwtUtil (crear/validar tokens) y JwtAuthFilter
├── repository/          # Repositorios Spring Data JPA (consultas parametrizadas)
├── security/            # SecurityConfig, Propiedad, UsuarioDetails(Service), manejadores 401/403
│   └── monitor/         # ActividadSospechosaService (log de seguridad y bloqueo)
├── service/             # Lógica de negocio
└── validation/          # Patrones (expresiones regulares reutilizables)
src/test/java/com/petsalud/backendpetsalud/
├── controller/          # Respuestas, permisos y pruebas HTTP de seguridad
├── entity/              # Validaciones de usuarios, mascotas y expedientes
├── hateoas/             # Enlaces dinámicos y asociaciones opcionales
├── jwt/                 # Firma, claims y credenciales con JwtUtil real
├── security/            # Comportamiento real de Propiedad con repositorios simulados
└── service/             # Reglas de citas, expedientes, mascotas, usuarios y ventas
openapi.json             # Especificación final de Semana 8, exportada desde /v3/api-docs
docs/semana7/            # Antecedentes: OpenAPI, colección y resultados de Semana 7
postman/                 # Colección histórica de seguridad de Semana 3
.env.example             # Plantilla de variables secretas (el .env real no se sube)
```

---

## CORS y encabezados de seguridad

Para un frontend que llama a la API desde otro origen, agrega `APP_CORS_ALLOWED_ORIGINS` al archivo `.env`. El valor es una lista de orígenes separados por comas, con esquema, host y puerto cuando corresponde. Por ejemplo, `APP_CORS_ALLOWED_ORIGINS=http://localhost:5173,https://app.example.com`. Una lista vacía bloquea las peticiones de navegador desde otros orígenes.

La política aplica a `/auth/**` y `/api/**`. Permite GET, POST, PUT y DELETE con los encabezados de solicitud `Authorization` y `Content-Type`. El navegador puede enviar un preflight sin token para comprobar la política. La solicitud protegida posterior requiere su Bearer.

La API JSON usa una CSP que bloquea la carga de recursos, la URL base, los formularios y el uso en marcos. HSTS se envía por HTTPS durante un año y aplica al host de la API. `Referrer-Policy: no-referrer` evita enviar la URL de origen.

| Escenario | Resultado esperado |
|---|---|
| Preflight desde un origen configurado, con método PUT y encabezados permitidos | `200` y `Access-Control-Allow-Origin` con el origen solicitado |
| Preflight desde un origen ajeno o con un método fuera de la política | `403` |
| Respuesta HTTPS de la API | `Content-Security-Policy`, `Strict-Transport-Security` y `Referrer-Policy` |

## Revocación y renovación del JWT

`POST /auth/logout` guarda en MySQL el `jti` y el vencimiento del token presentado. Todas las instancias que comparten esa base rechazan el token con `401`, incluso después de reiniciar. Los registros vencidos se limpian cada cinco minutos.

Para renovar la sesión, vuelve a autenticarte en `POST /auth/login`. La vigencia corta limita la exposición de un token y volver a pedir credenciales evita mantener otro token de larga duración. `JWT_EXPIRATION_MS` permite reducir la vigencia a partir de un segundo. Todas las instancias deben compartir la clave de firma, el emisor y la audiencia.

Ante una contraseña comprometida, actualízala para invalidar los JWT anteriores de esa cuenta. Si se compromete la clave de firma, rótala en todas las instancias para invalidar todos los JWT previos.

| Escenario | Resultado esperado |
|---|---|
| Cerrar sesión con un JWT vigente | `204`; la tabla conserva su `jti` hasta la expiración |
| Reutilizar el token revocado en otra instancia o tras un reinicio | `401` |
| Usar otro JWT vigente de la misma cuenta después del cierre de sesión | La solicitud sigue autorizada según el rol |
| Reutilizar un JWT después de cambiar la contraseña de su cuenta | `401` |

En la verificación local, dos instancias conectadas al mismo MySQL rechazaron con `401` el JWT revocado. El rechazo persistió tras reiniciar una instancia. También se comprobó que un segundo JWT siguió activo tras cerrar la primera sesión y dejó de funcionar después de cambiar la contraseña.

## Medidas de seguridad implementadas

| Amenaza | Medida |
|---|---|
| Acceso a datos de otros clientes (OWASP API1 – BOLA) | `@PreAuthorize` + `Propiedad`; `403` también para ids inexistentes |
| Escalamiento de privilegios | Rol `CLIENTE` forzado en el registro; DTO sin campo `rol` en la actualización; reglas por rol en ruta y método |
| Inyección SQL | Spring Data JPA con consultas parametrizadas + validación de entradas |
| XSS | Listas blancas que rechazan `< > " ' ;`; respuestas JSON; CSP explícita, `X-Content-Type-Options` y `X-Frame-Options` |
| CSRF | API sin estado (`STATELESS`) con token en el encabezado `Authorization`, sin cookies; por eso CSRF está deshabilitado |
| Fuerza bruta | Bloqueo de 15 minutos tras 5 intentos fallidos (`429`) |
| Token alterado o falso | Firma HS256 + verificación de emisor, audiencia, vigencia de 15 minutos y revocación por `jti` |
| Exposición de datos | Contraseña `WRITE_ONLY` (nunca se devuelve); `@JsonIgnore` en relaciones; errores genéricos; emails ocultos en el log |
| Exposición de secretos | Clave JWT y credenciales en `.env` (excluido de Git) |

## Matriz histórica de verificación del feedback de seguridad

| Control | Escenario probado | Resultado observado |
|---|---|---|
| Ventas y propiedad | Lista vacía con el ID propio. Cliente con una lista válida intenta comprar para otro usuario. | `400` y `403`, respectivamente. |
| Citas y expedientes | Cliente y empleado cambian el estado de una cita. Cliente consulta historiales propios y ajenos. Empleado y gerente intentan borrar un expediente. | Cita `403` para cliente y `200` para empleado, con estado persistido. Historial propio `200` y ajeno `403`. Borrado `403` para empleado y `204` para gerente. |
| CORS y encabezados | Preflight permitido y preflights con origen, método o encabezado ajeno. Solicitud HTTPS. | `200` para el permitido y `403` para los demás. CSP, HSTS y `Referrer-Policy` presentes por HTTPS. |
| Revocación de JWT | Logout y reutilización del mismo token en dos instancias, incluida una reiniciada. Cambio de contraseña. | Logout `204`; token revocado `401` en ambas instancias. Tokens anteriores al cambio de contraseña recibieron `401`. |
| Bloqueo de login | Ocho intentos simultáneos repartidos entre dos instancias sobre la misma cuenta e IP. Reinicio con bloqueo vigente y simulación del vencimiento. | Cinco `401` y tres `429`. MySQL conservó cinco fallos y el bloqueo sobrevivió al reinicio. Al simular el vencimiento, la contraseña correcta volvió a dar `200`. |

## Feedback de Semana 6 incorporado con MySQL

`VentaServiceImpl.realizarVenta` usa `@Transactional`: el descuento de inventario y el registro de la venta se confirman juntos. Una excepción de ejecución revierte la operación completa.

`VentaMysqlIT` es una prueba de integración adicional, separada de la suite habitual (280 pruebas en Semana 8). Requiere MySQL real y una base **exclusiva y desechable** llamada `petsalud_it_...`. No utiliza `letrasypapeles_db` ni H2. El esquema se recrea al iniciar esta prueba.

- Caso de éxito: confirma la venta, sus dos asociaciones y los descuentos de ambos productos.
- Caso de fallo: una restricción CHECK temporal de MySQL rechaza el INSERT de la venta. Un espía del repositorio fuerza previamente el envío de los UPDATE mediante `EntityManager.flush()` y después persiste la venta en MySQL real. Se verifica el stock descontado dentro de la transacción y, tras el fallo, el stock original, cero ventas y cero asociaciones mediante consultas nuevas. La restricción se elimina en `finally`.
- La clase de pruebas no aporta una transacción envolvente: se comprueba la transacción del servicio. Esto no demuestra protección frente a ventas concurrentes.

Con la base de pruebas ya creada y las variables `MYSQL_IT_URL`, `MYSQL_IT_USER` y `MYSQL_IT_PASSWORD` configuradas en tu terminal, ejecuta:

```bash
mvn -Dtest=VentaMysqlIT test
```

Ejemplo de URL: `jdbc:mysql://localhost:3306/petsalud_it_feedback_s6`. No guardes contraseñas en el repositorio. El nombre terminado en `IT` evita ejecutar esta prueba accidentalmente con `mvn test`; ejecútala explícitamente y conserva su resultado por separado del de la suite habitual.


Verificación del feedback ejecutada el 5 de diciembre de 2026: **2 pruebas de integración aprobadas**, sin fallos ni errores, en MySQL 9.6.0 sobre `petsalud_it_feedback_s6`. Las **189 pruebas habituales** también aprobaron con `mvn verify`. La prueba de integración se ejecuta por separado; no se incluye en ese recuento ni amplía el alcance declarado de cobertura.

Para configurar las variables en zsh sin escribir la contraseña en el historial:

```bash
export MYSQL_IT_URL='jdbc:mysql://localhost:3306/petsalud_it_feedback_s6'
export MYSQL_IT_USER='petsalud_app'
read -rs 'MYSQL_IT_PASSWORD?Contraseña de MySQL para pruebas: '
echo
export MYSQL_IT_PASSWORD
mvn -Dtest=VentaMysqlIT test
unset MYSQL_IT_PASSWORD
```

El error de restricción `rechazar_venta_it` que aparece en el log es el fallo intencional del caso de rollback; la ejecución completa debe terminar en `BUILD SUCCESS`.

---

## Limitaciones y mejoras futuras

- HTTPS obligatorio en producción.
- Rotación periódica de la clave JWT.

---

**Equipo:** Cinthya Guzmán, Mercedes Malandrino y Matías Suárez – Duoc UC Online, Analista Programador

### Verificación del canje de Semana 8

`docs/semana8/verificacion-canje.json` registra una comprobación HTTP real con MySQL: asignación 201, rechazo de canje ajeno 403, descuento parcial 200, saldo insuficiente 400 sin modificar el saldo y canje total con saldo cero. La recompensa temporal se eliminó al finalizar. El bloqueo pesimista está configurado; esta comprobación no es una prueba de carga concurrente.
