package cl.syncpass.controller;

import java.time.OffsetDateTime;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import cl.syncpass.dto.AsistenciaDtos.*;
import cl.syncpass.service.AsistenciaService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/api")
public class AsistenciaController {
    private final AsistenciaService servicio;
    public AsistenciaController(AsistenciaService servicio) {
        this.servicio=servicio;
    }

    @PostMapping("/qr")
    public Object qr(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Qr r) {
        return servicio.emitir(j,r.inscripcionId());
    }

    @GetMapping("/qr/cache/{actividadId}")
    public Object cache(@AuthenticationPrincipal Jwt j,@PathVariable UUID actividadId) {
        return servicio.cache(j,actividadId);
    }

    @PostMapping("/asistencias")
    public Object registrar(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Registro r) {
        return servicio.registrar(j,r);
    }

    @PostMapping("/asistencias/sync")
    public Object sync(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Lote lote) {
        return servicio.lote(j,lote.registros());
    }

    @GetMapping("/asistencias")
    public Object listar(@AuthenticationPrincipal Jwt j,@RequestParam UUID actividadId,@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) OffsetDateTime desde) {
        return servicio.listar(j,actividadId,desde);
    }

    @GetMapping("/asistencias/resumen")
    public Object resumen(@AuthenticationPrincipal Jwt j,@RequestParam UUID actividadId) {
        return servicio.resumen(j,actividadId);
    }

    @GetMapping("/asistencias/mias")
    public Object mias(@AuthenticationPrincipal Jwt j,@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) OffsetDateTime desde) {
        return servicio.mias(j,desde);
    }

    @PutMapping("/asistencias/{id}/estado")
    public Object revisar(@AuthenticationPrincipal Jwt j,@PathVariable UUID id,@Valid @RequestBody Revision r) {
        return servicio.revisar(j,id,r.estado());
    }
}
