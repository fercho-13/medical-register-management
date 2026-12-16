package com.lalcec.config;

import com.lalcec.util.MensajesError;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Prueba una configuración antes de guardarla, en dos pasos, para dar un mensaje preciso:
 *  1. ¿Responde algo en IP:puerto? (si no: MySQL apagado, IP equivocada, firewall o cable).
 *  2. ¿Se puede entrar con usuario y clave, existe la base y tiene las tablas?
 * Se ejecuta fuera del hilo de pantalla (tarda hasta unos segundos si no hay red).
 */
public final class VerificadorConexion {
    private VerificadorConexion() {}

    public static final class Resultado {
        public final boolean ok;
        public final String mensaje;
        Resultado(boolean ok, String mensaje) { this.ok = ok; this.mensaje = mensaje; }
    }

    public static Resultado probar(ConfiguracionConexion c) {
        String host = c.hostEfectivo();
        if (host.isEmpty()) return new Resultado(false, "Escriba la dirección IP de la PC servidor.");

        // Paso 1: el puerto
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, c.getPuerto()), 3000);
        } catch (Exception e) {
            if (c.getModo() == ConfiguracionConexion.Modo.SERVIDOR) {
                return new Resultado(false,
                        "MySQL no responde en esta PC (puerto " + c.getPuerto() + ").\n\n"
                        + "Verifique que MySQL 5.7 esté instalado y que el servicio esté iniciado\n"
                        + "(Inicio → Panel de control → Herramientas administrativas → Servicios → MySQL57).");
            }
            return new Resultado(false,
                    "No se pudo llegar al servidor " + host + ":" + c.getPuerto() + ".\n\n"
                    + "Verifique que:\n"
                    + " • la IP sea la correcta (se ve en la PC servidor, en esta misma pantalla);\n"
                    + " • la PC servidor esté encendida y en la misma red;\n"
                    + " • el Firewall de Windows del servidor permita el puerto " + c.getPuerto() + ".");
        }

        // Paso 2: usuario, clave, base y tablas
        Properties p = new Properties();
        p.setProperty("user", c.getUsuario());
        p.setProperty("password", c.getPassword() == null ? "" : c.getPassword());
        p.setProperty("connectTimeout", "5000");
        p.setProperty("socketTimeout", "10000");
        try (Connection con = DriverManager.getConnection(c.url(), p);
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SHOW TABLES LIKE 'pacientes'")) {
            if (!rs.next()) {
                return new Resultado(false,
                        "La conexión funciona, pero la base \"" + c.getBase() + "\" no tiene las tablas del sistema.\n"
                        + "En la PC servidor hay que ejecutar una vez el script sql/schema.sql.");
            }
            return new Resultado(true, "Conexión correcta con " + host + ":" + c.getPuerto() + ".");
        } catch (SQLException e) {
            return new Resultado(false, MensajesError.mensaje(e));
        }
    }

    /** IPs de esta PC en la red local, para mostrarlas en modo servidor (las necesita el cliente). */
    public static List<String> ipsLocales() {
        List<String> ips = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && !a.isLoopbackAddress() && !a.isLinkLocalAddress()) ips.add(a.getHostAddress());
                }
            }
        } catch (Exception ignored) {
            // sin interfaces: se devuelve la lista vacía
        }
        return ips;
    }
}
