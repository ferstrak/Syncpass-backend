package cl.syncpass.dto;

import java.util.*;
import java.time.*;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class UsuarioDtos {
    private UsuarioDtos() {
    }

    public record Registro(@NotBlank @Size(max=100) String nombre,@NotBlank @Size(max=100) String apellido,@NotBlank @Email @Size(max=150) String correo,@NotBlank @Size(min=8,max=50) String password) {
    }

    public record Login(@NotBlank @Email String correo,@NotBlank String password) {
    }
}
