package com.lalcec;

import com.lalcec.util.Registro;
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
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
