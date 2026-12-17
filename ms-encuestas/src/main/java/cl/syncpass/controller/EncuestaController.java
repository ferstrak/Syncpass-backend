package cl.syncpass.controller;

import java.time.OffsetDateTime;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import cl.syncpass.dto.EncuestaDtos.*;
import cl.syncpass.service.EncuestaService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/api/encuestas")
public class EncuestaController {
    private final EncuestaService servicio;
    public EncuestaController(EncuestaService servicio) {
        this.servicio=servicio;
    }

    @PostMapping
    public Object registrar(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Registro r) {
        return servicio.registrar(j,r);
    }

    @PostMapping("/sync")
    public Object sync(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Lote l) {
        return servicio.lote(j,l.registros());
    }

    @GetMapping
    public Object listar(@AuthenticationPrincipal Jwt j,@RequestParam UUID actividadId,@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) OffsetDateTime desde) {
        return servicio.listar(j,actividadId,desde);
    }

    @GetMapping("/mias")
    public Object mias(@AuthenticationPrincipal Jwt j,@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) OffsetDateTime desde) {
        return servicio.mias(j,desde);
    }

    @GetMapping("/resumen")
    public Object resumen(@AuthenticationPrincipal Jwt j,@RequestParam UUID actividadId) {
        return servicio.resumen(j,actividadId);
    }
}
