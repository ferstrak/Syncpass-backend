package cl.syncpass.service;

import java.time.*;
import java.util.*;
import cl.syncpass.repository.DatosRepository;
import cl.syncpass.dto.ActividadDtos.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static cl.syncpass.service.SesionService.*;

@Service
public class ActividadService {
    private final DatosRepository db;
    private final SesionService sesion;
    public ActividadService(DatosRepository db,SesionService sesion) {
        this.db=db;
        this.sesion=sesion;
    }

    public static boolean fechasValidas(OffsetDateTime inicio,OffsetDateTime termino) {
        return termino.isAfter(inicio);
    }

    private void docenteProyecto(UUID id,UUID docente) {
        if(!db.existe("select 1 from proyectos where id=? and docente_id=?",id,docente)) prohibido();
    }

    private String filtro(SesionService.Usuario u) {
        return switch(u.rol()) {
            case "DOCENTE" -> "p.docente_id=?";
            case "ALUMNO" -> "exists(select 1 from voluntarios_asignados v where v.actividad_id=a.id and v.alumno_id=? and v.activo)";
            default -> "(a.estado in ('PLANIFICADO','ACTIVO') or exists(select 1 from inscripciones i where i.actividad_id=a.id and i.usuario_id=?))";
        };
    }

    public Object proyecto(Jwt j,Proyecto p) {
        var u=sesion.usuario(j,"DOCENTE");
        validar(!p.fechaTermino().isBefore(p.fechaInicio()),"Fechas inválidas");
        UUID id=UUID.randomUUID();
        db.ejecutar("insert into proyectos(id,docente_id,titulo,descripcion,area_tematica,unidad_vecinal,fecha_inicio,fecha_termino) values (?,?,?,?,?,?,?,?)",id,u.id(),p.titulo(),p.descripcion(),p.areaTematica(),p.unidadVecinal(),p.fechaInicio(),p.fechaTermino());
        return Map.of("id",id);
    }

    public Object actividad(Jwt j,Actividad a) {
        var u=sesion.usuario(j,"DOCENTE");
        docenteProyecto(a.proyectoId(),u.id());
        validar(fechasValidas(a.fechaInicio(),a.fechaTermino()),"Fechas inválidas");
        UUID id=UUID.randomUUID();
        db.ejecutar("insert into actividades(id,proyecto_id,nombre,descripcion,fecha_inicio,fecha_termino,cupos_maximos,recinto,direccion,latitud,longitud,radio_metros) values (?,?,?,?,?,?,?,?,?,?,?,?)",id,a.proyectoId(),a.nombre(),a.descripcion(),a.fechaInicio(),a.fechaTermino(),a.cuposMaximos(),a.recinto(),a.direccion(),a.latitud(),a.longitud(),a.radioMetros());
        return Map.of("id",id);
    }

    public Object proyectos(Jwt j) {
        var u=sesion.usuario(j);
        return listaProyectos(u);
    }

    private List<Map<String,Object>> listaProyectos(SesionService.Usuario u) {
        if(u.rol().equals("DOCENTE")) return db.lista("select * from proyectos where docente_id=? order by id",u.id());
        return db.lista("select distinct p.* from proyectos p join actividades a on a.proyecto_id=p.id where "+filtro(u)+" order by p.id",u.id());
    }

    private List<Map<String,Object>> listaActividades(SesionService.Usuario u) {
        return db.lista("select a.* from actividades a join proyectos p on p.id=a.proyecto_id where "+filtro(u)+" order by a.id",u.id());
    }

    public Object actividades(Jwt j) {
        return listaActividades(sesion.usuario(j));
    }

    private void validarEstado(String estado) {
        validar(List.of("PLANIFICADO","ACTIVO","FINALIZADO","CANCELADO").contains(estado),"Estado inválido");
    }

    public Object estado(Jwt j,UUID id,String estado) {
        var u=sesion.usuario(j,"DOCENTE");
        sesion.gestionar(u,id);
        validarEstado(estado);
        db.ejecutar("update actividades set estado=? where id=?",estado,id);
        return Map.of("id",id,"estado",estado);
    }

    public Object estadoProyecto(Jwt j,UUID id,String estado) {
        var u=sesion.usuario(j,"DOCENTE");
        docenteProyecto(id,u.id());
        validarEstado(estado);
        db.ejecutar("update proyectos set estado=? where id=?",estado,id);
        return Map.of("id",id,"estado",estado);
    }

    public Object asignar(Jwt j,UUID id,UUID alumno) {
        var u=sesion.usuario(j,"DOCENTE");
        sesion.gestionar(u,id);
        validar(db.existe("select 1 from usuarios where id=? and rol_id=2 and activo",alumno),"Alumno inválido");
        db.ejecutar("insert into voluntarios_asignados(actividad_id,alumno_id) values (?,?) on conflict(actividad_id,alumno_id) do update set activo=true",id,alumno);
        return Map.of("mensaje","Alumno asignado");
    }

