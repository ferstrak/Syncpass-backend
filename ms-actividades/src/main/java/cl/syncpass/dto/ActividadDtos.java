package cl.syncpass.dto;

import java.util.*;
import java.time.*;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class ActividadDtos {
    private ActividadDtos() {
    }

    public record Proyecto(@NotBlank @Size(max=150) String titulo,@NotBlank String descripcion,@NotBlank @Size(max=100) String areaTematica,@NotBlank @Size(max=150) String unidadVecinal,@NotNull LocalDate fechaInicio,@NotNull LocalDate fechaTermino) {
    }

    public record Actividad(@NotNull UUID proyectoId,@NotBlank @Size(max=150) String nombre,String descripcion,@NotNull OffsetDateTime fechaInicio,@NotNull OffsetDateTime fechaTermino,@Positive int cuposMaximos,@NotBlank @Size(max=150) String recinto,@Size(max=250) String direccion,@NotNull @DecimalMin("-90") @DecimalMax("90") Double latitud,@NotNull @DecimalMin("-180") @DecimalMax("180") Double longitud,@Positive int radioMetros) {
    }

    public record Asignacion(@NotNull UUID alumnoId) {
    }

    public record Estado(@NotBlank String estado) {
    }
}
