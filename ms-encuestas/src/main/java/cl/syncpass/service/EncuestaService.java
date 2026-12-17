package cl.syncpass.service;

import java.time.*;
import java.util.*;
import jakarta.validation.Validator;
import cl.syncpass.dto.EncuestaDtos.Registro;
import cl.syncpass.repository.DatosRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import static cl.syncpass.service.SesionService.*;

@Service
public class EncuestaService {
    private final DatosRepository db;
    private final SesionService sesion;
    private final TransactionTemplate tx;
    private final Validator validator;
    public EncuestaService(DatosRepository db,SesionService sesion,TransactionTemplate tx,Validator validator) {
        this.db=db;
        this.sesion=sesion;
        this.tx=tx;
        this.validator=validator;
    }

    public static boolean valoracionValida(int valor) {
        return valor>=1 && valor<=5;
    }

    private OffsetDateTime fecha(Object o) {
        if(o instanceof java.sql.Timestamp t)return t.toInstant().atOffset(ZoneOffset.UTC);
        if(o instanceof OffsetDateTime t)return t;
        throw new IllegalStateException("Fecha inesperada");
    }

    public Map<String,Object> registrar(Jwt j,Registro r) {
        return Objects.requireNonNull(tx.execute(s->guardar(j,r)));
    }

    private Map<String,Object> respuesta(Registro r,Map<String,Object> e,String resultado) {
        return Map.of("idLocal",r.id(),"idServidor",e.get("id"),"resultado",resultado,"is_synced",true,"fecha_sincronizacion",e.get("fecha_sincronizacion"));
    }

    private Map<String,Object> guardar(Jwt j,Registro r) {
        var u=sesion.usuario(j,"ASISTENTE");
        var a=db.uno("select a.id,a.estado_validacion,a.fecha_marcacion,i.usuario_id from asistencias a join inscripciones i on i.id=a.inscripcion_id where a.id=? for update of a",r.asistenciaId());
        if(!u.id().equals(a.get("usuario_id")))prohibido();
        var porId=db.lista("select * from encuestas where id=?",r.id());
        if(!porId.isEmpty()) {
            var e=porId.get(0);
            if(!r.asistenciaId().equals(e.get("asistencia_id")))throw new ResponseStatusException(HttpStatus.CONFLICT,"UUID ocupado por otra encuesta");
            return respuesta(r,e,"YA_REGISTRADA");
        }
        validar(a.get("estado_validacion").equals("VALIDADA"),"La asistencia debe estar validada");
        validar(valoracionValida(r.satisfaccion())&&valoracionValida(r.utilidad()),"Valoración entre 1 y 5");
        validar(!r.fechaRespuesta().isBefore(fecha(a.get("fecha_marcacion"))) && !r.fechaRespuesta().isAfter(OffsetDateTime.now().plusMinutes(5)),"Fecha de respuesta inválida");
        var prev=db.lista("select * from encuestas where asistencia_id=?",r.asistenciaId());
        if(!prev.isEmpty())return respuesta(r,prev.get(0),"YA_REGISTRADA");
        db.ejecutar("insert into encuestas(id,asistencia_id,satisfaccion,utilidad,comentario,fecha_respuesta) values (?,?,?,?,?,?)",r.id(),r.asistenciaId(),r.satisfaccion(),r.utilidad(),r.comentario(),r.fechaRespuesta());
        return respuesta(r,db.uno("select * from encuestas where id=?",r.id()),"GUARDADA");
    }

    public Object lote(Jwt j,List<Registro> registros) {
        sesion.usuario(j,"ASISTENTE");
        List<Map<String,Object>> resultados=new ArrayList<>();
        for(Registro r:registros) {
            if(!validator.validate(r).isEmpty()) {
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
        var u=sesion.usuario(j,"DOCENTE");
        sesion.gestionar(u,actividad);
        String sql="select e.* from encuestas e join asistencias a on a.id=e.asistencia_id join inscripciones i on i.id=a.inscripcion_id where i.actividad_id=?";
        return desde==null?db.lista(sql,actividad):db.lista(sql+" and e.fecha_actualizacion>=?",actividad,desde);
    }

    public Object mias(Jwt j,OffsetDateTime desde) {
        var u=sesion.usuario(j,"ASISTENTE");
        String sql="select e.* from encuestas e join asistencias a on a.id=e.asistencia_id join inscripciones i on i.id=a.inscripcion_id where i.usuario_id=?";
        return desde==null?db.lista(sql,u.id()):db.lista(sql+" and e.fecha_actualizacion>=?",u.id(),desde);
    }

    public Object resumen(Jwt j,UUID actividad) {
        var u=sesion.usuario(j,"DOCENTE");
        sesion.gestionar(u,actividad);
        return db.uno("select count(*) total,round(avg(e.satisfaccion),2) promedio_satisfaccion,round(avg(e.utilidad),2) promedio_utilidad from encuestas e join asistencias a on a.id=e.asistencia_id join inscripciones i on i.id=a.inscripcion_id where i.actividad_id=? and a.estado_validacion='VALIDADA'",actividad);
    }
}
