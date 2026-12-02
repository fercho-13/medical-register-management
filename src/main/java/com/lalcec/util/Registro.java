package com.lalcec.util;

import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Archivo de log de la aplicación (java.util.logging, sin librerías extra).
 *
 * Se escribe en la carpeta "logs" junto al directorio de trabajo (donde está db.properties):
 * logs/lalcec-0.log es el más nuevo; se rota cada 1 MB y se guardan 5 archivos (máximo ~5 MB en disco).
 * Los mensajes de HikariCP también llegan acá gracias al puente slf4j-jdk14.
 */
public final class Registro {
    private static final String CARPETA = "logs";
    private static boolean iniciado;

    private Registro() {}

    /** Configura el archivo de log. Si no se puede (carpeta sin permisos), la aplicación sigue igual sin log. */
    public static synchronized void iniciar() {
        if (iniciado) return;
        iniciado = true;
        // Una línea por mensaje: fecha, nivel, origen, texto y (si hay) el error completo.
        System.setProperty("java.util.logging.SimpleFormatter.format",
                "%1$tF %1$tT %4$-7s [%3$s] %5$s%6$s%n");
        Logger raiz = Logger.getLogger("");
        try {
            File dir = new File(CARPETA);
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("No se pudo crear " + dir.getAbsolutePath());
            FileHandler fh = new FileHandler(CARPETA + "/lalcec-%g.log", 1024 * 1024, 5, true);
            fh.setEncoding("UTF-8");
            fh.setFormatter(new SimpleFormatter());
            fh.setLevel(Level.INFO);
            raiz.addHandler(fh);
        } catch (IOException | SecurityException e) {
            System.err.println("No se pudo abrir el archivo de log: " + e.getMessage());
        }
        Logger log = get(Registro.class);
        log.info("=== Inicio LALCEC v" + Version.NUMERO
                + " | Java " + System.getProperty("java.version")
                + " (" + System.getProperty("sun.arch.data.model", "?") + " bits, " + System.getProperty("os.arch") + ")"
                + " | " + System.getProperty("os.name") + " " + System.getProperty("os.version") + " ===");
    }

    public static Logger get(Class<?> clase) {
        return Logger.getLogger(clase.getName());
    }
}
