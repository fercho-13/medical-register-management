package com.lalcec.util;

import java.io.File;

/**
 * Dónde guarda la aplicación sus archivos propios (db.properties y la carpeta logs).
 *
 * Por qué hace falta: con el instalador, el programa queda en "C:\Program Files\LALCEC", una carpeta donde
 * Windows 7/8.1 NO deja escribir a un usuario común. Por eso la configuración y el log van a una carpeta del
 * usuario: %APPDATA%\LALCEC (por ejemplo C:\Users\Secretaria\AppData\Roaming\LALCEC).
 *
 * Orden de búsqueda:
 *  1. Propiedad de Java -Dlalcec.home=CARPETA (para casos especiales o pruebas).
 *  2. Si hay un db.properties en la carpeta actual, se usa la carpeta actual. Así sigue funcionando como
 *     hasta ahora para quien ejecuta "java -jar target/myapp.jar" desde el proyecto (modo desarrollo).
 *  3. Windows: %APPDATA%\LALCEC. Linux/otros: ~/.lalcec.
 */
public final class Rutas {
    public static final String ARCHIVO_CONFIG = "db.properties";
    private static File carpeta;

    private Rutas() {}

    public static synchronized File carpetaDatos() {
        if (carpeta == null) {
            carpeta = calcular();
            if (!carpeta.isDirectory()) carpeta.mkdirs();
        }
        return carpeta;
    }

    /** Archivo db.properties que usa la aplicación (puede no existir todavía: primer arranque). */
    public static File archivoConfig() {
        return new File(carpetaDatos(), ARCHIVO_CONFIG);
    }

    private static File calcular() {
        String prop = System.getProperty("lalcec.home");
        if (prop != null && !prop.trim().isEmpty()) return new File(prop.trim()).getAbsoluteFile();

        File actual = new File(ARCHIVO_CONFIG).getAbsoluteFile();
        if (actual.isFile()) return actual.getParentFile();

        String appData = System.getenv("APPDATA");
        if (esWindows() && appData != null && !appData.isEmpty()) return new File(appData, "LALCEC");
        return new File(System.getProperty("user.home"), ".lalcec");
    }

    public static boolean esWindows() {
        return System.getProperty("os.name", "").toLowerCase().startsWith("windows");
    }
}
