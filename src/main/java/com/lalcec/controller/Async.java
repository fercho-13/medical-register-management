package com.lalcec.controller;

import com.lalcec.util.MensajesError;
import com.lalcec.util.Registro;

import javax.swing.*;
import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ejecuta trabajo de BD fuera del hilo de Swing (SwingWorker) y vuelve al EDT con el resultado o el error.
 *
 * Dos variantes:
 *  - {@link #cargar}: para LECTURAS (buscar, listar). Si falla la conexión ofrece "Reintentar", porque leer
 *    dos veces no tiene efectos secundarios.
 *  - {@link #run}: para ESCRITURAS (guardar, eliminar). Solo muestra el error; la ventana queda abierta con los
 *    datos cargados y el usuario puede volver a presionar "Guardar" cuando el servidor responda. No se reintenta
 *    solo para no arriesgar un registro duplicado.
 *
 * En ambos casos el error técnico completo se escribe en el log y en pantalla se muestra un mensaje comprensible.
 */
public final class Async {
    private static final Logger LOG = Registro.get(Async.class);

    private Async() {}

    /** Escritura: ante un error, muestra el mensaje y no reintenta. */
    public static <T> void run(Component parent, Callable<T> work, Consumer<T> onSuccess) {
        ejecutar(parent, work, onSuccess, false);
    }

    /** Lectura: ante un error de conexión, ofrece reintentar. */
    public static <T> void cargar(Component parent, Callable<T> work, Consumer<T> onSuccess) {
        ejecutar(parent, work, onSuccess, true);
    }

    private static <T> void ejecutar(Component parent, Callable<T> work, Consumer<T> onSuccess, boolean reintentable) {
        if (parent != null) parent.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return work.call(); }
            @Override protected void done() {
                if (parent != null) parent.setCursor(Cursor.getDefaultCursor());
                T resultado;
                try {
                    resultado = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException e) {
                    mostrarError(e.getCause() != null ? e.getCause() : e);
                    return;
                }
                onSuccess.accept(resultado);
            }

            private void mostrarError(Throwable causa) {
                MensajesError.Tipo tipo = MensajesError.tipo(causa);
                // Errores de datos (ej. DNI repetido) son esperables: van al log como advertencia, sin stack trace.
                if (tipo == MensajesError.Tipo.DATOS) LOG.warning("Operación rechazada por la base: " + causa);
                else LOG.log(Level.SEVERE, "Error en operación de base de datos", causa);

                String msg = MensajesError.mensaje(causa);
                Component ventana = parent != null && parent.isShowing() ? parent : null;
                if (reintentable && tipo == MensajesError.Tipo.CONEXION) {
                    Object[] opciones = {"Reintentar", "Cerrar"};
                    int r = JOptionPane.showOptionDialog(ventana, msg, "Sin conexión con el servidor",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null, opciones, opciones[0]);
                    if (r == 0) ejecutar(parent, work, onSuccess, true);
                } else {
                    String titulo = tipo == MensajesError.Tipo.DATOS ? "No se pudo guardar"
                            : tipo == MensajesError.Tipo.CONEXION ? "Sin conexión con el servidor" : "Error";
                    JOptionPane.showMessageDialog(ventana, msg, titulo,
                            tipo == MensajesError.Tipo.DATOS ? JOptionPane.WARNING_MESSAGE : JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
