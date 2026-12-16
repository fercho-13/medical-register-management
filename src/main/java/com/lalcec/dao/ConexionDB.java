package com.lalcec.dao;

import com.lalcec.util.Registro;
import com.lalcec.util.Rutas;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Punto único de acceso a la base de datos: un pool chico de conexiones (HikariCP 4.0.3, compatible con Java 8).
 *
 * Por qué un pool: en la v1.0 había UNA sola Connection compartida por todos los hilos. Si dos ventanas
 * consultaban a la vez, podían pisarse (por ejemplo, una transacción a medias de una mezclada con la otra).
 * Ahora cada operación pide una conexión propia y la devuelve al terminar:
 *
 *     try (Connection c = ConexionDB.getInstance().getConnection()) { ... }   // close() = devolver al pool
 *
 * El pool además se encarga de la reconexión: descarta las conexiones muertas (servidor reiniciado, cable
 * desconectado) y abre nuevas cuando el servidor vuelve, sin reiniciar el programa.
 *
 * Configuración (prioridad): variables DB_URL/DB_USER/DB_PASSWORD → db.properties → valores por defecto.
 * db.properties se busca en la carpeta de datos (ver Rutas: la carpeta actual en desarrollo, %APPDATA%\LALCEC
 * con el instalador). Lo genera la pantalla de configuración (ConfiguracionDialog).
 * Opcional en db.properties: db.pool.max (conexiones máximas, por defecto 3).
 */
public final class ConexionDB {
    private static final Logger LOG = Registro.get(ConexionDB.class);

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/lalcec_db?useSSL=false&useUnicode=true&characterEncoding=UTF-8"
            + "&serverTimezone=America/Argentina/Buenos_Aires";

    private static final ConexionDB INSTANCE = new ConexionDB();
    private final Properties props = new Properties();
    private HikariDataSource pool;

    private ConexionDB() {
        leerArchivo();
        Runtime.getRuntime().addShutdownHook(new Thread(this::cerrar, "cierre-pool"));
    }

    private void leerArchivo() {
        props.clear();
        try (InputStream in = new FileInputStream(Rutas.archivoConfig())) {
            props.load(in);
        } catch (IOException ignored) {
            // sin archivo: se usan variables de entorno / valores por defecto
        }
    }

    /**
     * Vuelve a leer db.properties (después de cambiar la conexión desde el menú). Cierra el pool actual;
     * el próximo getConnection() abre uno nuevo con los datos nuevos.
     */
    public synchronized void recargarConfiguracion() {
        cerrar();
        leerArchivo();
        LOG.info("Configuración de conexión recargada desde " + Rutas.archivoConfig().getAbsolutePath());
    }

    public static ConexionDB getInstance() { return INSTANCE; }

    private String cfg(String env, String key, String def) {
        String v = env == null ? null : System.getenv(env);
        return v != null && !v.isEmpty() ? v : props.getProperty(key, def);
    }

    /**
     * Devuelve una conexión del pool. QUIEN LA PIDE DEBE CERRARLA (try-with-resources): close() la devuelve.
     * Si el servidor no responde, espera como máximo ~8 segundos y lanza SQLException.
     */
    public Connection getConnection() throws SQLException {
        return pool().getConnection();
    }

    /**
     * El pool se crea la primera vez que se lo necesita. Si falla (servidor apagado, clave incorrecta) no se
     * guarda, así el próximo intento vuelve a probar: el programa abre aunque el servidor esté caído.
     */
    private synchronized HikariDataSource pool() throws SQLException {
        if (pool != null) return pool;
        HikariConfig hc = new HikariConfig();
        hc.setPoolName("LALCEC");
        hc.setJdbcUrl(cfg("DB_URL", "db.url", DEFAULT_URL));
        hc.setUsername(cfg("DB_USER", "db.user", "root"));
        hc.setPassword(cfg("DB_PASSWORD", "db.password", ""));

        // Tamaño: pocas conexiones alcanzan para un equipo con una persona usándolo, y no cargan al servidor (2 GB).
        hc.setMaximumPoolSize(entero(cfg(null, "db.pool.max", "3"), 3));
        hc.setMinimumIdle(1);
        hc.setConnectionTimeout(8_000);      // espera máxima para obtener una conexión
        hc.setValidationTimeout(3_000);      // ping al servidor antes de entregar una conexión
        hc.setIdleTimeout(300_000);          // cierra conexiones extra sin uso tras 5 min
        hc.setKeepaliveTime(120_000);        // ping cada 2 min a las conexiones quietas (detecta cortes de red)
        hc.setMaxLifetime(1_800_000);        // recicla cada 30 min, muy por debajo del wait_timeout de MySQL (8 h)

        // Parámetros del driver Connector/J 5.1. Si la URL de db.properties ya los trae, manda la URL.
        hc.addDataSourceProperty("connectTimeout", "5000");   // 5 s para abrir la conexión TCP
        hc.addDataSourceProperty("socketTimeout", "30000");   // 30 s máximo esperando una respuesta
        hc.addDataSourceProperty("tcpKeepAlive", "true");
        try {
            pool = new HikariDataSource(hc);
            LOG.info("Pool de conexiones listo: " + sinClave(hc.getJdbcUrl()) + " usuario=" + hc.getUsername()
                    + " max=" + hc.getMaximumPoolSize());
            return pool;
        } catch (RuntimeException e) {
            // HikariCP envuelve el error original (ej. "Access denied") en una excepción propia.
            Throwable causa = e.getCause() != null ? e.getCause() : e;
            if (causa instanceof SQLException) throw (SQLException) causa;
            throw new SQLException("No se pudo iniciar la conexión con la base de datos", "08001", e);
        }
    }

    /** Cierra todas las conexiones (al salir del programa). */
    public synchronized void cerrar() {
        if (pool != null) {
            pool.close();
            pool = null;
        }
    }

    private static int entero(String s, int def) {
        try {
            int n = Integer.parseInt(s.trim());
            return n > 0 ? n : def;
        } catch (RuntimeException e) {
            return def;
        }
    }

    /** Para el log: oculta una eventual password escrita dentro de la URL. */
    static String sinClave(String url) {
        return url == null ? null : url.replaceAll("(?i)(password=)[^&]*", "$1****");
    }
}
