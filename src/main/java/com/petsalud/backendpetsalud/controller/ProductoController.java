package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ErrorResponse;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.service.ProductoService;
import com.petsalud.backendpetsalud.validation.Patrones;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/productos")
// Agrupa las operaciones de productos en Swagger y declara el uso de JWT.
// Los permisos por rol se definen en SecurityConfig; aquí solo se documentan.
@Tag(name = "Productos", description = "Catálogo, inventario y precios de productos de la clínica")
@SecurityRequirement(name = "bearerAuth")
public class ProductoController {

    @Autowired
    private ProductoService productoService;

    @Operation(
            summary = "Registrar un producto",
            description = "Solo ADMIN puede registrar productos. "
                    + "Nombre, precio, stock y categoría son obligatorios. "
                    + "El nombre no puede repetirse: si ya existe, se responde 400. "
                    + "El precio debe ser mayor a 0 y el stock va de 0 a 100000."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Producto registrado correctamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Producto.class),
                            examples = @ExampleObject(
                                    name = "Producto registrado",
                                    value = """
                                        {
                                          "id": 1,
                                          "nombre": "Alimento Premium Perro Adulto",
                                          "descripcion": "Saco de 15 kg para perros adultos",
                                          "precio": 45990.00,
                                          "stock": 25,
                                          "categoria": "Alimentos"
                                        }
                                        """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos, cuerpo ausente o mal formado, "
                            + "o ya existe un producto con el mismo nombre",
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
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PostMapping
    public ResponseEntity<Producto> agregarProducto(
            // Esta anotación describe el body en Swagger.
            // Se escribe con su nombre completo para no confundirla
            // con @RequestBody de Spring, que es la que recibe el JSON.
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos del nuevo producto. No se envía el id: "
                            + "lo genera la base de datos.",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Producto.class),
                            examples = @ExampleObject(
                                    name = "Nuevo producto",
                                    value = """
                                        {
                                          "nombre": "Alimento Premium Perro Adulto",
                                          "descripcion": "Saco de 15 kg para perros adultos",
                                          "precio": 45990.00,
                                          "stock": 25,
                                          "categoria": "Alimentos"
                                        }
                                        """
                            )
                    )
            )
            @Valid @RequestBody Producto producto) {

        // El servicio valida que el nombre no esté repetido antes de guardar.
        Producto nuevoProducto = productoService.agregarProducto(producto);
        return ResponseEntity.ok(nuevoProducto);
    }

    @Operation(
            summary = "Consultar un producto por su identificador",
            description = "Disponible para cualquier usuario autenticado "
                    + "(CLIENTE, VETERINARIO o ADMIN). "
                    + "Si el producto no existe, responde 404 sin cuerpo."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Producto encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Producto.class),
                            examples = @ExampleObject(
                                    name = "Producto encontrado",
                                    value = """
                                        {
                                          "id": 1,
                                          "nombre": "Alimento Premium Perro Adulto",
                                          "descripcion": "Saco de 15 kg para perros adultos",
                                          "precio": 45990.00,
                                          "stock": 25,
                                          "categoria": "Alimentos"
                                        }
                                        """
                            )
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
                    responseCode = "404",
                    description = "Producto no encontrado",
                    // El controlador devuelve esta respuesta sin cuerpo.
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
    @GetMapping("/{id}")
    public ResponseEntity<Producto> obtenerProductoPorId(
            @Parameter(
                    description = "Identificador del producto que se desea consultar",
                    example = "1",
                    required = true
            )
            @PathVariable Long id) {

        // Si existe responde 200 con el producto; si no, 404 sin cuerpo.
        return productoService.obtenerProductoPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Actualizar un producto",
            description = "Solo ADMIN puede actualizar productos. "
                    + "Reemplaza nombre, descripción, precio, stock y categoría. "
                    + "No es una actualización parcial: la descripción omitida queda en null. "
                    + "Si el producto no existe, el servicio responde 400 "
                    + "con el mensaje \"Producto no encontrado\"."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Producto actualizado correctamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Producto.class),
                            examples = @ExampleObject(
                                    name = "Producto actualizado",
                                    value = """
                                        {
                                          "id": 1,
                                          "nombre": "Alimento Premium Perro Adulto",
                                          "descripcion": "Saco de 15 kg para perros adultos",
                                          "precio": 42990.00,
                                          "stock": 40,
                                          "categoria": "Alimentos"
                                        }
                                        """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos, cuerpo ausente o mal formado, "
                            + "identificador mal formado o producto no encontrado",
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
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PutMapping("/{id}")
    public ResponseEntity<Producto> actualizarProducto(
            @Parameter(
                    description = "Identificador del producto que se actualizará",
                    example = "1",
                    required = true
            )
            @PathVariable Long id,

            // Describe el JSON en Swagger; @RequestBody de Spring recibe los datos.
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos completos del producto. "
                            + "Envía todos los valores que quieras conservar.",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Producto.class),
                            examples = @ExampleObject(
                                    name = "Datos actualizados",
                                    value = """
                                        {
                                          "nombre": "Alimento Premium Perro Adulto",
                                          "descripcion": "Saco de 15 kg para perros adultos",
                                          "precio": 42990.00,
                                          "stock": 40,
                                          "categoria": "Alimentos"
                                        }
                                        """
                            )
                    )
            )
            @Valid @RequestBody Producto producto) {

        // El servicio busca el producto y reemplaza sus campos editables.
        Producto productoActualizado = productoService.actualizarProducto(id, producto);
        return ResponseEntity.ok(productoActualizado);
    }

    @Operation(
            summary = "Eliminar un producto",
            description = "Solo ADMIN puede eliminar productos. "
                    + "Es una eliminación definitiva, no una desactivación. "
                    + "Si el identificador no existe, la operación también responde 204."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Eliminación procesada, sin contenido de respuesta",
                    // Un 204 no devuelve un objeto JSON.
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
                            + "una restricción de integridad si el producto tiene ventas asociadas",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProducto(
            @Parameter(
                    description = "Identificador del producto que se eliminará",
                    example = "1",
                    required = true
            )
            @PathVariable Long id) {

        // Se conserva la eliminación implementada por el servicio.
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Listar todos los productos",
            description = "Disponible para cualquier usuario autenticado. "
                    + "Si no hay productos registrados, devuelve una lista vacía."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de productos; puede estar vacía",
                    content = @Content(
                            mediaType = "application/json",
                            // La respuesta es una lista de productos.
                            array = @ArraySchema(
                                    schema = @Schema(implementation = Producto.class)
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Con productos",
                                            value = """
                                                [
                                                  {
                                                    "id": 1,
                                                    "nombre": "Alimento Premium Perro Adulto",
                                                    "descripcion": "Saco de 15 kg para perros adultos",
                                                    "precio": 45990.00,
                                                    "stock": 25,
                                                    "categoria": "Alimentos"
                                                  },
                                                  {
                                                    "id": 2,
                                                    "nombre": "Antipulgas Gato",
                                                    "descripcion": "Pipeta para gatos de 2 a 5 kg",
                                                    "precio": 8990.00,
                                                    "stock": 4,
                                                    "categoria": "Farmacia"
                                                  }
                                                ]
                                                """
                                    ),
                                    @ExampleObject(
                                            name = "Sin productos",
                                            value = "[]"
                                    )
                            }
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
                    responseCode = "500",
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping
    public ResponseEntity<List<Producto>> listarProductos() {
        // Devuelve el catálogo completo.
        List<Producto> productos = productoService.listarProductos();
        return ResponseEntity.ok(productos);
    }

    @Operation(
            summary = "Listar productos por categoría",
            description = "Disponible para cualquier usuario autenticado. "
                    + "La categoría es obligatoria, de máximo 50 caracteres, "
                    + "y solo admite letras separadas por espacio o guion. "
                    + "Si no hay coincidencias, devuelve una lista vacía."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Productos de la categoría indicada; puede estar vacía",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(implementation = Producto.class)
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Con productos",
                                            value = """
                                                [
                                                  {
                                                    "id": 1,
                                                    "nombre": "Alimento Premium Perro Adulto",
                                                    "descripcion": "Saco de 15 kg para perros adultos",
                                                    "precio": 45990.00,
                                                    "stock": 25,
                                                    "categoria": "Alimentos"
                                                  }
                                                ]
                                                """
                                    ),
                                    @ExampleObject(
                                            name = "Sin coincidencias",
                                            value = "[]"
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Falta la categoría o contiene números o símbolos",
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
                    responseCode = "500",
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/categoria")
    public ResponseEntity<List<Producto>> listarProductosPorCategoria(
            @Parameter(
                    description = "Nombre de la categoría (solo letras)",
                    example = "Alimentos",
                    required = true
            )
            // Condición para agregar la categoría solo puede tener letras
            @RequestParam @Size(max = 50)
            @Pattern(regexp = Patrones.NOMBRE, message = "Solo puede contener letras") String categoria) {

        // Filtra el catálogo por la categoría recibida.
        List<Producto> productos = productoService.listarProductosPorCategoria(categoria);
        return ResponseEntity.ok(productos);
    }

    @Operation(
            summary = "Listar productos con stock bajo",
            description = "Solo ADMIN puede consultar este reporte de inventario. "
                    + "Devuelve los productos cuyo stock es estrictamente menor "
                    + "a la cantidad indicada (rango permitido: 0 a 100000)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Productos con stock bajo; puede estar vacía",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(implementation = Producto.class)
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Con stock bajo",
                                            value = """
                                                [
                                                  {
                                                    "id": 2,
                                                    "nombre": "Antipulgas Gato",
                                                    "descripcion": "Pipeta para gatos de 2 a 5 kg",
                                                    "precio": 8990.00,
                                                    "stock": 4,
                                                    "categoria": "Farmacia"
                                                  }
                                                ]
                                                """
                                    ),
                                    @ExampleObject(
                                            name = "Sin stock bajo",
                                            value = "[]"
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Falta la cantidad, no es numérica, es negativa o supera 100000",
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
                    description = "Error interno inesperado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/stock-bajo")
    public ResponseEntity<List<Producto>> listarProductosConStockBajo(
            @Parameter(
                    description = "Umbral de stock: se listan los productos con stock menor a este valor",
                    example = "10",
                    required = true
            )
            // Rango de stock permitido: 0 a 100000
            @RequestParam @Min(value = 0, message = "No puede ser negativo")
            @Max(value = 100000, message = "Fuera de rango") Integer cantidad) {

        // Reporte de inventario para reponer productos.
        List<Producto> productos = productoService.listarProductosConStockBajo(cantidad);
        return ResponseEntity.ok(productos);
    }
}