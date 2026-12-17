package cl.syncpass;

import cl.syncpass.service.UsuarioService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UsuarioServiceTest {
    @Test
    void normalizarCorreo() {
        assertEquals("alumno@syncpass.example",UsuarioService.correoNormalizado(" ALUMNO@syncpass.example "));
    }

    @Test
    void passwordDemo() {
        var encoder=new BCryptPasswordEncoder();
        assertTrue(encoder.matches("SyncPassDemo2026!","$2y$10$P4/YOIhboKJnR5Zk.CP5oeI9lheFKNpAqrEZyXTQessARX0h2ljUq"));
        assertFalse(encoder.matches("incorrecta","$2y$10$P4/YOIhboKJnR5Zk.CP5oeI9lheFKNpAqrEZyXTQessARX0h2ljUq"));
    }
}
