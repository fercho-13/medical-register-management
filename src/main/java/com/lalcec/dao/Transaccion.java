package com.lalcec.dao;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Ejecuta varias sentencias como una unidad: o se guardan todas (commit) o ninguna (rollback).
 *
 * Pasos: pide una conexión al pool → desactiva el autocommit → ejecuta el trabajo → commit.
 * Si algo falla: rollback y se relanza el error ORIGINAL (si el rollback también falla, por ejemplo porque se
 * cortó la red, ese segundo error se adjunta como "suppressed" para no tapar la causa real).
 * Al final la conexión vuelve al pool con autocommit activado.
 */
final class Transaccion {
    private Transaccion() {}

    @FunctionalInterface
    interface Trabajo<T> {
        T ejecutar(Connection c) throws SQLException;
    }

    static <T> T ejecutar(Trabajo<T> trabajo) throws SQLException {
        try (Connection c = ConexionDB.getInstance().getConnection()) {
            c.setAutoCommit(false);
            try {
                T resultado = trabajo.ejecutar(c);
                c.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                try {
                    c.rollback();
                } catch (SQLException r) {
                    e.addSuppressed(r);
                }
                throw e;
            } finally {
                try {
                    c.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // conexión rota: el pool la descarta al devolverla
                }
            }
        }
    }
}
