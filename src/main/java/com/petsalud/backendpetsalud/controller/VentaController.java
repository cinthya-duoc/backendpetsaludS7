package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.service.VentaService;
import com.petsalud.backendpetsalud.hateoas.VentaModelAssembler;
import com.petsalud.backendpetsalud.dto.ErrorResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/ventas")
@Tag(name = "Ventas", description = "Compras, productos asociados y consultas según rol y propiedad")
@SecurityRequirement(name = "bearerAuth")
public class VentaController {
    @Autowired
    private VentaService ventaService;
    @Autowired
    private VentaModelAssembler ventaModelAssembler;

    @Operation(summary = "Registrar una venta", description = "CLIENTE compra solo a su nombre; VETERINARIO y ADMIN pueden registrar para otros usuarios. usuarioId se envía por query y el body es una lista no vacía de IDs positivos de productos. Cada producto aporta una unidad. La validación de stock y la transacción permanecen en el servicio. Devuelve HAL con enlaces según el rol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta con enlaces de navegación", useReturnTypeSchema = true,
                    content = @Content(mediaType = "application/hal+json", examples = {
                            @ExampleObject(name = "Con datos", description = "IDs ilustrativos y relaciones abreviadas. "
                                    + "productos es un enlace o una lista de enlaces según la cantidad. "
                                    + "Solo ADMIN recibe ventas hacia el listado general.", value = """
                                    {
                                      "id": 1,
                                      "fecha": "2026-12-10T10:00:00",
                                      "total": 3700.0,
                                      "usuario": {
                                        "id": 3
                                      },
                                      "productos": [
                                        {
                                          "id": 1
                                        },
                                        {
                                          "id": 2
                                        }
                                      ],
                                      "_links": {
                                        "self": {
                                          "href": "http://localhost:8080/api/ventas/1"
                                        },
                                        "ventas-usuario": {
                                          "href": "http://localhost:8080/api/ventas/usuario/3"
                                        },
                                        "productos": [
                                          {
                                            "href": "http://localhost:8080/api/productos/1"
                                          },
                                          {
                                            "href": "http://localhost:8080/api/productos/2"
                                          }
                                        ]
                                      }
                                    }
                                    """)
                    })),
            @ApiResponse(responseCode = "400", description = "Usuario o productos inválidos o inexistentes, ficha incompleta, lista vacía o stock insuficiente",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 400,
                                      "error": "Bad Request",
                                      "message": "Solicitud de venta inválida",
                                      "path": "/api/ventas"
                                    }
                                    """))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 401,
                                      "error": "Unauthorized",
                                      "message": "Se requiere un token de acceso",
                                      "path": "/api/ventas"
                                    }
                                    """))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o la venta o el usuario no corresponden al cliente",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 403,
                                      "error": "Forbidden",
                                      "message": "No tiene permisos para este recurso",
                                      "path": "/api/ventas"
                                    }
                                    """))),
            @ApiResponse(responseCode = "406", description = "Accept no admite el formato HAL",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 406,
                                      "error": "Not Acceptable",
                                      "message": "Formato de respuesta no admitido. Revisa el encabezado Accept",
                                      "path": "/api/ventas"
                                    }
                                    """))),
            @ApiResponse(responseCode = "500", description = "Error interno inesperado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 500,
                                      "error": "Internal Server Error",
                                      "message": "Error interno del servidor",
                                      "path": "/api/ventas"
                                    }
                                    """)))
    })
    @PreAuthorize("hasAnyAuthority('VETERINARIO','ADMIN') or @propiedad.esUsuario(#usuarioId, authentication)")
    @PostMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<Venta>> realizarVenta(
            @Parameter(description = "Identificador del titular de la compra", example = "3", required = true)
            @RequestParam @Positive Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "IDs de los productos a comprar, una unidad por producto", required = true,
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(type = "integer", format = "int64", minimum = "1")),
                            examples = @ExampleObject(value = "[1, 2]")))
            @RequestBody @NotEmpty List<@NotNull @Positive Long> productosIds) {
        // El servicio conserva el cálculo, la validación de inventario y la transacción.
        Venta nuevaVenta = ventaService.realizarVenta(usuarioId, productosIds);
        return ResponseEntity.ok(ventaModelAssembler.toModel(nuevaVenta));
    }

    @Operation(summary = "Consultar una venta por su identificador", description = "CLIENTE consulta sus ventas; VETERINARIO y ADMIN pueden consultar otras. Una venta ajena o inexistente produce 403 para CLIENTE. Para el personal una venta ausente responde 404 sin cuerpo. Los enlaces se adaptan al rol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta con enlaces de navegación", useReturnTypeSchema = true,
                    content = @Content(mediaType = "application/hal+json", examples = {
                            @ExampleObject(name = "Con datos", description = "IDs ilustrativos y relaciones abreviadas. "
                                    + "productos es un enlace o una lista de enlaces según la cantidad. "
                                    + "Solo ADMIN recibe ventas hacia el listado general.", value = """
                                    {
                                      "id": 1,
                                      "fecha": "2026-12-10T10:00:00",
                                      "total": 3700.0,
                                      "usuario": {
                                        "id": 3
                                      },
                                      "productos": [
                                        {
                                          "id": 1
                                        },
                                        {
                                          "id": 2
                                        }
                                      ],
                                      "_links": {
                                        "self": {
                                          "href": "http://localhost:8080/api/ventas/1"
                                        },
                                        "ventas-usuario": {
                                          "href": "http://localhost:8080/api/ventas/usuario/3"
                                        },
                                        "productos": [
                                          {
                                            "href": "http://localhost:8080/api/productos/1"
                                          },
                                          {
                                            "href": "http://localhost:8080/api/productos/2"
                                          }
                                        ]
                                      }
                                    }
                                    """)
                    })),
            @ApiResponse(responseCode = "400", description = "Identificador con formato numérico inválido",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 400,
                                      "error": "Bad Request",
                                      "message": "Solicitud de venta inválida",
                                      "path": "/api/ventas/1"
                                    }
                                    """))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 401,
                                      "error": "Unauthorized",
                                      "message": "Se requiere un token de acceso",
                                      "path": "/api/ventas/1"
                                    }
                                    """))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o la venta o el usuario no corresponden al cliente",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 403,
                                      "error": "Forbidden",
                                      "message": "No tiene permisos para este recurso",
                                      "path": "/api/ventas/1"
                                    }
                                    """))),
            @ApiResponse(responseCode = "404", description = "Venta no encontrada; sin cuerpo", content = @Content),
            @ApiResponse(responseCode = "406", description = "Accept no admite el formato HAL",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 406,
                                      "error": "Not Acceptable",
                                      "message": "Formato de respuesta no admitido. Revisa el encabezado Accept",
                                      "path": "/api/ventas/1"
                                    }
                                    """))),
            @ApiResponse(responseCode = "500", description = "Error interno inesperado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 500,
                                      "error": "Internal Server Error",
                                      "message": "Error interno del servidor",
                                      "path": "/api/ventas/1"
                                    }
                                    """)))
    })
    @PreAuthorize("hasAnyAuthority('VETERINARIO','ADMIN') or @propiedad.esDuenoDeVenta(#id, authentication)")
    @GetMapping(value = "/{id}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<Venta>> obtenerVentaPorId(
            @Parameter(description = "Identificador de la venta", example = "1", required = true)
            @PathVariable Long id) {
        // El recurso encontrado recibe enlaces; la ausencia conserva el 404 sin cuerpo.
        return ventaService.obtenerVentaPorId(id)
                .map(ventaModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Consultar las ventas de un usuario", description = "CLIENTE consulta su propio ID; VETERINARIO y ADMIN pueden consultar otros usuarios. La colección HAL conserva self aun sin ventas y puede omitir _embedded. No se comprueba previamente la existencia del usuario consultado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Colección de ventas con enlaces", useReturnTypeSchema = true,
                    content = @Content(mediaType = "application/hal+json", examples = {
                            @ExampleObject(name = "Con datos", description = "IDs ilustrativos y relaciones abreviadas. "
                                    + "productos es un enlace o una lista de enlaces según la cantidad. "
                                    + "Solo ADMIN recibe ventas hacia el listado general.", value = """
                                    {
                                      "_embedded": {
                                        "ventas": [
                                          {
                                            "id": 1,
                                            "fecha": "2026-12-10T10:00:00",
                                            "total": 3700.0,
                                            "usuario": {
                                              "id": 3
                                            },
                                            "productos": [
                                              {
                                                "id": 1
                                              },
                                              {
                                                "id": 2
                                              }
                                            ],
                                            "_links": {
                                              "self": {
                                                "href": "http://localhost:8080/api/ventas/1"
                                              },
                                              "ventas-usuario": {
                                                "href": "http://localhost:8080/api/ventas/usuario/3"
                                              },
                                              "productos": [
                                                {
                                                  "href": "http://localhost:8080/api/productos/1"
                                                },
                                                {
                                                  "href": "http://localhost:8080/api/productos/2"
                                                }
                                              ]
                                            }
                                          }
                                        ]
                                      },
                                      "_links": {
                                        "self": {
                                          "href": "http://localhost:8080/api/ventas/usuario/3"
                                        }
                                      }
                                    }
                                    """),
                            @ExampleObject(name = "Sin ventas", value = """
                                    {
                                      "_links": {
                                        "self": {
                                          "href": "http://localhost:8080/api/ventas/usuario/3"
                                        }
                                      }
                                    }
                                    """)
                    })),
            @ApiResponse(responseCode = "400", description = "Identificador con formato numérico inválido",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 400,
                                      "error": "Bad Request",
                                      "message": "Solicitud de venta inválida",
                                      "path": "/api/ventas/usuario/3"
                                    }
                                    """))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 401,
                                      "error": "Unauthorized",
                                      "message": "Se requiere un token de acceso",
                                      "path": "/api/ventas/usuario/3"
                                    }
                                    """))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o la venta o el usuario no corresponden al cliente",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 403,
                                      "error": "Forbidden",
                                      "message": "No tiene permisos para este recurso",
                                      "path": "/api/ventas/usuario/3"
                                    }
                                    """))),
            @ApiResponse(responseCode = "406", description = "Accept no admite el formato HAL",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 406,
                                      "error": "Not Acceptable",
                                      "message": "Formato de respuesta no admitido. Revisa el encabezado Accept",
                                      "path": "/api/ventas/usuario/3"
                                    }
                                    """))),
            @ApiResponse(responseCode = "500", description = "Error interno inesperado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 500,
                                      "error": "Internal Server Error",
                                      "message": "Error interno del servidor",
                                      "path": "/api/ventas/usuario/3"
                                    }
                                    """)))
    })
    @PreAuthorize("hasAnyAuthority('VETERINARIO','ADMIN') or @propiedad.esUsuario(#usuarioId, authentication)")
    @GetMapping(value = "/usuario/{usuarioId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarVentasPorUsuario(
            @Parameter(description = "Identificador del titular cuyas ventas se consultan", example = "3", required = true)
            @PathVariable Long usuarioId) {
        List<EntityModel<Venta>> modelos = ventaService.listarVentasPorUsuario(usuarioId).stream()
                .map(ventaModelAssembler::toModel).toList();
        // El self de colección conserva el titular utilizado en el filtro.
        return ResponseEntity.ok(CollectionModel.of(modelos,
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withSelfRel()));
    }

    @Operation(summary = "Consultar todas las ventas", description = "Listado general exclusivo de ADMIN, protegido por ruta y método. Devuelve una colección HAL con self y enlaces en cada venta. Sin resultados conserva self y puede omitir _embedded.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Colección de ventas con enlaces", useReturnTypeSchema = true,
                    content = @Content(mediaType = "application/hal+json", examples = {
                            @ExampleObject(name = "Con datos", description = "IDs ilustrativos y relaciones abreviadas. "
                                    + "productos es un enlace o una lista de enlaces según la cantidad. "
                                    + "Solo ADMIN recibe ventas hacia el listado general.", value = """
                                    {
                                      "_embedded": {
                                        "ventas": [
                                          {
                                            "id": 1,
                                            "fecha": "2026-12-10T10:00:00",
                                            "total": 3700.0,
                                            "usuario": {
                                              "id": 3
                                            },
                                            "productos": [
                                              {
                                                "id": 1
                                              },
                                              {
                                                "id": 2
                                              }
                                            ],
                                            "_links": {
                                              "self": {
                                                "href": "http://localhost:8080/api/ventas/1"
                                              },
                                              "ventas-usuario": {
                                                "href": "http://localhost:8080/api/ventas/usuario/3"
                                              },
                                              "productos": [
                                                {
                                                  "href": "http://localhost:8080/api/productos/1"
                                                },
                                                {
                                                  "href": "http://localhost:8080/api/productos/2"
                                                }
                                              ],
                                              "ventas": {
                                                "href": "http://localhost:8080/api/ventas"
                                              }
                                            }
                                          }
                                        ]
                                      },
                                      "_links": {
                                        "self": {
                                          "href": "http://localhost:8080/api/ventas"
                                        }
                                      }
                                    }
                                    """),
                            @ExampleObject(name = "Sin ventas", value = """
                                    {
                                      "_links": {
                                        "self": {
                                          "href": "http://localhost:8080/api/ventas"
                                        }
                                      }
                                    }
                                    """)
                    })),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido, vencido o revocado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 401,
                                      "error": "Unauthorized",
                                      "message": "Se requiere un token de acceso",
                                      "path": "/api/ventas"
                                    }
                                    """))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o la venta o el usuario no corresponden al cliente",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 403,
                                      "error": "Forbidden",
                                      "message": "No tiene permisos para este recurso",
                                      "path": "/api/ventas"
                                    }
                                    """))),
            @ApiResponse(responseCode = "406", description = "Accept no admite el formato HAL",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 406,
                                      "error": "Not Acceptable",
                                      "message": "Formato de respuesta no admitido. Revisa el encabezado Accept",
                                      "path": "/api/ventas"
                                    }
                                    """))),
            @ApiResponse(responseCode = "500", description = "Error interno inesperado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "timestamp": "2026-12-10T10:00:00Z",
                                      "status": 500,
                                      "error": "Internal Server Error",
                                      "message": "Error interno del servidor",
                                      "path": "/api/ventas"
                                    }
                                    """)))
    })
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarTodasLasVentas() {
        List<EntityModel<Venta>> modelos = ventaService.listarTodasLasVentas().stream()
                .map(ventaModelAssembler::toModel).toList();
        // No se habilita este listado a CLIENTE ni a VETERINARIO.
        return ResponseEntity.ok(CollectionModel.of(modelos,
                linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withSelfRel()));
    }
}
