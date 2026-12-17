package cl.syncpass.service;

import java.util.*;
import java.time.Instant;
import cl.syncpass.repository.DatosRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class UsuarioService {
    private final DatosRepository db;
    private final PasswordEncoder password;
    private final JwtEncoder encoder;
    private final SesionService sesion;
    public UsuarioService(DatosRepository db,PasswordEncoder password,JwtEncoder encoder,SesionService sesion) {
        this.db=db;
        this.password=password;
        this.encoder=encoder;
        this.sesion=sesion;
    }

    public static String correoNormalizado(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    public Object registrar(String nombre,String apellido,String correo,String clave) {
        return crearUsuario(nombre,apellido,correo,clave,3,"ASISTENTE");
    }

    public Object crearAlumno(Jwt jwt,String nombre,String apellido,String correo,String clave) {
        sesion.usuario(jwt,"DOCENTE");
        return crearUsuario(nombre,apellido,correo,clave,2,"ALUMNO");
    }

    private Object crearUsuario(String nombre,String apellido,String correo,String clave,int rolId,String rol) {
        SesionService.validar(clave.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72,"Contraseña demasiado larga");
        UUID id=UUID.randomUUID();
        db.ejecutar("insert into usuarios(id,rol_id,nombre,apellido,correo,password_hash) values (?,?,?,?,?,?)",id,rolId,nombre.trim(),apellido.trim(),correoNormalizado(correo),password.encode(clave));
        return Map.of("id",id,"rol",rol);
    }

    public Object login(String correo,String clave) {
        var filas=db.lista("select u.id,u.password_hash,r.nombre rol from usuarios u join roles r on r.id=u.rol_id where u.correo=? and u.activo",correoNormalizado(correo));
        if(filas.isEmpty() || clave.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72 || !password.matches(clave,filas.get(0).get("password_hash").toString())) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Credenciales incorrectas");
        var u=filas.get(0);
        Instant ahora=Instant.now();
        var claims=JwtClaimsSet.builder().issuer("syncpass").subject(u.get("id").toString()).issuedAt(ahora).expiresAt(ahora.plusSeconds(28800)).claim("rol",u.get("rol")).build();
        String token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
        return Map.of("token",token,"id",u.get("id"),"rol",u.get("rol"),"expires_in",28800);
    }

    public Object perfil(Jwt jwt) {
        var u=sesion.usuario(jwt);
        return db.uno("select u.id,u.nombre,u.apellido,u.correo,r.nombre rol from usuarios u join roles r on r.id=u.rol_id where u.id=?",u.id());
    }

    public Object alumnos(Jwt jwt) {
        sesion.usuario(jwt,"DOCENTE");
        return db.lista("select id,nombre,apellido from usuarios where rol_id=2 and activo order by nombre");
    }
}
