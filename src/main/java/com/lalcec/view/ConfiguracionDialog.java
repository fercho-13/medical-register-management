package com.lalcec.view;

import com.lalcec.config.ConfiguracionConexion;
import com.lalcec.config.ConfiguracionConexion.Modo;
import com.lalcec.config.VerificadorConexion;
import com.lalcec.util.Registro;
import com.lalcec.util.Rutas;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.List;
import java.util.logging.Level;

/**
 * Pantalla de "primer arranque" (y de "cambiar conexión" desde el menú): pregunta si esta PC es el SERVIDOR
 * (tiene MySQL) o un CLIENTE (se conecta por la red a la IP del servidor), prueba la conexión y guarda
 * db.properties en la carpeta del usuario.
 */
public class ConfiguracionDialog extends JDialog {
    private final JRadioButton rbServidor = new JRadioButton("SERVIDOR: MySQL está instalado en esta PC (Secretaría)");
    private final JRadioButton rbCliente = new JRadioButton("CLIENTE: se conecta por la red a la PC servidor (Consultorio)");
    private final JTextField txtHost = new JTextField(15);
    private final JTextField txtPuerto = new JTextField(5);
    private final JTextField txtBase = new JTextField(12);
    private final JTextField txtUsuario = new JTextField(12);
    private final JPasswordField txtClave = new JPasswordField(12);
    private final JLabel lblAyudaHost = new JLabel();
    private final JLabel lblEstado = new JLabel(" ");
    private final JButton btnProbar = new JButton("Probar conexión");
    private final JButton btnGuardar = new JButton("Guardar y continuar");
    private boolean guardado;

