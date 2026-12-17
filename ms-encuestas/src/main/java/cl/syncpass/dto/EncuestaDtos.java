package cl.syncpass.dto;

import java.util.*;
import java.time.*;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class EncuestaDtos {
    private EncuestaDtos() {
    }

    public record Registro(@NotNull UUID id,@NotNull UUID asistenciaId,@Min(1) @Max(5) int satisfaccion,@Min(1) @Max(5) int utilidad,@Size(max=2000) String comentario,@NotNull OffsetDateTime fechaRespuesta,@JsonProperty("is_synced") Boolean isSynced) {
    }

    public record Lote(@NotEmpty @Size(max=100) List<@NotNull Registro> registros) {
    }
}
