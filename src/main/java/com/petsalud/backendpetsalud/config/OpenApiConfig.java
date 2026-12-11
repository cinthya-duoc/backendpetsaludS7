package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.swagger.v3.oas.models.examples.Example;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.http.HttpStatus;

import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI petsaludOpenApi() {
        return new OpenAPI()
                // Información general que aparece al inicio de Swagger UI.
                .info(new Info()
                        .title("API Clínica Veterinaria PetSalud")
                        .version("1.0.0")
                        .description(
                                "API para gestionar usuarios, mascotas, citas, "
                                        + "expedientes médicos y ventas. "
                                        + "Los accesos dependen de los roles CLIENTE, "
                                        + "VETERINARIO y ADMIN y de la propiedad del recurso."
                        ))
                .components(
                        new io.swagger.v3.oas.models.Components()
                                // Define cómo enviar el token a los endpoints.
                                .addSecuritySchemes(
                                        "bearerAuth",
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")
                                                .description(
                                                        "Introduce únicamente el JWT, "
                                                                + "sin escribir el prefijo Bearer."
                                                )
                                )
                );
    }

    /** Genera ejemplos por operación sin publicar example junto con examples. */
    @Bean
    public OpenApiCustomizer ejemplosDeErrores() {
        return openApi -> {
            if (openApi.getPaths() == null) return;
            completarEsquemasHal(openApi);
            if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null
                    || !openApi.getComponents().getSchemas().containsKey("ErrorResponse")) {
                throw new IllegalStateException("Falta el esquema ErrorResponse en OpenAPI");
            }
            openApi.getPaths().forEach((ruta, detalle) -> {
                boolean documentada = java.util.List.of("mascotas", "citas", "expedientes", "productos", "ventas", "recompensas")
                        .stream().anyMatch(area -> ruta.startsWith("/api/" + area));
                if (!documentada) return;
                detalle.readOperationsMap().forEach((metodo, operacion) -> {
                    if (operacion.getResponses() == null) return;
                    operacion.getResponses().forEach((codigo, respuesta) -> {
                        if (respuesta.getContent() == null) return;
                        var contenido = respuesta.getContent().get("application/json");
                        if (contenido == null || contenido.getSchema() == null) return;
                        String referencia = contenido.getSchema().get$ref();
                        if (!"#/components/schemas/ErrorResponse".equals(referencia)) {
                            // Un cambio de nombre no debe desactivar los ejemplos silenciosamente.
                            if (Integer.parseInt(codigo) >= 400) {
                                throw new IllegalStateException("Referencia de error inesperada: " + referencia);
                            }
                            return;
                        }
                        Map<String, String> mensajes = new LinkedHashMap<>();
                        if (codigo.equals("400")) {
                            mensajes.put("Solicitud inválida", "Solicitud mal formada");
                            if (metodo == io.swagger.v3.oas.models.PathItem.HttpMethod.POST && ruta.equals("/api/citas")) {
                                mensajes.put("Fecha pasada", "La fecha de la cita es obligatoria y no puede estar en el pasado");
                                mensajes.put("Rol inválido", "El usuario asignado debe tener rol VETERINARIO");
                                mensajes.put("Horario ocupado", "El empleado ya tiene una cita en ese horario");
                            } else if (ruta.endsWith("/canjes")) {
                                mensajes.put("Saldo insuficiente", "Saldo de puntos insuficiente");
                                mensajes.put("Cantidad inválida", "El canje requiere entre 1 y 10000 puntos");
                            } else if (ruta.endsWith("/estado")) {
                                mensajes.put("Estado inválido", "Estado de cita no permitido");
                            } else if (metodo == io.swagger.v3.oas.models.PathItem.HttpMethod.POST && ruta.equals("/api/ventas")) {
                                mensajes.put("Productos ausentes", "La venta requiere al menos un producto");
                            } else if (metodo == io.swagger.v3.oas.models.PathItem.HttpMethod.POST && ruta.startsWith("/api/mascotas")) {
                                mensajes.put("Propietario inexistente", "Propietario no encontrado");
                            } else if (metodo == io.swagger.v3.oas.models.PathItem.HttpMethod.POST && ruta.equals("/api/expedientes")) {
                                mensajes.put("Profesional inválido", "El usuario asignado debe tener rol VETERINARIO");
                            } else if (metodo == io.swagger.v3.oas.models.PathItem.HttpMethod.POST && ruta.equals("/api/productos")) {
                                mensajes.put("Nombre repetido", "El producto ya existe");
                            } else if (metodo == io.swagger.v3.oas.models.PathItem.HttpMethod.POST && ruta.startsWith("/api/recompensas")) {
                                mensajes.put("Titular inexistente", "Usuario no encontrado");
                            }
                        } else {
                            String mensaje = switch (codigo) {
                                case "401" -> "Se requiere un token de acceso";
                                case "403" -> "No tiene permisos para este recurso";
                                case "404" -> "Recurso no encontrado";
                                case "406" -> "Formato de respuesta no admitido. Revisa el encabezado Accept";
                                case "500" -> "Error interno del servidor";
                                default -> null;
                            };
                            if (mensaje != null) mensajes.put("Error " + codigo, mensaje);
                        }
                        if (mensajes.isEmpty()) return;
                        Map<String, Example> ejemplos = new LinkedHashMap<>();
                        mensajes.forEach((nombre, mensaje) -> {
                            HttpStatus estado = HttpStatus.valueOf(Integer.parseInt(codigo));
                            Map<String, Object> cuerpo = new LinkedHashMap<>();
                            cuerpo.put("timestamp", "2026-12-10T18:00:00Z");
                            cuerpo.put("status", estado.value());
                            cuerpo.put("error", estado.getReasonPhrase());
                            cuerpo.put("message", mensaje);
                            cuerpo.put("path", ruta.replaceAll("\\{[^}]+\\}", "2"));
                            ejemplos.put(nombre, new Example().description("Ejemplo de una causa posible; el mensaje depende de la solicitud.").value(cuerpo));
                        });
                        // Instancia nueva: evita que el serializador conserve example:null.
                        respuesta.getContent().put("application/json", new io.swagger.v3.oas.models.media.MediaType()
                                .schema(contenido.getSchema()).examples(ejemplos));
                    });
                });
            });
        };
    }
    /** Resuelve los tipos HAL reales: ejemplos y esquema deben describir el mismo cuerpo. */
    private void completarEsquemasHal(OpenAPI api) {
        var convertidor = io.swagger.v3.core.converter.ModelConverters.getInstance();
        for (Class<?> controlador : java.util.List.of(
                com.petsalud.backendpetsalud.controller.CitaController.class,
                com.petsalud.backendpetsalud.controller.MascotaController.class,
                com.petsalud.backendpetsalud.controller.ExpedienteMedicoController.class,
                com.petsalud.backendpetsalud.controller.ProductoController.class,
                com.petsalud.backendpetsalud.controller.VentaController.class,
                com.petsalud.backendpetsalud.controller.RecompensaController.class)) {
            for (var metodo : controlador.getDeclaredMethods()) {
                if (!org.springframework.http.ResponseEntity.class.equals(metodo.getReturnType())) continue;
                var tipo = org.springframework.core.ResolvableType.forMethodReturnType(metodo).getGeneric(0);
                if (tipo.resolve() == null || !org.springframework.hateoas.RepresentationModel.class.isAssignableFrom(tipo.resolve())) continue;
                var resuelto = convertidor.resolveAsResolvedSchema(new io.swagger.v3.core.converter.AnnotatedType(tipo.getType()).resolveAsRef(true));
                resuelto.referencedSchemas.forEach(api.getComponents()::addSchemas);
                api.getPaths().values().forEach(detalle -> detalle.readOperations().stream()
                        .filter(op -> metodo.getName().equals(op.getOperationId()))
                        .forEach(op -> op.getResponses().values().forEach(respuesta -> {
                            if (respuesta.getContent() != null && respuesta.getContent().containsKey("application/hal+json")) {
                                respuesta.getContent().get("application/hal+json").setSchema(resuelto.schema);
                            }
                        })));
            }
        }
        // Java acepta propiedades Unicode que no pertenecen al dialecto portable de OAS 3.0.
        // El patrón sigue ejecutándose en Bean Validation; el contrato explica esa restricción.
        api.getComponents().getSchemas().values().forEach(this::patronPortable);
        api.getPaths().values().forEach(detalle -> detalle.readOperations().forEach(op -> {
            if (op.getParameters() != null) op.getParameters().forEach(parametro -> patronPortable(parametro.getSchema()));
        }));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void patronPortable(io.swagger.v3.oas.models.media.Schema esquema) {
        if (esquema == null) return;
        if (esquema.getPattern() != null && esquema.getPattern().contains("\\p{")) {
            esquema.setPattern(null);
            esquema.setDescription((esquema.getDescription() == null ? "" : esquema.getDescription() + ". ")
                    + "El servidor admite letras Unicode separadas por espacio o guion, mediante Bean Validation.");
        }
        if (esquema.getProperties() != null) esquema.getProperties().values()
                .forEach(valor -> patronPortable((io.swagger.v3.oas.models.media.Schema) valor));
        patronPortable(esquema.getItems());
    }
}
