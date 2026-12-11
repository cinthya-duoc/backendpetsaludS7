package com.petsalud.backendpetsalud.entity;


import jakarta.persistence.*;
import org.springframework.hateoas.server.core.Relation;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

import com.petsalud.backendpetsalud.validation.Patrones;

@Entity
@Table(name = "recompensas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
// Nombre estable de las recompensas dentro de las colecciones HAL.
@Relation(itemRelation = "recompensa", collectionRelation = "recompensas")
public class Recompensa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    // El saldo puede agotarse mediante un canje; la asignación usa un DTO con mínimo 1.
    @Min(value = 0, message = "El saldo no puede ser negativo")
    @Max(value = 10000, message = "Máximo 10000 puntos")
    private Integer puntos;

    @Size(max = 200)
    @Pattern(regexp = Patrones.TEXTO_SEGURO, message = "Contiene caracteres no permitidos")
    private String descripcion;

    private LocalDateTime fecha;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
}
