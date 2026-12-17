package cl.syncpass;

import cl.syncpass.service.EncuestaService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EncuestaServiceTest {
    @Test
    void notasEntreUnoYCinco() {
        assertTrue(EncuestaService.valoracionValida(1));
        assertTrue(EncuestaService.valoracionValida(5));
        assertFalse(EncuestaService.valoracionValida(0));
        assertFalse(EncuestaService.valoracionValida(6));
    }
}
