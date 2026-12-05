package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ErrorResponse;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.service.CitaService;
import com.petsalud.backendpetsalud.validation.Patrones;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.media.ArraySchema;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
// Agrupa las operaciones en Swagger y declara que necesitan un JWT.
@Tag(name = "Citas", description = "Programación y gestión de citas veterinarias")
@SecurityRequirement(name = "bearerAuth")
public class CitaController {

    @Autowired
    private CitaService citaService;

    // Documentación del contrato; las reglas de seguridad siguen siendo reales.
    @Operation(
            summary = "Agendar una cita",
            description = "Crea una cita con estado Agendada. "
                    + "CLIENTE solo puede agendar para sus mascotas. "
                    + "VETERINARIO y ADMIN pueden agendar para otras mascotas. "
                    + "El profesional asignado debe tener rol VETERINARIO. "
                    + "Los datos se envían como parámetros de consulta, sin body."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Cita creada correctamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Cita.class),
                            examples = @ExampleObject(
                                    name = "Cita agendada",
                                    value = """
                                            {
                                              "id": 10,
                                              "fechaHora": "2027-01-20T10:00:00",
                                              "estado": "Agendada",
                                              "motivo": "Control general",
                                              "mascota": {"id": 2},
                                              "veterinario": {"id": 4}
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parámetros inválidos, fecha pasada, "
                            + "referencias inexistentes, profesional sin el rol "
                            + "requerido o mismo veterinario con horario ocupado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Acceso denegado por permisos o propiedad",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PreAuthorize("hasAnyAuthority('VETERINARIO','ADMIN') or @propiedad.esDuenoDeMascota(#mascotaId, authentication)")
    @PostMapping
    public ResponseEntity<Cita> agendarCita(
            @Parameter(
                    description = "Identificador de la mascota que recibirá atención",
                    example = "2",
                    required = true
            )
            @RequestParam Long mascotaId,

            @Parameter(
                    description = "Identificador de una cuenta con rol VETERINARIO",
                    example = "4",
                    required = true
            )
            @RequestParam Long veterinarioId,

            @Parameter(
                    description = "Fecha y hora local sin zona horaria, "
                            + "en formato ISO. No puede estar en el pasado",
                    example = "2027-01-20T10:00:00",
                    required = true
            )
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            @FutureOrPresent(message = "La cita no puede ser en el pasado")
            LocalDateTime fechaHora,

            @Parameter(
                    description = "Motivo obligatorio, máximo 200 caracteres "
                            + "y sujeto a la validación de texto permitido",
                    example = "Control general",
                    required = true
            )
            @RequestParam
            @NotBlank
            @Size(max = 200)
            @Pattern(
                    regexp = Patrones.TEXTO_SEGURO,
                    message = "Contiene caracteres no permitidos"
            )
            String motivo) {

        // Se conserva la lógica original: la documentación no cambia el servicio.
        Cita nuevaCita = citaService.agendarCita(
                mascotaId, veterinarioId, fechaHora, motivo
        );
        return ResponseEntity.ok(nuevaCita);
    }

    @Operation(
            summary = "Consultar una cita por su identificador",
            description = "CLIENTE solo puede consultar citas de sus mascotas. "
                    + "VETERINARIO y ADMIN pueden consultar cualquier cita. "
                    + "Para un cliente, una cita inexistente o ajena produce 403. "
                    + "Para el personal autorizado, una cita inexistente produce 404."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Cita encontrada",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Cita.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "El identificador no tiene un formato numérico válido",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "La cita es ajena o inexistente para el cliente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cita no encontrada para el personal autorizado",
                    // El controlador devuelve 404 sin cuerpo.
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PreAuthorize("hasAnyAuthority('VETERINARIO','ADMIN') or @propiedad.esDuenoDeCita(#id, authentication)")
    @GetMapping("/{id}")
    public ResponseEntity<Cita> obtenerCitaPorId(
            @Parameter(
                    description = "Identificador de la cita que se desea consultar",
                    example = "10",
                    required = true
            )
            @PathVariable Long id) {

        // Se conserva la consulta y la respuesta original del controlador.
        return citaService.obtenerCitaPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Cambiar el estado de una cita",
            description = "Permite a VETERINARIO y ADMIN cambiar el estado "
                    + "a Agendada, Cancelada o Completada. "
                    + "El estado se envía como parámetro de consulta, sin body. "
                    + "Cambiar a Cancelada conserva el registro de la cita."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Estado actualizado correctamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Cita.class),
                            examples = @ExampleObject(
                                    name = "Cita completada",
                                    value = """
                                        {
                                          "id": 10,
                                          "fechaHora": "2027-01-20T10:00:00",
                                          "estado": "Completada",
                                          "motivo": "Control general",
                                          "mascota": {"id": 2},
                                          "veterinario": {"id": 4}
                                        }
                                        """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Estado no permitido, parámetro ausente, "
                            + "identificador mal formado o cita inexistente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "El usuario no tiene rol VETERINARIO ni ADMIN",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })

    @PreAuthorize("hasAnyAuthority('VETERINARIO','ADMIN')")
    @PutMapping("/{id}/estado")
    public ResponseEntity<Cita> actualizarEstadoCita(
            @Parameter(
                    description = "Identificador de la cita que se actualizará",
                    example = "10",
                    required = true
            )
            @PathVariable Long id,

            @Parameter(
                    description = "Nuevo estado; distingue mayúsculas y minúsculas",
                    required = true,
                    example = "Completada",
                    schema = @Schema(
                            type = "string",
                            allowableValues = {
                                    "Agendada", "Cancelada", "Completada"
                            }
                    )
            )
            @RequestParam
            @Pattern(
                    regexp = "^(Agendada|Cancelada|Completada)$",
                    message = "Estado inválido: use Agendada, Cancelada o Completada"
            )
            String estado) {

        // Se mantiene la validación y actualización del servicio existente.
        Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
        return ResponseEntity.ok(citaActualizada);
    }

    @Operation(
            summary = "Eliminar una cita",
            description = "Solo ADMIN puede eliminar el registro de una cita. "
                    + "Esta operación no cambia el estado a Cancelada. "
                    + "Para conservar el historial, utiliza el cambio de estado."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Eliminación procesada, sin contenido de respuesta",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "El identificador no tiene un formato numérico válido",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "El usuario no tiene rol ADMIN",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno inesperado, por ejemplo, "
                            + "una restricción de integridad al eliminar",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PreAuthorize("hasAuthority('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelarCita(
            @Parameter(
                    description = "Identificador de la cita que se eliminará",
                    example = "10",
                    required = true
            )
            @PathVariable Long id) {

        // Se conserva la eliminación física implementada por el servicio.
        citaService.cancelarCita(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Consultar las citas de una mascota",
            description = "CLIENTE solo puede consultar las citas de sus mascotas. "
                    + "VETERINARIO y ADMIN pueden consultar las de cualquier mascota. "
                    + "Si no hay citas, devuelve una lista vacía. "
                    + "Para el cliente, una mascota ajena o inexistente produce 403."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de citas; puede estar vacía",
                    content = @Content(
                            mediaType = "application/json",
                            // La respuesta es un arreglo de citas, no una cita única.
                            array = @ArraySchema(
                                    schema = @Schema(implementation = Cita.class)
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Con citas",
                                            value = """
                                                [
                                                  {
                                                    "id": 10,
                                                    "fechaHora": "2027-01-20T10:00:00",
                                                    "estado": "Agendada",
                                                    "motivo": "Control general",
                                                    "mascota": {"id": 2},
                                                    "veterinario": {"id": 4}
                                                  }
                                                ]
                                                """
                                    ),
                                    @ExampleObject(
                                            name = "Sin citas",
                                            value = "[]"
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "El identificador no tiene un formato numérico válido",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "La mascota es ajena o inexistente para el cliente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PreAuthorize("hasAnyAuthority('VETERINARIO','ADMIN') or @propiedad.esDuenoDeMascota(#mascotaId, authentication)")
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<List<Cita>> listarCitasPorMascota(
            @Parameter(
                    description = "Identificador de la mascota cuyas citas se consultan",
                    example = "2",
                    required = true
            )
            @PathVariable Long mascotaId) {

        // Se conserva la consulta existente y su respuesta como lista.
        List<Cita> citas = citaService.listarCitasPorMascota(mascotaId);
        return ResponseEntity.ok(citas);
    }
    @Operation(
            summary = "Consultar las citas de un veterinario",
            description = "Disponible para VETERINARIO y ADMIN. "
                    + "Devuelve las citas asociadas al identificador indicado. "
                    + "El servicio actual no verifica previamente que el usuario "
                    + "exista ni que tenga rol VETERINARIO; "
                    + "si no encuentra citas, devuelve una lista vacía."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de citas; puede estar vacía",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(implementation = Cita.class)
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Con citas",
                                            value = """
                                                [
                                                  {
                                                    "id": 10,
                                                    "fechaHora": "2027-01-20T10:00:00",
                                                    "estado": "Agendada",
                                                    "motivo": "Control general",
                                                    "mascota": {"id": 2},
                                                    "veterinario": {"id": 4}
                                                  }
                                                ]
                                                """
                                    ),
                                    @ExampleObject(
                                            name = "Sin citas",
                                            value = "[]"
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "El identificador no tiene un formato numérico válido",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "El usuario no tiene rol VETERINARIO ni ADMIN",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/veterinario/{veterinarioId}")
    public ResponseEntity<List<Cita>> listarCitasPorVeterinario(
            @Parameter(
                    description = "Identificador del veterinario cuyas citas se consultan",
                    example = "4",
                    required = true
            )
            @PathVariable Long veterinarioId) {

        // Los permisos de esta ruta se aplican en SecurityConfig.
        // Conservamos la consulta existente, sin añadir validaciones nuevas.
        List<Cita> citas =
                citaService.listarCitasPorVeterinario(veterinarioId);
        return ResponseEntity.ok(citas);
    }

    @Operation(
            summary = "Consultar citas entre dos fechas",
            description = "Disponible para VETERINARIO y ADMIN. "
                    + "Devuelve las citas comprendidas entre inicio y fin, "
                    + "incluyendo ambos límites. "
                    + "Las fechas se envían como parámetros de consulta "
                    + "en formato ISO, sin zona horaria. "
                    + "Si no hay coincidencias, devuelve una lista vacía. "
                    + "Actualmente no se valida que inicio sea anterior a fin."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de citas del intervalo; puede estar vacía",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(implementation = Cita.class)
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Con citas",
                                            value = """
                                                [
                                                  {
                                                    "id": 10,
                                                    "fechaHora": "2027-01-20T10:00:00",
                                                    "estado": "Agendada",
                                                    "motivo": "Control general",
                                                    "mascota": {"id": 2},
                                                    "veterinario": {"id": 4}
                                                  }
                                                ]
                                                """
                                    ),
                                    @ExampleObject(
                                            name = "Sin citas",
                                            value = "[]"
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Fecha con formato inválido o parámetro obligatorio ausente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "El usuario no tiene rol VETERINARIO ni ADMIN",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/entre-fechas")
    public ResponseEntity<List<Cita>> listarCitasEntreFechas(
            @Parameter(
                    description = "Inicio del intervalo, incluido",
                    example = "2027-01-20T00:00:00",
                    required = true
            )
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime inicio,

            @Parameter(
                    description = "Fin del intervalo, incluido",
                    example = "2027-01-20T23:59:59",
                    required = true
            )
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fin) {

        // Conservamos la consulta por intervalo y los permisos de SecurityConfig.
        List<Cita> citas = citaService.listarCitasEntreFechas(inicio, fin);
        return ResponseEntity.ok(citas);
    }
}