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

    @Bean
    public OpenApiCustomizer ejemplosDeErrores() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }

            openApi.getPaths().forEach((ruta, detalle) -> {
                // Ajustamos únicamente las dos áreas documentadas esta semana.
                if (!ruta.startsWith("/api/citas")
                        && !ruta.startsWith("/api/mascotas")
                        && !ruta.startsWith("/api/productos")) {
                    return;
                }

                detalle.readOperations().forEach(operacion -> {
                    if (operacion.getResponses() == null) {
                        return;
                    }

                    operacion.getResponses().forEach((codigo, respuesta) -> {
                        String mensaje = switch (codigo) {
                            case "400" -> "Solicitud mal formada";
                            case "401" -> "Se requiere un token de acceso";
                            case "403" -> "No tiene permisos para este recurso";
                            case "500" -> "Error interno del servidor";
                            default -> null;
                        };

                        // No modificamos respuestas exitosas ni errores sin body.
                        if (mensaje == null || respuesta.getContent() == null) {
                            return;
                        }

                        var contenido =
                                respuesta.getContent().get("application/json");

                        if (contenido == null || contenido.getSchema() == null
                                || !"#/components/schemas/ErrorResponse".equals(
                                contenido.getSchema().get$ref())) {
                            return;
                        }

                        HttpStatus estado =
                                HttpStatus.valueOf(Integer.parseInt(codigo));

                        // El ID 2 es ilustrativo, no una consulta real.
                        String rutaEjemplo =
                                ruta.replaceAll("\\{[^}]+\\}", "2");

                        Map<String, Object> cuerpo = new LinkedHashMap<>();
                        cuerpo.put("timestamp", "2027-01-20T13:00:00Z");
                        cuerpo.put("status", estado.value());
                        cuerpo.put("error", estado.getReasonPhrase());
                        cuerpo.put("message", mensaje);
                        cuerpo.put("path", rutaEjemplo);

                        // El ejemplo específico prevalece sobre los ejemplos
                        // genéricos de los campos del modelo ErrorResponse.
                        contenido.setExample(null);
                        contenido.setExamples(Map.of(
                                "Error " + codigo,
                                new Example()
                                        .description(
                                                "Ejemplo ilustrativo. El mensaje "
                                                        + "real depende de la causa."
                                        )
                                        .value(cuerpo)
                        ));
                    });
                });
            });
        };
    }

}