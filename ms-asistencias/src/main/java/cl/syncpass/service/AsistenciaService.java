package cl.syncpass.service;

import java.time.*;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import jakarta.validation.Validator;
import cl.syncpass.repository.DatosRepository;
import cl.syncpass.dto.AsistenciaDtos.Registro;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import static cl.syncpass.service.SesionService.*;

@Service
public class AsistenciaService {
    private final DatosRepository db;
    private final SesionService sesion;
    private final TransactionTemplate tx;
    private final Validator validator;
    private final SecureRandom random=new SecureRandom();
    public AsistenciaService(DatosRepository db,SesionService sesion,TransactionTemplate tx,Validator validator) {
        this.db=db;
        this.sesion=sesion;
        this.tx=tx;
        this.validator=validator;
    }

    public static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        }
        catch(NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static double distancia(double lat1,double lon1,double lat2,double lon2) {
        double dLat=Math.toRadians(lat2-lat1),dLon=Math.toRadians(lon2-lon1);
        double a=Math.pow(Math.sin(dLat/2),2)+Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))*Math.pow(Math.sin(dLon/2),2);
        return 6371000*2*Math.asin(Math.sqrt(Math.min(1,a)));
    }

    private OffsetDateTime fecha(Object o) {
        if(o instanceof java.sql.Timestamp t)return t.toInstant().atOffset(ZoneOffset.UTC);
        if(o instanceof OffsetDateTime t)return t;
        throw new IllegalStateException("Fecha inesperada");
    }

    private Map<String,Object> inscripcion(UUID id) {
        return db.uno("select i.id,i.usuario_id,i.actividad_id,i.estado inscripcion_estado,a.estado actividad_estado,a.fecha_inicio,a.fecha_termino,a.latitud,a.longitud,a.radio_metros from inscripciones i join actividades a on a.id=i.actividad_id where i.id=? for update of i",id);
    }

    @Transactional
    public Object emitir(Jwt j,UUID id) {
        var u=sesion.usuario(j,"ASISTENTE");
        var i=inscripcion(id);
        if(!u.id().equals(i.get("usuario_id")))prohibido();
        validar(i.get("inscripcion_estado").equals("INSCRITO") && List.of("PLANIFICADO","ACTIVO").contains(i.get("actividad_estado")),"Inscripción o actividad cerrada");
        OffsetDateTime vence=fecha(i.get("fecha_termino"));
        validar(vence.isAfter(OffsetDateTime.now()),"Actividad terminada");
        byte[] bytes=new byte[32];
        random.nextBytes(bytes);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        UUID qr=UUID.randomUUID();
        db.ejecutar("insert into codigos_qr(id,inscripcion_id,token_hash,fecha_expiracion) values (?,?,?,?)",qr,id,hash(token),vence);
        return Map.of("id",qr,"inscripcionId",id,"tokenQr",token,"fechaExpiracion",vence);
    }

    public Object cache(Jwt j,UUID actividad) {
        var u=sesion.usuario(j,"DOCENTE","ALUMNO");
        sesion.gestionar(u,actividad);
        return Map.of("snapshotCompleto",true,"codigos",db.lista("select q.id,q.inscripcion_id,q.token_hash,q.fecha_emision,q.fecha_expiracion,q.activo,q.fecha_actualizacion from codigos_qr q join inscripciones i on i.id=q.inscripcion_id where i.actividad_id=? and i.estado='INSCRITO' and q.activo",actividad));
    }
    // Cada registro se procesa en su propia transacción, también cuando viene en lote.
    public Map<String,Object> registrar(Jwt j,Registro r) {
        return Objects.requireNonNull(tx.execute(s->guardar(j,r)));
    }

    private Map<String,Object> respuesta(Registro r,Map<String,Object> fila,String resultado) {
        return Map.of("idLocal",r.id(),"idServidor",fila.get("id"),"resultado",resultado,"is_synced",true,"estado_validacion",fila.get("estado_validacion"),"fecha_sincronizacion",fila.get("fecha_sincronizacion"));
    }

    private Map<String,Object> guardar(Jwt j,Registro r) {
        var u=sesion.usuario(j,"DOCENTE","ALUMNO");
        var i=inscripcion(r.inscripcionId());
        UUID actividad=(UUID)i.get("actividad_id");
        sesion.gestionar(u,actividad);
        var porId=db.lista("select * from asistencias where id=?",r.id());
        if(!porId.isEmpty()) {
            var a=porId.get(0);
            if(!r.inscripcionId().equals(a.get("inscripcion_id")) || !u.id().equals(a.get("registrado_por")))throw new ResponseStatusException(HttpStatus.CONFLICT,"UUID ocupado por otro registro");
            return respuesta(r,a,"YA_REGISTRADA");
        }
        validar(i.get("inscripcion_estado").equals("INSCRITO"),"Inscripción cancelada");
        validar(!i.get("actividad_estado").equals("CANCELADO"),"Actividad cancelada");
        OffsetDateTime momento=r.fechaMarcacion();
        validar(!momento.isAfter(OffsetDateTime.now().plusMinutes(5)),"Marcación futura");
        validar(!momento.isBefore(fecha(i.get("fecha_inicio"))) && !momento.isAfter(fecha(i.get("fecha_termino"))),"Marcación fuera del horario de la actividad");
        validar((r.latitud()==null)==(r.longitud()==null),"Enviar ambas coordenadas o ninguna");
        if(r.latitud()!=null)validar(Double.isFinite(r.latitud()) && Double.isFinite(r.longitud()) && Math.abs(r.latitud())<=90 && Math.abs(r.longitud())<=180,"Coordenadas inválidas");
        UUID qrId=null;
        if(r.tokenQr()!=null && !r.tokenQr().isBlank()) {
            var codigos=db.lista("select id,fecha_emision,fecha_expiracion from codigos_qr where inscripcion_id=? and token_hash=? and activo",r.inscripcionId(),hash(r.tokenQr()));
            validar(!codigos.isEmpty(),"QR inválido");
            var q=codigos.get(0);
            validar(!momento.isBefore(fecha(q.get("fecha_emision"))) && momento.isBefore(fecha(q.get("fecha_expiracion"))),"QR fuera de vigencia al marcar");
            qrId=(UUID)q.get("id");
        }
        var prev=db.lista("select * from asistencias where inscripcion_id=?",r.inscripcionId());
        if(!prev.isEmpty())return respuesta(r,prev.get(0),"YA_REGISTRADA");
        String estado="PENDIENTE";
        if(r.latitud()!=null) {
            double metros=distancia(r.latitud(),r.longitud(),((Number)i.get("latitud")).doubleValue(),((Number)i.get("longitud")).doubleValue());
            estado=metros<=((Number)i.get("radio_metros")).doubleValue()?"VALIDADA":"RECHAZADA";
        }
        db.ejecutar("insert into asistencias(id,inscripcion_id,registrado_por,codigo_qr_id,fecha_marcacion,latitud,longitud,estado_validacion) values (?,?,?,?,?,?,?,?)",r.id(),r.inscripcionId(),u.id(),qrId,momento,r.latitud(),r.longitud(),estado);
        return respuesta(r,db.uno("select * from asistencias where id=?",r.id()),"GUARDADA");
    }

    public Object lote(Jwt j,List<Registro> registros) {
        sesion.usuario(j,"DOCENTE","ALUMNO");
        List<Map<String,Object>> resultados=new ArrayList<>();
        for(Registro r:registros) {
            var errores=validator.validate(r);
            if(!errores.isEmpty()) {
                resultados.add(Map.of("idLocal",r.id()==null?"":r.id().toString(),"resultado","ERROR","is_synced",false,"mensaje","Datos inválidos"));
                continue;
            }
            try {
                resultados.add(registrar(j,r));
            }
            catch(ResponseStatusException e) {
                resultados.add(Map.of("idLocal",r.id(),"resultado","ERROR","is_synced",false,"mensaje",e.getReason()==null?"Error":e.getReason()));
            }
            catch(DataIntegrityViolationException e) {
                resultados.add(Map.of("idLocal",r.id(),"resultado","ERROR","is_synced",false,"mensaje","Conflicto de datos"));
            }
        }
        return Map.of("resultados",resultados);
    }

    public Object listar(Jwt j,UUID actividad,OffsetDateTime desde) {
        var u=sesion.usuario(j,"DOCENTE","ALUMNO");
        sesion.gestionar(u,actividad);
        String sql="select a.*,i.actividad_id,i.usuario_id,u.nombre,u.apellido from asistencias a join inscripciones i on i.id=a.inscripcion_id join usuarios u on u.id=i.usuario_id where i.actividad_id=?";
        return desde==null?db.lista(sql,actividad):db.lista(sql+" and a.fecha_actualizacion>=?",actividad,desde);
    }

    public Object mias(Jwt j,OffsetDateTime desde) {
        var u=sesion.usuario(j,"ASISTENTE");
        String sql="select a.*,i.actividad_id from asistencias a join inscripciones i on i.id=a.inscripcion_id where i.usuario_id=?";
        return desde==null?db.lista(sql,u.id()):db.lista(sql+" and a.fecha_actualizacion>=?",u.id(),desde);
    }

    public Object revisar(Jwt j,UUID id,String estado) {
        var u=sesion.usuario(j,"DOCENTE");
        var a=db.uno("select i.actividad_id from asistencias a join inscripciones i on i.id=a.inscripcion_id where a.id=?",id);
        sesion.gestionar(u,(UUID)a.get("actividad_id"));
        validar(List.of("VALIDADA","RECHAZADA","PENDIENTE").contains(estado),"Estado inválido");
        db.ejecutar("update asistencias set estado_validacion=? where id=?",estado,id);
        return Map.of("id",id,"estado_validacion",estado);
    }

    public Object resumen(Jwt j,UUID actividad) {
        var u=sesion.usuario(j,"DOCENTE","ALUMNO");
        sesion.gestionar(u,actividad);
        return db.uno("select count(*) inscritos,count(a.id) registros,count(a.id) filter(where a.estado_validacion='VALIDADA') validadas,count(a.id) filter(where a.estado_validacion='PENDIENTE') pendientes,count(a.id) filter(where a.estado_validacion='RECHAZADA') rechazadas from inscripciones i left join asistencias a on a.inscripcion_id=i.id where i.actividad_id=? and i.estado='INSCRITO'",actividad);
    }
}
