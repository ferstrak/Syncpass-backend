package cl.syncpass.repository;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Repository
public class DatosRepository {
    private final JdbcTemplate jdbc;
    public DatosRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String,Object>> lista(String sql, Object... args) {
        return jdbc.queryForList(sql, args);
    }

    public Map<String,Object> uno(String sql, Object... args) {
        var filas = lista(sql, args);
        if (filas.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado");
        return filas.get(0);
    }

    public boolean existe(String sql, Object... args) {
        return !lista(sql, args).isEmpty();
    }

    public int ejecutar(String sql, Object... args) {
        return jdbc.update(sql, args);
    }
}
