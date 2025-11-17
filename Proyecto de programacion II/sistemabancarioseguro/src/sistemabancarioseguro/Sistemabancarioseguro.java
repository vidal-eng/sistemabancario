package sistemabancarioseguro;

import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.swing.*;

/**
 * Sistema Bancario Seguro con Detección de Fraude
 * Clase lista para conectar a MySQL con usuario/contraseña.
 *
 * Nota: Añade el connector MySQL (mysql-connector-java) a las libraries del proyecto.
 */
public class Sistemabancarioseguro extends JFrame {

    private Connection con;

    // ------------------ COMPONENTES DE INTERFAZ -------------------
    private JTextField txtCuenta = new JTextField();
    private JTextField txtTitular = new JTextField();
    private JTextField txtMonto = new JTextField();
    private JTextArea txtLog = new JTextArea();

    private JButton btnCrear = new JButton("Crear Cuenta");
    private JButton btnDepositar = new JButton("Depositar");
    private JButton btnRetirar = new JButton("Retirar");
    private JButton btnTransferir = new JButton("Transferir");
    private JButton btnVerAlertas = new JButton("Ver Alertas");

    // ------------------ CONSTRUCTOR -------------------
    public Sistemabancarioseguro() {
        setTitle("🏦 Sistema Bancario Seguro con Detección de Fraude");
        setSize(750, 550);
        setLayout(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // Centrar ventana

        inicializarInterfaz();
        conectar();        // conecta y crea tablas si es necesario
        crearEventos();
    }

    // ------------------ CONFIGURAR INTERFAZ -------------------
    private void inicializarInterfaz() {
        JLabel lbl1 = new JLabel("Número de cuenta:");
        JLabel lbl2 = new JLabel("Titular:");
        JLabel lbl3 = new JLabel("Monto:");

        lbl1.setBounds(30, 30, 150, 25);
        lbl2.setBounds(30, 70, 150, 25);
        lbl3.setBounds(30, 110, 150, 25);

        txtCuenta.setBounds(180, 30, 180, 25);
        txtTitular.setBounds(180, 70, 180, 25);
        txtMonto.setBounds(180, 110, 180, 25);

        btnCrear.setBounds(420, 30, 200, 25);
        btnDepositar.setBounds(420, 70, 200, 25);
        btnRetirar.setBounds(420, 110, 200, 25);
        btnTransferir.setBounds(420, 150, 200, 25);
        btnVerAlertas.setBounds(420, 190, 200, 25);

        JScrollPane scroll = new JScrollPane(txtLog);
        scroll.setBounds(30, 250, 660, 240);
        txtLog.setEditable(false);

        add(lbl1); add(lbl2); add(lbl3);
        add(txtCuenta); add(txtTitular); add(txtMonto);
        add(btnCrear); add(btnDepositar); add(btnRetirar);
        add(btnTransferir); add(btnVerAlertas);
        add(scroll);
    }

    // ------------------ CONEXIÓN A BASE DE DATOS -------------------
    private void conectar() {
        // Cambia usuario/contraseña si hace falta
        final String DB_URL = "jdbc:mysql://localhost:3306/banco_fraude?serverTimezone=UTC";
        final String DB_USER = "Vidal";      // <-- usuario MySQL creado
        final String DB_PASS = "1234";      // <-- contraseña

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
            log("✅ Conectado a la base de datos MySQL como usuario '" + DB_USER + "'.");

            // Crear tablas si no existen (inicialización automática)
            initDatabase();

        } catch (ClassNotFoundException e) {
            log("❌ No se encontró el driver MySQL: " + e.getMessage());
        } catch (SQLException e) {
            log("❌ Error al conectar a MySQL: " + e.getMessage());
        }
    }

    // Crea las tablas si no existen
    private void initDatabase() {
        String sqlCuentas = "CREATE TABLE IF NOT EXISTS cuentas ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "numero_cuenta VARCHAR(20) UNIQUE NOT NULL, "
                + "titular VARCHAR(100), "
                + "saldo DOUBLE DEFAULT 0, "
                + "bloqueada BOOLEAN DEFAULT FALSE"
                + ");";

        String sqlTrans = "CREATE TABLE IF NOT EXISTS transacciones ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "numero_cuenta VARCHAR(20), "
                + "tipo VARCHAR(50), "
                + "monto DOUBLE, "
                + "fecha DATETIME DEFAULT CURRENT_TIMESTAMP, "
                + "FOREIGN KEY (numero_cuenta) REFERENCES cuentas(numero_cuenta) "
                + ");";

        String sqlAlertas = "CREATE TABLE IF NOT EXISTS alertas ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "numero_cuenta VARCHAR(20), "
                + "descripcion VARCHAR(255), "
                + "fecha DATETIME DEFAULT CURRENT_TIMESTAMP"
                + ");";

        try (Statement st = con.createStatement()) {
            st.execute(sqlCuentas);
            st.execute(sqlTrans);
            st.execute(sqlAlertas);
            log("✅ Tablas verificadas/creadas (cuentas, transacciones, alertas).");
        } catch (SQLException e) {
            log("❌ Error al inicializar tablas: " + e.getMessage());
        }
    }

