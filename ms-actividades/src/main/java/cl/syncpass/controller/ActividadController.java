package cl.syncpass.controller;

import java.time.*;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import cl.syncpass.dto.ActividadDtos.*;
import cl.syncpass.service.ActividadService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/api")
public class ActividadController {
    private final ActividadService servicio;
    public ActividadController(ActividadService servicio) {
        this.servicio=servicio;
    }

    @PostMapping("/proyectos")
    public Object crearProyecto(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Proyecto p) {
        return servicio.proyecto(j,p);
    }

    @GetMapping("/proyectos")
    public Object proyectos(@AuthenticationPrincipal Jwt j) {
        return servicio.proyectos(j);
    }

    @PostMapping("/actividades")
    public Object crearActividad(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Actividad a) {
        return servicio.actividad(j,a);
    }

    @GetMapping("/actividades")
    public Object actividades(@AuthenticationPrincipal Jwt j) {
        return servicio.actividades(j);
    }

    @PutMapping("/actividades/{id}/estado")
    public Object estado(@AuthenticationPrincipal Jwt j,@PathVariable UUID id,@Valid @RequestBody Estado e) {
        return servicio.estado(j,id,e.estado());
    }

    @PutMapping("/proyectos/{id}/estado")
    public Object estadoProyecto(@AuthenticationPrincipal Jwt j,@PathVariable UUID id,@Valid @RequestBody Estado e) {
        return servicio.estadoProyecto(j,id,e.estado());
    }

    @GetMapping("/actividades/{id}/voluntarios")
    public Object voluntarios(@AuthenticationPrincipal Jwt j,@PathVariable UUID id) {
        return servicio.voluntarios(j,id);
    }

    @PostMapping("/actividades/{id}/voluntarios")
    public Object asignar(@AuthenticationPrincipal Jwt j,@PathVariable UUID id,@Valid @RequestBody Asignacion a) {
        return servicio.asignar(j,id,a.alumnoId());
    }

    @DeleteMapping("/actividades/{id}/voluntarios/{alumno}")
    public Object quitar(@AuthenticationPrincipal Jwt j,@PathVariable UUID id,@PathVariable UUID alumno) {
        return servicio.quitar(j,id,alumno);
    }

    @PostMapping("/actividades/{id}/inscripciones")
    public Object inscribir(@AuthenticationPrincipal Jwt j,@PathVariable UUID id) {
        return servicio.inscribir(j,id);
    }

    @DeleteMapping("/actividades/{id}/inscripciones")
    public Object cancelar(@AuthenticationPrincipal Jwt j,@PathVariable UUID id) {
        return servicio.cancelar(j,id);
    }

    @GetMapping("/actividades/{id}/inscripciones")
    public Object inscritos(@AuthenticationPrincipal Jwt j,@PathVariable UUID id) {
        return servicio.inscritos(j,id);
    }

    @GetMapping("/catalogo/sync")
    public Object sync(@AuthenticationPrincipal Jwt j,@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) OffsetDateTime desde) {
        return servicio.sync(j,desde);
    }
}
