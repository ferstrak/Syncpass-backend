package cl.syncpass.service;

import java.util.*;
import cl.syncpass.repository.DatosRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class SesionService {
    private final DatosRepository db;
    public SesionService(DatosRepository db) {
        this.db = db;
    }

    public record Usuario(UUID id, String rol) {
    }

    public Usuario usuario(Jwt jwt, String... roles) {
        UUID id = UUID.fromString(jwt.getSubject());
        var datos = db.lista("select r.nombre from usuarios u join roles r on r.id=u.rol_id where u.id=? and u.activo", id);
        if (datos.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario inactivo");
        String rol = datos.get(0).get("nombre").toString();
        if (roles.length > 0 && !Arrays.asList(roles).contains(rol)) prohibido();
        return new Usuario(id, rol);
    }

    public void gestionar(Usuario u, UUID actividad) {
        boolean ok = switch (u.rol()) {
            case "DOCENTE" -> db.existe("select 1 from actividades a join proyectos p on p.id=a.proyecto_id where a.id=? and p.docente_id=?", actividad,u.id());
            case "ALUMNO" -> db.existe("select 1 from voluntarios_asignados where actividad_id=? and alumno_id=? and activo", actividad,u.id());
            default -> false;
        };
        if (!ok || u.rol().equals("ASISTENTE")) prohibido();
    }

    public static void prohibido() {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Sin permiso");
    }

    public static void validar(boolean ok, String mensaje) {
        if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,mensaje);
    }
}