    // ------------------ EVENTOS -------------------
    private void crearEventos() {
        btnCrear.addActionListener(e -> crearCuenta());
        btnDepositar.addActionListener(e -> depositar());
        btnRetirar.addActionListener(e -> retirar());
        btnTransferir.addActionListener(e -> transferir());
        btnVerAlertas.addActionListener(e -> verAlertas());
    }

    // ------------------ FUNCIONES PRINCIPALES -------------------
    private void crearCuenta() {
        String cuenta = txtCuenta.getText().trim();
        String titular = txtTitular.getText().trim();

        if (cuenta.isEmpty() || titular.isEmpty()) {
            log("⚠️ Ingresa número de cuenta y titular.");
            return;
        }

        String sql = "INSERT INTO cuentas(numero_cuenta, titular, saldo) VALUES (?, ?, 0)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cuenta);
            ps.setString(2, titular);
            ps.executeUpdate();
            log("✅ Cuenta creada correctamente: " + cuenta);
        } catch (SQLException e) {
            log("❌ Error al crear cuenta: " + e.getMessage());
        }
    }

    private void depositar() {
        String cuenta = txtCuenta.getText().trim();
        if (!validarCamposMonto(cuenta)) return;

        double monto = Double.parseDouble(txtMonto.getText());
        try {
            if (estaBloqueada(cuenta)) {
                log("⚠️ Cuenta bloqueada por fraude. No se puede depositar.");
                return;
            }

            String sql = "UPDATE cuentas SET saldo = saldo + ? WHERE numero_cuenta=?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setDouble(1, monto);
                ps.setString(2, cuenta);
                int n = ps.executeUpdate();
                if (n > 0) {
                    registrarTransaccion(cuenta, "Depósito", monto);
                    detectarFraude(cuenta, monto);
                } else {
                    log("⚠️ No se encontró la cuenta.");
                }
            }

        } catch (Exception e) {
            log("❌ Error al depositar: " + e.getMessage());
        }
    }

    private void retirar() {
        String cuenta = txtCuenta.getText().trim();
        if (!validarCamposMonto(cuenta)) return;

        double monto = Double.parseDouble(txtMonto.getText());
        try {
            if (estaBloqueada(cuenta)) {
                log("⚠️ Cuenta bloqueada por fraude. No se puede retirar.");
                return;
            }

            String sel = "SELECT saldo FROM cuentas WHERE numero_cuenta=?";
            try (PreparedStatement ps = con.prepareStatement(sel)) {
                ps.setString(1, cuenta);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        double saldo = rs.getDouble(1);
                        if (saldo < monto) {
                            log("❌ Saldo insuficiente.");
                            return;
                        }
                    } else {
                        log("⚠️ No existe la cuenta.");
                        return;
                    }
                }
            }

            String upd = "UPDATE cuentas SET saldo = saldo - ? WHERE numero_cuenta=?";
            try (PreparedStatement ps = con.prepareStatement(upd)) {
                ps.setDouble(1, monto);
                ps.setString(2, cuenta);
                ps.executeUpdate();
            }

            registrarTransaccion(cuenta, "Retiro", monto);
            detectarFraude(cuenta, monto);

        } catch (Exception e) {
            log("❌ Error al retirar: " + e.getMessage());
        }
    }

    private void transferir() {
        String cuentaOrigen = txtCuenta.getText().trim();
        if (!validarCamposMonto(cuentaOrigen)) return;

        String cuentaDestino = JOptionPane.showInputDialog(this, "Ingrese cuenta destino:");
        if (cuentaDestino == null || cuentaDestino.trim().isEmpty()) {
            log("⚠️ Cuenta destino vacía.");
            return;
        }

        double monto = Double.parseDouble(txtMonto.getText());
        try {
            if (estaBloqueada(cuentaOrigen)) {
                log("⚠️ Cuenta bloqueada. No se puede transferir.");
                return;
            }

            // Validar que la cuenta destino exista
            String chk = "SELECT 1 FROM cuentas WHERE numero_cuenta=?";
            try (PreparedStatement ps = con.prepareStatement(chk)) {
                ps.setString(1, cuentaDestino);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        registrarAlerta(cuentaOrigen, "Transferencia a cuenta inexistente.");
                        bloquearCuenta(cuentaOrigen);
                        log("🚨 FRAUDE: Transferencia a cuenta inexistente. Cuenta bloqueada.");
                        return;
                    }
                }
            }

            // Ejecutar transferencia dentro de transacción
            try {
                con.setAutoCommit(false);

                String s1 = "UPDATE cuentas SET saldo = saldo - ? WHERE numero_cuenta=?";
                try (PreparedStatement ps1 = con.prepareStatement(s1)) {
                    ps1.setDouble(1, monto);
                    ps1.setString(2, cuentaOrigen);
                    ps1.executeUpdate();
                }

                String s2 = "UPDATE cuentas SET saldo = saldo + ? WHERE numero_cuenta=?";
                try (PreparedStatement ps2 = con.prepareStatement(s2)) {
                    ps2.setDouble(1, monto);
                    ps2.setString(2, cuentaDestino);
                    ps2.executeUpdate();
                }

                registrarTransaccion(cuentaOrigen, "Transferencia", monto);
                detectarFraude(cuentaOrigen, monto);

                con.commit();
                log("✅ Transferencia realizada correctamente.");
            } catch (SQLException ex) {
                con.rollback();
                log("❌ Error en transferencia, rollback: " + ex.getMessage());
            } finally {
                con.setAutoCommit(true);
            }

        } catch (Exception e) {
            log("❌ Error al transferir: " + e.getMessage());
        }
    }

    private void verAlertas() {
        String sql = "SELECT * FROM alertas ORDER BY fecha DESC";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            log("\n===== 🧩 ALERTAS DE FRAUDE =====");
            while (rs.next()) {
                log(rs.getString("fecha") + " | " +
                    rs.getString("numero_cuenta") + " | " +
                    rs.getString("descripcion"));
            }
        } catch (SQLException e) {
            log("❌ Error al ver alertas: " + e.getMessage());
        }
    }

    // ------------------ DETECCIÓN DE FRAUDE -------------------
    private void detectarFraude(String cuenta, double monto) {
        try {
            // Regla 1: monto alto
            if (monto > 10000) {
                registrarAlerta(cuenta, "Monto inusual detectado: " + monto);
                bloquearCuenta(cuenta);
                log("🚨 FRAUDE DETECTADO: Monto alto (" + monto + ")");
                return;
            }

            // Regla 2: demasiadas transacciones en poco tiempo (más de 5 en 1 minuto)
            String sqlCount = "SELECT COUNT(*) FROM transacciones WHERE numero_cuenta=? AND fecha > NOW() - INTERVAL 1 MINUTE";
            try (PreparedStatement ps = con.prepareStatement(sqlCount)) {
                ps.setString(1, cuenta);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 5) {
                        registrarAlerta(cuenta, "Demasiadas transacciones en corto tiempo.");
                        bloquearCuenta(cuenta);
                        log("🚨 FRAUDE DETECTADO: Actividad sospechosa.");
                        return;
                    }
                }
            }

            // Regla 3: saldo negativo
            String sel = "SELECT saldo FROM cuentas WHERE numero_cuenta=?";
            try (PreparedStatement ps = con.prepareStatement(sel)) {
                ps.setString(1, cuenta);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getDouble(1) < 0) {
                        registrarAlerta(cuenta, "Saldo negativo detectado.");
                        bloquearCuenta(cuenta);
                        log("🚨 FRAUDE DETECTADO: Saldo negativo.");
                    }
                }
            }

        } catch (SQLException e) {
            log("❌ Error en detección de fraude: " + e.getMessage());
        }
    }

    // ------------------ FUNCIONES AUXILIARES -------------------
    private void registrarTransaccion(String cuenta, String tipo, double monto) {
        String sql = "INSERT INTO transacciones(numero_cuenta, tipo, monto) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cuenta);
            ps.setString(2, tipo);
            ps.setDouble(3, monto);
            ps.executeUpdate();
            log("💰 Transacción registrada: " + tipo + " de $" + monto);
        } catch (SQLException e) {
            log("❌ Error al registrar transacción: " + e.getMessage());
        }
    }

    private void registrarAlerta(String cuenta, String descripcion) {
        String sql = "INSERT INTO alertas(numero_cuenta, descripcion) VALUES (?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cuenta);
            ps.setString(2, descripcion);
            ps.executeUpdate();
        } catch (SQLException e) {
            log("❌ Error al registrar alerta: " + e.getMessage());
        }
    }

    private void bloquearCuenta(String cuenta) {
        String sql = "UPDATE cuentas SET bloqueada=1 WHERE numero_cuenta=?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cuenta);
            ps.executeUpdate();
            log("🔒 Cuenta bloqueada: " + cuenta);
        } catch (SQLException e) {
            log("❌ Error al bloquear cuenta: " + e.getMessage());
        }
    }

    private boolean estaBloqueada(String cuenta) {
        String sql = "SELECT bloqueada FROM cuentas WHERE numero_cuenta=?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cuenta);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            log("❌ Error al comprobar bloqueo: " + e.getMessage());
        }
        return false;
    }

    private boolean validarCamposMonto(String cuenta) {
        if (cuenta.isEmpty()) {
            log("⚠️ Ingresa un número de cuenta.");
            return false;
        }
        if (txtMonto.getText().isEmpty()) {
            log("⚠️ Ingresa un monto válido.");
            return false;
        }
        try {
            Double.parseDouble(txtMonto.getText());
        } catch (NumberFormatException e) {
            log("⚠️ El monto debe ser numérico.");
            return false;
        }
        return true;
    }

    // ------------------ LOG -------------------
    private void log(String texto) {
        String hora = new SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
        txtLog.append("[" + hora + "] " + texto + "\n");
    }

    // ------------------ MAIN -------------------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Sistemabancarioseguro().setVisible(true));
    }
}
