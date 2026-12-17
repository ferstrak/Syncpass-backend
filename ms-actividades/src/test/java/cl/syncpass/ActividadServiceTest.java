package cl.syncpass;

import cl.syncpass.service.ActividadService;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ActividadServiceTest {
    @Test
    void validarFechas() {
        var inicio=OffsetDateTime.parse("2026-12-01T10:00:00-03:00");
        assertTrue(ActividadService.fechasValidas(inicio,inicio.plusHours(2)));
        assertFalse(ActividadService.fechasValidas(inicio,inicio.minusHours(1)));
        assertFalse(ActividadService.fechasValidas(inicio,inicio));
    }
}
