package com.lalcec.config;

import com.lalcec.util.Rutas;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/**
 * Los datos de conexión que elige el usuario en la pantalla de configuración, y cómo se guardan en db.properties.
 *
 * Además de db.url / db.user / db.password (que es lo que lee ConexionDB, igual que antes), se guardan
 * app.modo, db.host, db.puerto y db.base para poder volver a mostrar la pantalla con los valores cargados.
 *
 * IMPORTANTE: db.properties vive en la carpeta del usuario (ver Rutas), nunca en el repositorio.
 * La contraseña queda escrita en ese archivo en texto plano, igual que en la v1.1.
 */
public class ConfiguracionConexion {
    public enum Modo { SERVIDOR, CLIENTE }

    public static final int PUERTO_DEFECTO = 3306;
    public static final String BASE_DEFECTO = "lalcec_db";
    public static final String USUARIO_DEFECTO = "lalcec";

    private Modo modo = Modo.SERVIDOR;
    private String host = "localhost";
    private int puerto = PUERTO_DEFECTO;
    private String base = BASE_DEFECTO;
    private String usuario = USUARIO_DEFECTO;
    private String password = "";

    /** ¿Hay que mostrar la pantalla de primer arranque? Sí, si no hay db.properties ni variable DB_URL. */
    public static boolean faltaConfigurar() {
        String env = System.getenv("DB_URL");
        if (env != null && !env.isEmpty()) return false;
        return !Rutas.archivoConfig().isFile();
    }

    /** Lee db.properties si existe; si no, devuelve los valores por defecto. */
    public static ConfiguracionConexion cargar() {
        ConfiguracionConexion c = new ConfiguracionConexion();
        File f = Rutas.archivoConfig();
        if (!f.isFile()) return c;
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(f)) {
            p.load(in);
        } catch (IOException e) {
            return c;
        }
        c.modo = "cliente".equalsIgnoreCase(p.getProperty("app.modo")) ? Modo.CLIENTE : Modo.SERVIDOR;
        c.host = p.getProperty("db.host", c.host);
        c.base = p.getProperty("db.base", c.base);
        c.usuario = p.getProperty("db.user", c.usuario);
        c.password = p.getProperty("db.password", "");
        try {
            c.puerto = Integer.parseInt(p.getProperty("db.puerto", String.valueOf(PUERTO_DEFECTO)).trim());
        } catch (NumberFormatException ignored) {
            c.puerto = PUERTO_DEFECTO;
        }
        return c;
    }

    /** URL JDBC con los mismos parámetros que usaba la v1.1 por defecto. */
    public String url() {
        return "jdbc:mysql://" + hostEfectivo() + ":" + puerto + "/" + base
                + "?useSSL=false&useUnicode=true&characterEncoding=UTF-8"
                + "&serverTimezone=America/Argentina/Buenos_Aires";
    }

    /** En modo servidor la base está en esta misma PC. */
    public String hostEfectivo() {
        return modo == Modo.SERVIDOR ? "localhost" : host.trim();
    }

    /** Escribe db.properties (lo crea o lo reemplaza). */
    public File guardar() throws IOException {
        Properties p = new Properties();
        p.setProperty("app.modo", modo == Modo.SERVIDOR ? "servidor" : "cliente");
        p.setProperty("db.host", hostEfectivo());
        p.setProperty("db.puerto", String.valueOf(puerto));
        p.setProperty("db.base", base);
        p.setProperty("db.url", url());
        p.setProperty("db.user", usuario);
        p.setProperty("db.password", password == null ? "" : password);
        File f = Rutas.archivoConfig();
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        try (OutputStream out = new FileOutputStream(tmp)) {
            // store() escapa los caracteres especiales (por ejemplo ":" "=" "\" en la contraseña).
            p.store(out, "Configuracion de LALCEC (generada por el programa). Modo: " + p.getProperty("app.modo")
                    + ". No subir este archivo a git: contiene la clave de la base.");
        }
        if (f.exists() && !f.delete()) throw new IOException("No se pudo reemplazar " + f.getAbsolutePath());
        if (!tmp.renameTo(f)) throw new IOException("No se pudo escribir " + f.getAbsolutePath());
        return f;
    }

    public Modo getModo() { return modo; }
    public void setModo(Modo modo) { this.modo = modo; }
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }
    public int getPuerto() { return puerto; }
    public void setPuerto(int puerto) { this.puerto = puerto; }
    public String getBase() { return base; }
    public void setBase(String base) { this.base = base; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
