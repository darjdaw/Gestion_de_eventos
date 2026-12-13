package daw2a.gestioneventos.seguridad;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tokens invalidados con logout, identificados por su claim {@code jti}.
 * Está en memoria: se pierde al reiniciar la aplicación (una lista persistente es la ampliación recomendada).
 * Cada entrada se elimina cuando el token habría caducado de todos modos.
 */
@Component
public class ListaTokensRevocados {

    private final Map<String, Instant> revocados = new ConcurrentHashMap<>();

    public void revocar(String jti, Instant caducidad) {
        purgarCaducados();
        revocados.put(jti, caducidad);
    }

    public boolean estaRevocado(String jti) {
        return jti != null && revocados.containsKey(jti);
    }

    private void purgarCaducados() {
        Instant ahora = Instant.now();
        revocados.values().removeIf(caducidad -> caducidad.isBefore(ahora));
    }
}
