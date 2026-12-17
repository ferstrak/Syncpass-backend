package cl.syncpass.dto;

import java.util.*;
import java.time.*;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class AsistenciaDtos {
    private AsistenciaDtos() {
    }

    public record Qr(@NotNull UUID inscripcionId) {
    }

    public record Registro(@NotNull UUID id,@NotNull UUID inscripcionId,@Size(max=200) String tokenQr,@NotNull OffsetDateTime fechaMarcacion,@DecimalMin("-90") @DecimalMax("90") Double latitud,@DecimalMin("-180") @DecimalMax("180") Double longitud,@JsonProperty("is_synced") Boolean isSynced) {
    }

    public record Lote(@NotEmpty @Size(max=100) List<@NotNull Registro> registros) {
    }

    public record Revision(@NotBlank String estado) {
    }
}
