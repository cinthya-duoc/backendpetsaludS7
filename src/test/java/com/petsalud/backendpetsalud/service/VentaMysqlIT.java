package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/** Integración con MySQL real. La prueba no envuelve al servicio en una transacción:
 * así verifica que la transacción de producción hace commit o rollback por sí misma. */
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create", "spring.sql.init.mode=never",
        "spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(VentaServiceImpl.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class VentaMysqlIT {
    @DynamicPropertySource
    static void mysql(DynamicPropertyRegistry registry) {
        String url = System.getenv("MYSQL_IT_URL");
        // Impide que el DDL o la limpieza se ejecuten sobre la base habitual.
        if (url == null || !url.matches("jdbc:mysql://localhost:3306/petsalud_it_[a-zA-Z0-9_]+(?:\\?.*)?")) {
            throw new IllegalStateException("Usa una base temporal localhost llamada petsalud_it_...");
        }
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> System.getenv("MYSQL_IT_USER"));
        registry.add("spring.datasource.password", () -> System.getenv("MYSQL_IT_PASSWORD"));
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
    }

    @Autowired VentaServiceImpl servicio;
    @Autowired ProductoRepository productos;
    @Autowired UsuarioRepository usuarios;
    @SpyBean VentaRepository ventas;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    private Usuario usuario;
    private Producto primero;
    private Producto segundo;

    @BeforeEach
    void prepararDatos() {
        jdbc.update("DELETE FROM venta_productos");
        ventas.deleteAll();
        productos.deleteAll();
        usuarios.deleteAll();
        usuario = usuarios.saveAndFlush(Usuario.builder().nombre("Ana").apellido("Prueba")
                .email("integracion@example.test").password("Prueba1234")
                .direccion("Calle Prueba").rol(Rol.CLIENTE).build());
        primero = productos.saveAndFlush(producto("Alimento", "1200.00", 5));
        segundo = productos.saveAndFlush(producto("Juguete", "2500.00", 8));
    }

    private Producto producto(String nombre, String precio, int stock) {
        return Producto.builder().nombre(nombre).categoria("Mascotas")
                .precio(new BigDecimal(precio)).stock(stock).build();
    }

    @Test
    void confirmaVentaYDescuentoDeAmbosProductos() {
        Venta venta = servicio.realizarVenta(usuario.getId(), List.of(primero.getId(), segundo.getId()));
        assertNotNull(venta.getId());
        assertEquals(1, ventas.count());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM venta_productos", Integer.class));
        assertEquals(4, stock(primero));
        assertEquals(7, stock(segundo));
        assertEquals(0, new BigDecimal("3700.00").compareTo(venta.getTotal()));
    }

    @Test
    void revierteInventarioCuandoMysqlRechazaElGuardadoDeLaVenta() {
        // Restricción temporal exclusiva de esta prueba: MySQL rechaza el INSERT positivo.
        jdbc.execute("ALTER TABLE ventas ADD CONSTRAINT rechazar_venta_it CHECK (total < 0)");
        doAnswer(invocacion -> {
            // Fuerza los UPDATE pendientes antes del INSERT fallido. No solo se modifican objetos Java.
            entityManager.flush();
            assertEquals(4, stock(primero));
            assertEquals(7, stock(segundo));
            Venta venta = invocacion.getArgument(0);
            entityManager.persist(venta);
            entityManager.flush();
            return venta;
        }).when(ventas).save(any(Venta.class));
        try {
            RuntimeException error = assertThrows(RuntimeException.class,
                    () -> servicio.realizarVenta(usuario.getId(), List.of(primero.getId(), segundo.getId())));
            Throwable causa = error;
            while (causa.getCause() != null) causa = causa.getCause();
            assertTrue(causa.getMessage().contains("rechazar_venta_it"));
            // Consultas nuevas después de salir del servicio: se observa el estado confirmado en MySQL.
            assertEquals(5, stock(primero));
            assertEquals(8, stock(segundo));
            assertEquals(0, ventas.count());
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM venta_productos", Integer.class));
        } finally {
            jdbc.execute("ALTER TABLE ventas DROP CHECK rechazar_venta_it");
        }
    }

    private int stock(Producto producto) {
        return jdbc.queryForObject("SELECT stock FROM productos WHERE id = ?", Integer.class, producto.getId());
    }
}
