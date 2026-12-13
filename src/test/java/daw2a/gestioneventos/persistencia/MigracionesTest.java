package daw2a.gestioneventos.persistencia;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MigracionesTest {

    private final String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";

    private Flyway flyway(String hasta) {
        return Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .target(hasta)
                .load();
    }

    @Test
    void desdeCeroAplicaTodoYNoRepite() {
        assertEquals(2, flyway("latest").migrate().migrationsExecuted);
        assertEquals(0, flyway("latest").migrate().migrationsExecuted);
    }

    @Test
    void actualizarDeV1AV2ConservaLosDatos() throws SQLException {
        flyway("1").migrate();
        try (Connection c = DriverManager.getConnection(url, "sa", ""); Statement s = c.createStatement()) {
            s.executeUpdate("INSERT INTO organizador (id, nombre) VALUES (1, 'ACME')");
            s.executeUpdate("INSERT INTO evento (id, nombre, descripcion, tipo, organizador_id) "
                    + "VALUES (7, 'Charla', 'x', 'CONGRESO', 1)");
        }

        assertEquals(1, flyway("latest").migrate().migrationsExecuted);

        try (Connection c = DriverManager.getConnection(url, "sa", ""); Statement s = c.createStatement();
             var filas = s.executeQuery("SELECT id, nombre, organizador_id FROM evento")) {
            assertTrue(filas.next());
            assertEquals(7, filas.getLong("id"));
            assertEquals("Charla", filas.getString("nombre"));
            assertEquals(1, filas.getLong("organizador_id"));
            assertFalse(filas.next());
        }
    }

    @Test
    void lasRestriccionesRechazanDatosInvalidos() throws SQLException {
        flyway("latest").migrate();
        try (Connection c = DriverManager.getConnection(url, "sa", ""); Statement s = c.createStatement()) {
            assertThrows(SQLException.class, () -> s.executeUpdate(
                    "INSERT INTO participante (id, nombre, usuario, contrasenia, evento_id) "
                            + "VALUES (1, 'Ana', 'ana_01', 'h', 999)"));
            assertThrows(SQLException.class, () -> s.executeUpdate(
                    "INSERT INTO usuario (id, username, password, nombre, rol) VALUES (1, 'a', 'h', 'A', 'ADMIN')"));
            s.executeUpdate("INSERT INTO organizador (id, nombre) VALUES (1, 'ACME')");
            assertThrows(SQLException.class, () -> s.executeUpdate(
                    "INSERT INTO organizador (id, nombre) VALUES (2, 'ACME')"));
        }
    }
}
