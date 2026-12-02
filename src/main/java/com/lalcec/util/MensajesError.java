package com.lalcec.util;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traduce un error técnico (SQLException, problemas de red, etc.) a un mensaje que una secretaria o un médico
 * puedan entender. El detalle técnico completo NO se muestra: queda en el archivo de log.
 *
 * Los códigos de error son los de MySQL 5.7 (MariaDB usa los mismos para estos casos).
 */
public final class MensajesError {
    private static final Pattern DUPLICADO = Pattern.compile("Duplicate entry '(.*)' for key '([^']*)'");

    private MensajesError() {}

    /** Tipo de problema: sirve para decidir si conviene ofrecer "Reintentar". */
    public enum Tipo { CONEXION, DATOS, PERMISOS, OTRO }

    public static Tipo tipo(Throwable t) {
        // Primero los códigos concretos de MySQL (ej.: clave incorrecta llega envuelta en un error del pool).
        for (Throwable c = t; c != null; c = siguiente(c)) {
            if (c instanceof SQLException) {
                int code = ((SQLException) c).getErrorCode();
                if (code == 1045 || code == 1044 || code == 1142 || code == 1049) return Tipo.PERMISOS;
                if (code == 1062 || code == 1451 || code == 1452 || code == 1406 || code == 1048) return Tipo.DATOS;
            }
        }
        for (Throwable c = t; c != null; c = siguiente(c)) {
            if (esConexion(c)) return Tipo.CONEXION;
        }
        return Tipo.OTRO;
    }

    /** Mensaje para mostrar en pantalla. */
    public static String mensaje(Throwable t) {
        for (Throwable c = t; c != null; c = siguiente(c)) {
            if (c instanceof IllegalArgumentException && c.getMessage() != null) return c.getMessage();
            if (c instanceof SQLException) {
                String m = porCodigo((SQLException) c);
                if (m != null) return m;
            }
        }
        for (Throwable c = t; c != null; c = siguiente(c)) {
            if (c instanceof SocketTimeoutException
                    || (c.getMessage() != null && c.getMessage().contains("Read timed out"))) {
                return "El servidor tardó demasiado en responder.\n"
                        + "Puede estar muy ocupado o la red estar lenta. Espere unos segundos y vuelva a intentar.";
            }
        }
        if (tipo(t) == Tipo.CONEXION) {
            return "No se pudo conectar con el servidor de la base de datos.\n\n"
                    + "Verifique que:\n"
                    + " • la PC servidor (Secretaría) esté encendida y MySQL iniciado;\n"
                    + " • este equipo esté conectado a la red del consultorio;\n"
                    + " • la dirección del servidor en db.properties sea la correcta.\n\n"
                    + "Cuando se resuelva, vuelva a intentar: el programa se reconecta solo.";
        }
        return "Ocurrió un error inesperado y la operación no se completó.\n"
                + "El detalle técnico quedó guardado en el archivo de log (carpeta \"logs\").";
    }

    private static String porCodigo(SQLException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage();
        switch (e.getErrorCode()) {
            case 1062: { // clave única repetida
                Matcher m = DUPLICADO.matcher(msg);
                String valor = m.find() ? m.group(1) : null;
                String clave = valor != null ? m.group(2) : "";
                if (clave.equals("dni") || clave.endsWith(".dni")) {
                    return "Ya existe una persona registrada con el DNI " + valor + ".\n"
                            + "Búsquela con ese DNI antes de cargarla de nuevo.";
                }
                return "Ya existe un registro con el valor " + (valor != null ? "\"" + valor + "\"" : "ingresado")
                        + ", que no se puede repetir.";
            }
            case 1451:
                return "No se puede eliminar porque tiene otros datos asociados (por ejemplo, consultas registradas).";
            case 1452:
                return "Uno de los datos elegidos (médico, especialidad u obra social) ya no existe en la base.\n"
                        + "Cierre la ventana y vuelva a abrirla para actualizar las listas.";
            case 1406:
                return "Uno de los datos ingresados es demasiado largo. Acórtelo y vuelva a intentar.";
            case 1048:
                return "Falta completar un dato obligatorio.";
            case 1045:
                return "El servidor rechazó el usuario o la contraseña de la base de datos.\n"
                        + "Revise db.user y db.password en el archivo db.properties de este equipo.";
            case 1044:
            case 1142:
                return "El usuario de la base de datos no tiene permiso para esta operación.\n"
                        + "Pida al administrador que revise los permisos (GRANT) del usuario.";
            case 1049:
                return "La base de datos indicada en db.properties no existe en el servidor.\n"
                        + "Revise el nombre al final de db.url (debería ser lalcec_db).";
            case 1040:
                return "El servidor tiene demasiadas conexiones abiertas. Espere un momento y vuelva a intentar.";
            case 1205:
            case 1213:
                return "Otro equipo estaba modificando los mismos datos. Vuelva a intentar.";
            default:
                return null;
        }
    }

    private static boolean esConexion(Throwable c) {
        if (c instanceof ConnectException || c instanceof UnknownHostException
                || c instanceof SQLTransientConnectionException) return true;
        if (c instanceof SQLException) {
            String state = ((SQLException) c).getSQLState();
            if (state != null && state.startsWith("08")) return true;
            int code = ((SQLException) c).getErrorCode();
            if (code == 2002 || code == 2003 || code == 2006 || code == 2013 || code == 1040) return true;
        }
        String cls = c.getClass().getName();
        return cls.endsWith("CommunicationsException") || cls.endsWith("PoolInitializationException");
    }

    private static Throwable siguiente(Throwable c) {
        Throwable n = c.getCause();
        if (n == null && c instanceof SQLException) n = ((SQLException) c).getNextException();
        return n == c ? null : n;
    }
}