    public ConfiguracionDialog(Window owner, boolean primerArranque) {
        super(owner, primerArranque ? "LALCEC — Configuración inicial" : "LALCEC — Conexión con el servidor",
                ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        ButtonGroup grupo = new ButtonGroup();
        grupo.add(rbServidor);
        grupo.add(rbCliente);
        rbServidor.addActionListener(e -> actualizarModo());
        rbCliente.addActionListener(e -> actualizarModo());

        JPanel modo = new JPanel(new GridLayout(0, 1));
        modo.setBorder(BorderFactory.createTitledBorder("1. ¿Qué es esta PC?"));
        modo.add(rbServidor);
        modo.add(rbCliente);

        JPanel datos = new JPanel(new GridBagLayout());
        datos.setBorder(BorderFactory.createTitledBorder("2. Datos de conexión"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 4, 3, 4);
        g.anchor = GridBagConstraints.WEST;
        int y = 0;
        y = fila(datos, g, y, "IP del servidor:", txtHost);
        g.gridx = 1; g.gridy = y++; datos.add(lblAyudaHost, g);
        y = fila(datos, g, y, "Puerto:", txtPuerto);
        y = fila(datos, g, y, "Base de datos:", txtBase);
        y = fila(datos, g, y, "Usuario de MySQL:", txtUsuario);
        fila(datos, g, y, "Contraseña:", txtClave);

        JLabel nota = new JLabel("<html><small>La configuración se guarda en " + Rutas.archivoConfig().getAbsolutePath()
                + "<br>(solo en esta PC; nunca en el repositorio).</small></html>");

        JPanel centro = new JPanel(new BorderLayout(6, 6));
        centro.add(modo, BorderLayout.NORTH);
        centro.add(datos, BorderLayout.CENTER);
        centro.add(nota, BorderLayout.SOUTH);

        JButton cancelar = new JButton(primerArranque ? "Salir" : "Cancelar");
        cancelar.addActionListener(e -> dispose());
        btnProbar.addActionListener(e -> probar(false));
        btnGuardar.addActionListener(e -> probar(true));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(btnProbar);
        botones.add(btnGuardar);
        botones.add(cancelar);

        JPanel sur = new JPanel(new BorderLayout());
        sur.add(lblEstado, BorderLayout.CENTER);
        sur.add(botones, BorderLayout.SOUTH);

        JPanel raiz = new JPanel(new BorderLayout(8, 8));
        raiz.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        raiz.add(centro, BorderLayout.CENTER);
        raiz.add(sur, BorderLayout.SOUTH);
        setContentPane(raiz);
        getRootPane().setDefaultButton(btnGuardar);

        cargar(ConfiguracionConexion.cargar());
        pack();
        setLocationRelativeTo(owner);
    }

    public boolean isGuardado() { return guardado; }

    private static int fila(JPanel p, GridBagConstraints g, int y, String etiqueta, JComponent campo) {
        g.gridx = 0; g.gridy = y; p.add(new JLabel(etiqueta), g);
        g.gridx = 1; p.add(campo, g);
        return y + 1;
    }

    private void cargar(ConfiguracionConexion c) {
        (c.getModo() == Modo.CLIENTE ? rbCliente : rbServidor).setSelected(true);
        txtHost.setText(c.getModo() == Modo.CLIENTE ? c.getHost() : "");
        txtPuerto.setText(String.valueOf(c.getPuerto()));
        txtBase.setText(c.getBase());
        txtUsuario.setText(c.getUsuario());
        txtClave.setText(c.getPassword());
        actualizarModo();
    }

    private void actualizarModo() {
        boolean cliente = rbCliente.isSelected();
        txtHost.setEnabled(cliente);
        if (cliente) {
            lblAyudaHost.setText("<html><small>Ej.: 192.168.0.10 (se ve en la PC servidor, en esta pantalla)</small></html>");
        } else {
            List<String> ips = VerificadorConexion.ipsLocales();
            lblAyudaHost.setText("<html><small>Se usa localhost. IP de esta PC para configurar los clientes: <b>"
                    + (ips.isEmpty() ? "(sin red)" : String.join(", ", ips)) + "</b></small></html>");
        }
        pack();
    }

    private ConfiguracionConexion leerFormulario() {
        ConfiguracionConexion c = new ConfiguracionConexion();
        c.setModo(rbCliente.isSelected() ? Modo.CLIENTE : Modo.SERVIDOR);
        c.setHost(txtHost.getText().trim());
        int puerto;
        try {
            puerto = Integer.parseInt(txtPuerto.getText().trim());
            if (puerto < 1 || puerto > 65535) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El puerto debe ser un número (normalmente 3306).");
        }
        c.setPuerto(puerto);
        if (txtBase.getText().trim().isEmpty()) throw new IllegalArgumentException("Escriba el nombre de la base de datos.");
        if (txtUsuario.getText().trim().isEmpty()) throw new IllegalArgumentException("Escriba el usuario de MySQL.");
        c.setBase(txtBase.getText().trim());
        c.setUsuario(txtUsuario.getText().trim());
        c.setPassword(new String(txtClave.getPassword()));
        return c;
    }

    /** Prueba la conexión en segundo plano; si guardar=true y sale bien (o el usuario insiste), escribe el archivo. */
    private void probar(boolean guardar) {
        final ConfiguracionConexion c;
        try {
            c = leerFormulario();
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Revisar datos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        btnProbar.setEnabled(false);
        btnGuardar.setEnabled(false);
        lblEstado.setText("Probando conexión con " + c.hostEfectivo() + ":" + c.getPuerto() + "…");
        new SwingWorker<VerificadorConexion.Resultado, Void>() {
            @Override protected VerificadorConexion.Resultado doInBackground() {
                return VerificadorConexion.probar(c);
            }
            @Override protected void done() {
                btnProbar.setEnabled(true);
                btnGuardar.setEnabled(true);
                VerificadorConexion.Resultado r;
                try {
                    r = get();
                } catch (Exception e) {
                    r = null;
                }
                if (r == null) {
                    lblEstado.setText("No se pudo probar la conexión.");
                    return;
                }
                lblEstado.setText(r.ok ? "✔ " + r.mensaje : "✖ No se pudo conectar (ver mensaje).");
                if (!guardar) {
                    JOptionPane.showMessageDialog(ConfiguracionDialog.this, r.mensaje, "Prueba de conexión",
                            r.ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (!r.ok) {
                    int op = JOptionPane.showConfirmDialog(ConfiguracionDialog.this,
                            r.mensaje + "\n\n¿Guardar la configuración de todos modos?",
                            "La conexión falló", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (op != JOptionPane.YES_OPTION) return;
                }
                guardar(c);
            }
        }.execute();
    }

    private void guardar(ConfiguracionConexion c) {
        try {
            File f = c.guardar();
            Registro.get(ConfiguracionDialog.class).info("Configuración guardada: modo=" + c.getModo()
                    + " servidor=" + c.hostEfectivo() + ":" + c.getPuerto() + " usuario=" + c.getUsuario()
                    + " archivo=" + f.getAbsolutePath());
            guardado = true;
            dispose();
        } catch (Exception e) {
            Registro.get(ConfiguracionDialog.class).log(Level.WARNING, "No se pudo guardar la configuración", e);
            JOptionPane.showMessageDialog(this, "No se pudo guardar la configuración:\n" + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
