package views.administrar_inventario;

import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import posglagerman.ConexionDB;
import posglagerman.Sesion;

/**
 * R31 (R05): Ventana dedicada para el registro de merma (productos caducados, vencidos o deteriorados).
 * Descuenta automáticamente del stock_actual y registra el ajuste en ajuste_inventario
 * sin alterar ventas ni compras.
 */
public class RegistroMermaDialog extends JDialog {

    private static class ProductoItem {
        final String codigo;
        final String nombre;
        final String unidad;
        final double stockActual;

        ProductoItem(String codigo, String nombre, String unidad, double stockActual) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.unidad = unidad;
            this.stockActual = stockActual;
        }

        @Override
        public String toString() {
            String stockTxt = "Kilogramo".equalsIgnoreCase(unidad)
                ? String.valueOf(stockActual)
                : String.valueOf((int) Math.round(stockActual));
            return codigo + " - " + nombre + " (Stock: " + stockTxt + " " + unidad + ")";
        }
    }

    private final String codigoPreseleccionado;
    private boolean mermaRegistrada = false;

    private JComboBox<ProductoItem> cmbProducto;
    private JLabel lblStockDisponible;
    private JLabel lblStockResultante;
    private JLabel lblFechaActual;
    private JTextField txtCantidadMerma;
    private JComboBox<String> cmbMotivo;
    private JTextField txtDetalleMotivo;

    public RegistroMermaDialog(Window parent, String codigoPreseleccionado) {
        super(parent, "Registro de Merma - Productos Perecibles", ModalityType.APPLICATION_MODAL);
        this.codigoPreseleccionado = codigoPreseleccionado;
        construirInterfaz();
        cargarProductos();
        actualizarVistaStock();
    }

    private void construirInterfaz() {
        setSize(580, 440);
        setMinimumSize(new Dimension(540, 410));
        setLocationRelativeTo(getParent());
        setResizable(false);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(250, 250, 250));

        // 1. Cabecera
        JPanel panelNorte = new JPanel(new BorderLayout(4, 4));
        panelNorte.setBackground(new Color(230, 235, 240));
        panelNorte.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel lblTitulo = new JLabel("Registro de Merma (Caducidad / Deterioro)");
        lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTitulo.setForeground(new Color(22, 54, 92));

        JLabel lblSubtitulo = new JLabel("Descuenta pérdidas del stock actual y las registra en el historial sin afectar reportes de ventas.");
        lblSubtitulo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSubtitulo.setForeground(new Color(80, 80, 80));

        panelNorte.add(lblTitulo, BorderLayout.NORTH);
        panelNorte.add(lblSubtitulo, BorderLayout.SOUTH);
        add(panelNorte, BorderLayout.NORTH);

        // 2. Formulario Central
        JPanel panelCentro = new JPanel(new GridBagLayout());
        panelCentro.setBackground(Color.WHITE);
        panelCentro.setBorder(BorderFactory.createCompoundBorder(
            new EmptyBorder(5, 15, 5, 15),
            BorderFactory.createCompoundBorder(
                new LineBorder(new Color(168, 197, 227), 1, true),
                new EmptyBorder(14, 16, 14, 16)
            )
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // Fila 0: Fecha de registro
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.0;
        JLabel lblF = new JLabel("Fecha de registro:");
        lblF.setFont(new Font("SansSerif", Font.BOLD, 13));
        panelCentro.add(lblF, gbc);

        lblFechaActual = new JLabel(new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date()));
        lblFechaActual.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblFechaActual.setForeground(new Color(70, 70, 70));
        gbc.gridx = 1; gbc.weightx = 1.0;
        panelCentro.add(lblFechaActual, gbc);

        // Fila 1: Producto
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        JLabel lblProd = new JLabel("Producto:");
        lblProd.setFont(new Font("SansSerif", Font.BOLD, 13));
        panelCentro.add(lblProd, gbc);

        cmbProducto = new JComboBox<>();
        cmbProducto.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cmbProducto.addActionListener(e -> actualizarVistaStock());
        gbc.gridx = 1; gbc.weightx = 1.0;
        panelCentro.add(cmbProducto, gbc);

        // Fila 2: Stock disponible
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.0;
        JLabel lblDispTit = new JLabel("Stock disponible:");
        lblDispTit.setFont(new Font("SansSerif", Font.BOLD, 13));
        panelCentro.add(lblDispTit, gbc);

        lblStockDisponible = new JLabel("-");
        lblStockDisponible.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblStockDisponible.setForeground(new Color(22, 54, 92));
        gbc.gridx = 1; gbc.weightx = 1.0;
        panelCentro.add(lblStockDisponible, gbc);

        // Fila 3: Cantidad a descontar
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.0;
        JLabel lblCant = new JLabel("Cantidad de merma:");
        lblCant.setFont(new Font("SansSerif", Font.BOLD, 13));
        panelCentro.add(lblCant, gbc);

        txtCantidadMerma = new JTextField();
        txtCantidadMerma.setFont(new Font("SansSerif", Font.BOLD, 14));
        txtCantidadMerma.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (!Character.isDigit(c) && c != '.' && c != ',') {
                    e.consume();
                }
            }
            @Override
            public void keyReleased(KeyEvent e) {
                actualizarVistaStock();
            }
        });
        gbc.gridx = 1; gbc.weightx = 1.0;
        panelCentro.add(txtCantidadMerma, gbc);

        // Fila 4: Stock resultante (preview)
        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0.0;
        JLabel lblResTit = new JLabel("Stock tras merma:");
        lblResTit.setFont(new Font("SansSerif", Font.BOLD, 13));
        panelCentro.add(lblResTit, gbc);

        lblStockResultante = new JLabel("-");
        lblStockResultante.setFont(new Font("SansSerif", Font.BOLD, 13));
        gbc.gridx = 1; gbc.weightx = 1.0;
        panelCentro.add(lblStockResultante, gbc);

        // Fila 5: Motivo predefinido
        gbc.gridx = 0; gbc.gridy = 5; gbc.weightx = 0.0;
        JLabel lblMot = new JLabel("Motivo de merma:");
        lblMot.setFont(new Font("SansSerif", Font.BOLD, 13));
        panelCentro.add(lblMot, gbc);

        cmbMotivo = new JComboBox<>(new String[]{
            "Producto caducado / vencido",
            "Deterioro o descomposición (perecible)",
            "Producto golpeado o dañado",
            "Plaga o contaminación",
            "Otro motivo"
        });
        cmbMotivo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        gbc.gridx = 1; gbc.weightx = 1.0;
        panelCentro.add(cmbMotivo, gbc);

        // Fila 6: Observación / Detalle adicional
        gbc.gridx = 0; gbc.gridy = 6; gbc.weightx = 0.0;
        JLabel lblDet = new JLabel("Detalle adicional:");
        lblDet.setFont(new Font("SansSerif", Font.BOLD, 13));
        panelCentro.add(lblDet, gbc);

        txtDetalleMotivo = new JTextField();
        txtDetalleMotivo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtDetalleMotivo.setToolTipText("Opcional (obligatorio si seleccionas 'Otro motivo')");
        gbc.gridx = 1; gbc.weightx = 1.0;
        panelCentro.add(txtDetalleMotivo, gbc);

        add(panelCentro, BorderLayout.CENTER);

        // 3. Pie de página con botones
        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        panelSur.setBackground(new Color(230, 235, 240));

        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnCancelar.setBackground(new Color(244, 168, 168));
        btnCancelar.setPreferredSize(new Dimension(130, 38));
        btnCancelar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCancelar.addActionListener(e -> dispose());

        JButton btnRegistrar = new JButton("Registrar Merma y Descontar Stock");
        btnRegistrar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnRegistrar.setBackground(new Color(220, 120, 30));
        btnRegistrar.setForeground(Color.WHITE);
        btnRegistrar.setPreferredSize(new Dimension(280, 38));
        btnRegistrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRegistrar.addActionListener(e -> registrarMerma());

        panelSur.add(btnCancelar);
        panelSur.add(btnRegistrar);
        add(panelSur, BorderLayout.SOUTH);
    }

    private void cargarProductos() {
        cmbProducto.removeAllItems();
        String sql = "SELECT cod_producto, nombre_producto, unidad_medida, stock_actual " +
                     "FROM Producto ORDER BY nombre_producto";
        int indiceSeleccion = -1;
        int idx = 0;

        try (Connection con = ConexionDB.getConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String cod = rs.getString("cod_producto");
                String nom = rs.getString("nombre_producto");
                String uni = rs.getString("unidad_medida");
                double stock = rs.getDouble("stock_actual");

                cmbProducto.addItem(new ProductoItem(cod, nom, uni, stock));
                if (codigoPreseleccionado != null && codigoPreseleccionado.equalsIgnoreCase(cod)) {
                    indiceSeleccion = idx;
                }
                idx++;
            }
            if (indiceSeleccion != -1) {
                cmbProducto.setSelectedIndex(indiceSeleccion);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar productos: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarVistaStock() {
        ProductoItem item = (ProductoItem) cmbProducto.getSelectedItem();
        if (item == null) {
            lblStockDisponible.setText("Sin productos registrados");
            lblStockResultante.setText("-");
            return;
        }

        boolean esKg = "Kilogramo".equalsIgnoreCase(item.unidad);
        lblStockDisponible.setText(formatearCantidad(item.stockActual, esKg) + " " + item.unidad);

        String cantStr = txtCantidadMerma.getText().trim().replace(',', '.');
        if (cantStr.isEmpty()) {
            lblStockResultante.setText(formatearCantidad(item.stockActual, esKg) + " " + item.unidad);
            lblStockResultante.setForeground(new Color(80, 80, 80));
            return;
        }

        try {
            double merma = Double.parseDouble(cantStr);
            double restante = item.stockActual - merma;
            if (merma <= 0) {
                lblStockResultante.setText("La cantidad debe ser mayor a 0");
                lblStockResultante.setForeground(Color.RED);
            } else if (restante < -1e-9) {
                lblStockResultante.setText("Excede el stock actual (máx: " + formatearCantidad(item.stockActual, esKg) + " " + item.unidad + ")");
                lblStockResultante.setForeground(Color.RED);
            } else {
                if (Math.abs(restante) < 1e-9) restante = 0.0;
                lblStockResultante.setText(formatearCantidad(restante, esKg) + " " + item.unidad);
                lblStockResultante.setForeground(new Color(34, 139, 34));
            }
        } catch (NumberFormatException ex) {
            lblStockResultante.setText("Cantidad numérica inválida");
            lblStockResultante.setForeground(Color.RED);
        }
    }

    private String formatearCantidad(double valor, boolean esKg) {
        if (esKg) {
            return String.format(java.util.Locale.US, "%.2f", valor).replaceAll("\\.?0+$", "");
        }
        return String.valueOf((int) Math.round(valor));
    }

    private void registrarMerma() {
        ProductoItem item = (ProductoItem) cmbProducto.getSelectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "Debes seleccionar un producto.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String cantStr = txtCantidadMerma.getText().trim().replace(',', '.');
        if (cantStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingresa la cantidad de merma a descontar.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            txtCantidadMerma.requestFocusInWindow();
            return;
        }

        double cantidadMerma;
        try {
            cantidadMerma = Double.parseDouble(cantStr);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "La cantidad debe ser un número válido.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (cantidadMerma <= 0) {
            JOptionPane.showMessageDialog(this, "La cantidad de merma debe ser mayor a 0.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean esKg = "Kilogramo".equalsIgnoreCase(item.unidad);
        if (!esKg) {
            if (Math.abs(cantidadMerma - Math.round(cantidadMerma)) > 1e-9) {
                JOptionPane.showMessageDialog(
                    this,
                    "Solo los productos en 'Kilogramo' admiten decimales.\nEl producto '" + item.nombre + "' está en " + item.unidad + ".",
                    "Cantidad inválida",
                    JOptionPane.WARNING_MESSAGE
                );
                return;
            }
            cantidadMerma = Math.round(cantidadMerma);
        }

        String tipoMotivo = String.valueOf(cmbMotivo.getSelectedItem());
        String detalle = txtDetalleMotivo.getText().trim();
        if ("Otro motivo".equalsIgnoreCase(tipoMotivo) && detalle.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Especifica el detalle del motivo de la merma.", "Motivo requerido", JOptionPane.WARNING_MESSAGE);
            txtDetalleMotivo.requestFocusInWindow();
            return;
        }

        StringBuilder motivoFinal = new StringBuilder("MERMA - ").append(tipoMotivo);
        if (!detalle.isEmpty()) {
            motivoFinal.append(": ").append(detalle);
        }
        if (Sesion.username != null && !Sesion.username.trim().isEmpty()) {
            motivoFinal.append(" [Resp: ").append(Sesion.username).append("]");
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "¿Confirmas registrar la merma de " + formatearCantidad(cantidadMerma, esKg) + " " + item.unidad +
            " de '" + item.nombre + "'?\nMotivo: " + motivoFinal,
            "Confirmar Registro de Merma",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try (Connection con = ConexionDB.getConexion()) {
            con.setAutoCommit(false);
            try {
                // 1. Verificar stock real en SQLite dentro de la transacción
                double stockBD;
                try (PreparedStatement psCheck = con.prepareStatement("SELECT stock_actual FROM Producto WHERE cod_producto = ?")) {
                    psCheck.setString(1, item.codigo);
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            JOptionPane.showMessageDialog(this, "Producto no encontrado en la base de datos.", "Error", JOptionPane.ERROR_MESSAGE);
                            return;
                        }
                        stockBD = rs.getDouble("stock_actual");
                    }
                }

                if (cantidadMerma > stockBD + 1e-9) {
                    con.rollback();
                    JOptionPane.showMessageDialog(
                        this,
                        "Stock insuficiente para descontar la merma.\nStock actual en BD: " + formatearCantidad(stockBD, esKg) + " " + item.unidad,
                        "Stock insuficiente",
                        JOptionPane.WARNING_MESSAGE
                    );
                    return;
                }

                // 2. Descontar stock_actual (sin tocar tablas venta ni compra)
                double nuevoStock = Math.max(0.0, stockBD - cantidadMerma);
                try (PreparedStatement psUpd = con.prepareStatement("UPDATE Producto SET stock_actual = ? WHERE cod_producto = ?")) {
                    psUpd.setDouble(1, nuevoStock);
                    psUpd.setString(2, item.codigo);
                    psUpd.executeUpdate();
                }

                // 3. Registrar en historial de stock (ajuste_inventario con cantidad negativa)
                try (PreparedStatement psHist = con.prepareStatement(
                        "INSERT INTO ajuste_inventario (cod_producto, cantidad_ajustada, fecha_ajuste, motivo_ajuste) " +
                        "VALUES (?, ?, datetime('now','localtime'), ?)")) {
                    psHist.setString(1, item.codigo);
                    psHist.setDouble(2, -cantidadMerma);
                    psHist.setString(3, motivoFinal.toString());
                    psHist.executeUpdate();
                }

                con.commit();
                mermaRegistrada = true;
                JOptionPane.showMessageDialog(
                    this,
                    "Merma registrada correctamente.\n" +
                    "Producto: " + item.nombre + "\n" +
                    "Descontado: -" + formatearCantidad(cantidadMerma, esKg) + " " + item.unidad + "\n" +
                    "Nuevo stock actual: " + formatearCantidad(nuevoStock, esKg) + " " + item.unidad,
                    "Merma Registrada",
                    JOptionPane.INFORMATION_MESSAGE
                );
                dispose();
            } catch (SQLException exInner) {
                try { con.rollback(); } catch (SQLException ignore) {}
                throw exInner;
            } finally {
                try { con.setAutoCommit(true); } catch (SQLException ignore) {}
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al registrar la merma: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isMermaRegistrada() {
        return mermaRegistrada;
    }
}
