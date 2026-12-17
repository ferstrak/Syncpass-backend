package cl.syncpass.controller;

import cl.syncpass.dto.UsuarioDtos.*;
import cl.syncpass.service.UsuarioService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/api")
public class UsuarioController {
    private final UsuarioService servicio;
    public UsuarioController(UsuarioService servicio) {
        this.servicio=servicio;
    }

    @PostMapping("/auth/registro")
    public Object registrar(@Valid @RequestBody Registro r) {
        return servicio.registrar(r.nombre(),r.apellido(),r.correo(),r.password());
    }

    @PostMapping("/auth/login")
    public Object login(@Valid @RequestBody Login r) {
        return servicio.login(r.correo(),r.password());
    }

    @GetMapping("/usuarios/perfil")
    public Object perfil(@AuthenticationPrincipal Jwt jwt) {
        return servicio.perfil(jwt);
    }

    @PostMapping("/usuarios/alumnos")
    public Object crearAlumno(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Registro r) {
        return servicio.crearAlumno(jwt,r.nombre(),r.apellido(),r.correo(),r.password());
    }

    @GetMapping("/usuarios/alumnos")
    public Object alumnos(@AuthenticationPrincipal Jwt jwt) {
        return servicio.alumnos(jwt);
    }
}
