package cl.syncpass;

import cl.syncpass.service.AsistenciaService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AsistenciaServiceTest {
    @Test
    void distanciaMismoPunto() {
        assertEquals(0,AsistenciaService.distancia(0,0,0,0),0.001);
    }

    @Test
    void distanciaFueraDelRadio() {
        assertTrue(AsistenciaService.distancia(0,0,0,0.01)>100);
    }

    @Test
    void compararHashQr() {
        assertEquals(AsistenciaService.hash("qr-demo"),AsistenciaService.hash("qr-demo"));
        assertNotEquals(AsistenciaService.hash("qr-demo"),AsistenciaService.hash("qr-distinto"));
    }
}
