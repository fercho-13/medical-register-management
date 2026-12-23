package com.lalcec;

import com.lalcec.config.ConfiguracionConexion;
import com.lalcec.util.Registro;
import com.lalcec.view.ConfiguracionDialog;
import com.lalcec.view.MainFrame;

import javax.swing.*;
import java.util.logging.Level;

public class Main {
    public static void main(String[] args) {
        Registro.iniciar();
        // Cualquier error no previsto queda en el log en lugar de perderse en la consola.
        Thread.setDefaultUncaughtExceptionHandler((t, e) ->
                Registro.get(Main.class).log(Level.SEVERE, "Error no controlado en el hilo " + t.getName(), e));
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // se mantiene el look and feel por defecto
        }
        // Primer arranque (no hay db.properties) o acceso directo "Configurar conexión" (argumento --configurar):
        // se pregunta si esta PC es servidor o cliente antes de abrir la ventana principal.
        boolean pedirConfig = ConfiguracionConexion.faltaConfigurar();
        for (String a : args) if ("--configurar".equalsIgnoreCase(a)) pedirConfig = true;
        final boolean primerArranque = ConfiguracionConexion.faltaConfigurar();
        final boolean configurar = pedirConfig;
        SwingUtilities.invokeLater(() -> {
            if (configurar) {
                ConfiguracionDialog d = new ConfiguracionDialog(null, primerArranque);
                d.setVisible(true);
                if (primerArranque && !d.isGuardado()) {
                    System.exit(0);   // sin configuración no tiene sentido abrir la ventana principal
                    return;
                }
            }
            new MainFrame().setVisible(true);
        });
    }
}