    public Object quitar(Jwt j,UUID id,UUID alumno) {
        var u=sesion.usuario(j,"DOCENTE");
        sesion.gestionar(u,id);
        db.ejecutar("update voluntarios_asignados set activo=false where actividad_id=? and alumno_id=?",id,alumno);
        return Map.of("mensaje","Asignación desactivada");
    }

    @Transactional
    public Object inscribir(Jwt j,UUID id) {
        var u=sesion.usuario(j,"ASISTENTE");
        var a=db.uno("select * from actividades where id=? for update",id);
        validar(List.of("PLANIFICADO","ACTIVO").contains(a.get("estado")),"Actividad cerrada");
        var prev=db.lista("select id,estado from inscripciones where actividad_id=? and usuario_id=?",id,u.id());
        if(!prev.isEmpty() && prev.get(0).get("estado").equals("INSCRITO"))return prev.get(0);
        long total=((Number)db.uno("select count(*) total from inscripciones where actividad_id=? and estado='INSCRITO'",id).get("total")).longValue();
        validar(total<((Number)a.get("cupos_maximos")).intValue(),"No quedan cupos");
        db.ejecutar("insert into inscripciones(actividad_id,usuario_id) values (?,?) on conflict(actividad_id,usuario_id) do update set estado='INSCRITO'",id,u.id());
        return db.uno("select id,estado from inscripciones where actividad_id=? and usuario_id=?",id,u.id());
    }

    @Transactional
    public Object cancelar(Jwt j,UUID id) {
        var u=sesion.usuario(j,"ASISTENTE");
        db.uno("select id from actividades where id=? for update",id);
        db.lista("select id from inscripciones where actividad_id=? and usuario_id=? for update",id,u.id());
        validar(!db.existe("select 1 from asistencias a join inscripciones i on i.id=a.inscripcion_id where i.actividad_id=? and i.usuario_id=?",id,u.id()),"Ya existe asistencia");
        db.ejecutar("update inscripciones set estado='CANCELADO' where actividad_id=? and usuario_id=?",id,u.id());
        return Map.of("mensaje","Inscripción cancelada");
    }

    public Object inscritos(Jwt j,UUID id) {
        var u=sesion.usuario(j,"DOCENTE","ALUMNO");
        sesion.gestionar(u,id);
        return db.lista("select i.*,u.nombre,u.apellido from inscripciones i join usuarios u on u.id=i.usuario_id where i.actividad_id=? order by u.nombre",id);
    }

    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Object sync(Jwt j,OffsetDateTime desde) {
        var u=sesion.usuario(j);
        var ahora=db.uno("select transaction_timestamp() fecha").get("fecha");
        var proyectos=listaProyectos(u);
        var actividades=listaActividades(u);
        var asignaciones=db.lista("select v.* from voluntarios_asignados v join actividades a on a.id=v.actividad_id join proyectos p on p.id=a.proyecto_id where "+(u.rol().equals("DOCENTE")?"p.docente_id=?":"v.alumno_id=?"),u.id());
        var inscripciones=db.lista("select i.* from inscripciones i join actividades a on a.id=i.actividad_id join proyectos p on p.id=a.proyecto_id where "+(u.rol().equals("ASISTENTE")?"i.usuario_id=?":filtro(u)),u.id());
        validar(desde==null || !desde.toInstant().isAfter(instante(ahora)),"Marca de sincronización futura");
        var cambios=Map.of("proyectos",cambios(proyectos,desde),"actividades",cambios(actividades,desde),"voluntarios",cambios(asignaciones,desde),"inscripciones",cambios(inscripciones,desde));
        return Map.of("fechaServidor",ahora,"desde",desde==null?"":desde.toString(),"snapshotCompleto",true,"proyectos",proyectos,"actividades",actividades,"voluntarios",asignaciones,"inscripciones",inscripciones,"cambios",cambios);
    }

    private Instant instante(Object fecha) {
        if(fecha instanceof java.sql.Timestamp t)return t.toInstant();
        if(fecha instanceof OffsetDateTime t)return t.toInstant();
        throw new IllegalStateException("Fecha inesperada");
    }

    private List<Object> cambios(List<Map<String,Object>> filas,OffsetDateTime desde) {
        return filas.stream().filter(f->desde==null || !instante(f.get("fecha_actualizacion")).isBefore(desde.toInstant())).map(f->f.get("id")).toList();
    }

    public Object voluntarios(Jwt j,UUID id) {
        var u=sesion.usuario(j,"DOCENTE","ALUMNO");
        sesion.gestionar(u,id);
        return db.lista("select v.*,u.nombre,u.apellido from voluntarios_asignados v join usuarios u on u.id=v.alumno_id where v.actividad_id=? and v.activo",id);
    }
}
