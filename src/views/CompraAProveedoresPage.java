package views;
import Utils.PrefijoPaisUtil;
import posglagerman.ConexionDB;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author seba
 */
public class CompraAProveedoresPage extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(CompraAProveedoresPage.class.getName());
    private JComboBox<String> cmbPrefijoCompra;
    private JTextField txtTelefonoCompra;
    private JCheckBox chkIncluirTelVoucherCompra;
    
    // R29: Procesar código recibido desde escáner Bluetooth HID / USB acumulando +1 automáticamente
    private void procesarCodigoEscaneado(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return;
        }
        String cod = codigo.trim().toUpperCase();
        String nombreProducto = null;
        String unidadMedida = null;

        try (Connection conex = ConexionDB.getConexion();
             PreparedStatement ps = conex.prepareStatement(
                 "SELECT nombre_producto, unidad_medida FROM Producto WHERE UPPER(cod_producto) = ?")) {
            ps.setString(1, cod);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    nombreProducto = rs.getString("nombre_producto");
                    unidadMedida = rs.getString("unidad_medida");
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al buscar producto: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            txtProductoProveedor.requestFocusInWindow();
            return;
        }

        if (nombreProducto == null) {
            JOptionPane.showMessageDialog(this, "Producto no encontrado para código: " + cod);
            txtProductoProveedor.setText("");
            txtCantProveedor.setText("");
            txtProductoProveedor.requestFocusInWindow();
            return;
        }

        // 1) Si el producto YA está en la tabla de compra, acumular +1 automáticamente manteniendo su precio de compra
        DefaultTableModel model = (DefaultTableModel) tblCompra.getModel();
        boolean esKg = "Kilogramo".equalsIgnoreCase(unidadMedida);
        for (int i = 0; i < model.getRowCount(); i++) {
            String nombreFila = model.getValueAt(i, 0).toString();
            if (nombreFila.equals(nombreProducto)) {
                double cantFila = Double.parseDouble(model.getValueAt(i, 1).toString());
                int precioFila = Integer.parseInt(model.getValueAt(i, 2).toString());
                double nuevaCantidad = cantFila + 1.0;
                double nuevoSubtotal = nuevaCantidad * precioFila;
                Object cantidadTabla = esKg ? nuevaCantidad : (int) Math.round(nuevaCantidad);

                model.setValueAt(cantidadTabla, i, 1);
                model.setValueAt(nuevoSubtotal, i, 3);
                tblCompra.setRowSelectionInterval(i, i);

                recalcularTotalCompra();
                txtProductoProveedor.setText("");
                txtCantProveedor.setText("");
                txtPrecioCompra.setText("");
                txtProductoProveedor.requestFocusInWindow();
                return;
            }
        }

        // 2) Producto nuevo en esta compra: fijar cantidad 1 por defecto
        txtProductoProveedor.setText(cod);
        if (txtCantProveedor.getText().trim().isEmpty()) {
            txtCantProveedor.setText("1");
        }

        // Si ya hay precio válido ingresado, agregar de inmediato; si no, enfocar el precio de costo
        String precioStr = txtPrecioCompra.getText().trim();
        if (!precioStr.isEmpty()) {
            try {
                if (Integer.parseInt(precioStr) > 0) {
                    cmdAgregarProductoCompra.doClick();
                    txtProductoProveedor.requestFocusInWindow();
                    return;
                }
            } catch (NumberFormatException ignored) {}
        }
        txtPrecioCompra.requestFocusInWindow();
    }

    private void recalcularTotalCompra() {
        DefaultTableModel model = (DefaultTableModel) tblCompra.getModel();
        double total = 0.0;
        for (int i = 0; i < model.getRowCount(); i++) {
            Object valor = model.getValueAt(i, 3); // columna 3 = Subtotal
            if (valor != null) {
                total += Double.parseDouble(valor.toString());
            }
        }
        long totalRedondeado = Math.round(total);
        txtTotal.setText(String.valueOf(totalRedondeado));
    }

    private void mostrarGuiaEscanerBluetooth() {
        JOptionPane.showMessageDialog(
            this,
            "Cómo usar tu celular como escáner gratis e ilimitado (Bluetooth HID):\n\n" +
            "1. Instala en Android 'HID Barcode Scanner' (open-source en F-Droid o GitHub: Fabi019/hid-barcode-scanner).\n" +
            "2. Empareja tu celular con Windows por Bluetooth (actúa como teclado físico sin instalar nada en la PC).\n" +
            "3. Deja el cursor en 'Búsqueda de producto' y escanea el código de barras:\n" +
            "   - Primera vez: ingresa el precio de compra y presiona Enter.\n" +
            "   - Escaneos repetidos del mismo producto: acumulan +1 automáticamente.\n\n" +
            "También es 100% compatible con pistolas láser USB físicas.",
            "Guía de Escáner Bluetooth HID / USB",
            JOptionPane.INFORMATION_MESSAGE
        );
        txtProductoProveedor.requestFocusInWindow();
    }

    private void cargarProveedores() {
        cmbProveedor.removeAllItems();
        String sql = "SELECT nombre_proveedor FROM Proveedor";

        Connection conex;
        try {
            conex = ConexionDB.getConexion();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error al conectar con la base de datos: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (conex == null) {
            JOptionPane.showMessageDialog(this,
                    "Error al conectar con la base de datos.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        try (Connection c = conex;
             Statement stm = c.createStatement();
             ResultSet rs = stm.executeQuery(sql)) {

            while (rs.next()) {
                cmbProveedor.addItem(rs.getString("nombre_proveedor"));
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Error al cargar proveedores: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }


    private void cargarTelefonoProveedorSeleccionado() {
        if (cmbPrefijoCompra == null || txtTelefonoCompra == null) return;
        Object sel = cmbProveedor.getSelectedItem();
        if (sel == null) {
            txtTelefonoCompra.setText("");
            return;
        }
        String sql = "SELECT IFNULL(contacto_proveedor, '') AS contacto FROM Proveedor WHERE nombre_proveedor = ?";
        try (Connection c = ConexionDB.getConexion();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sel.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String contacto = rs.getString("contacto");
                    txtTelefonoCompra.setText(PrefijoPaisUtil.separarPrefijoYNumero(contacto, cmbPrefijoCompra));
                }
            }
        } catch (SQLException ignored) {}
    }

    private void generarVoucherCompra(String nombreProveedor, String rutProveedor, long totalCompra, String telefonoCompleto, boolean incluirTelEnVoucher) {
        DefaultTableModel modelo = (DefaultTableModel) tblCompra.getModel();

        StringBuilder voucher = new StringBuilder();
        voucher.append("========================================\n");
        voucher.append("     VERDULERÍA GLAGERMAN - COMPRA      \n");
        voucher.append("========================================\n");
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        voucher.append("Fecha:      ").append(sdf.format(new Date())).append("\n");
        String resp = posglagerman.Sesion.username != null ? posglagerman.Sesion.username.toUpperCase() : "SISTEMA";
        voucher.append("Responsable:").append(" ").append(resp).append("\n");
        voucher.append("Proveedor:  ").append(nombreProveedor).append("\n");
        voucher.append("RUT:        ").append(rutProveedor).append("\n");
        if (incluirTelEnVoucher && telefonoCompleto != null && !"-".equals(telefonoCompleto)) {
            voucher.append("Teléfono:   ").append(telefonoCompleto).append("\n");
        }
        voucher.append("----------------------------------------\n");
        voucher.append(String.format("%-15s %-10s %-10s\n", "Producto", "Cant.", "Subtotal"));
        voucher.append("----------------------------------------\n");
        for (int i = 0; i < modelo.getRowCount(); i++) {
            String prod = modelo.getValueAt(i, 0).toString();
            String cant = modelo.getValueAt(i, 1).toString();
            String sub = "S/" + modelo.getValueAt(i, 3).toString();
            if (prod.length() > 14) prod = prod.substring(0, 14);
            voucher.append(String.format("%-15s %-10s %-10s\n", prod, cant, sub));
        }
        voucher.append("----------------------------------------\n");
        voucher.append(String.format("%-26s S/ %d\n", "TOTAL COMPRA:", totalCompra));
        voucher.append("========================================\n");

        int opc = JOptionPane.showConfirmDialog(
            this,
            "Compra registrada satisfactoriamente.\nTotal: S/ " + totalCompra +
            (!"-".equals(telefonoCompleto) ? "\nTeléfono registrado: " + telefonoCompleto : "") +
            "\n\n¿Desea guardar el comprobante (voucher) de compra?",
            "Compra Exitosa",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.INFORMATION_MESSAGE
        );

        if (opc == JOptionPane.YES_OPTION) {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Guardar Voucher de Compra");
            SimpleDateFormat sdfFile = new SimpleDateFormat("yyyyMMdd_HHmmss");
            fc.setSelectedFile(new File("Voucher_Compra_" + sdfFile.format(new Date()) + ".txt"));
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File destino = fc.getSelectedFile();
                if (!destino.getName().toLowerCase().endsWith(".txt")) {
                    destino = new File(destino.getAbsolutePath() + ".txt");
                }
                try (FileWriter fw = new FileWriter(destino)) {
                    fw.write(voucher.toString());
                    JOptionPane.showMessageDialog(this, "Comprobante guardado en:\n" + destino.getAbsolutePath());
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(this, "Error al guardar comprobante: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void RegistrarCompra() {
        String nombreProveedor = String.valueOf(cmbProveedor.getSelectedItem());
        if (nombreProveedor == null || nombreProveedor.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Debes seleccionar un proveedor.");
            return;
        }

        DefaultTableModel modelo = (DefaultTableModel) tblCompra.getModel();
        if (modelo.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Debes agregar al menos 1 producto.");
            return;
        }

        // R34: Validar y formatear teléfono con código de país si fue ingresado
        String telLocal = txtTelefonoCompra != null ? txtTelefonoCompra.getText().trim() : "";
        String telefonoCompleto = "-";
        if (!telLocal.isEmpty()) {
            if (!PrefijoPaisUtil.esNumeroValido(cmbPrefijoCompra.getSelectedItem(), telLocal)) {
                JOptionPane.showMessageDialog(this,
                    PrefijoPaisUtil.mensajeReglaLongitud(cmbPrefijoCompra.getSelectedItem()),
                    "Teléfono inválido", JOptionPane.WARNING_MESSAGE);
                return;
            }
            telefonoCompleto = PrefijoPaisUtil.formatearTelefonoCompleto(cmbPrefijoCompra.getSelectedItem(), telLocal);
        }

        // Calcular el total desde la tabla (por si txtTotal está desactualizado)
        double totalCompraDouble = 0.0;
        for (int i = 0; i < modelo.getRowCount(); i++) {
            Object v = modelo.getValueAt(i, 3); // Subtotal
            if (v != null) {
                totalCompraDouble += Double.parseDouble(v.toString());
            }
        }
        long totalCompra = Math.round(totalCompraDouble); // Se inserta entero

        try (Connection conex = ConexionDB.getConexion()) {

            if (conex == null) {
                JOptionPane.showMessageDialog(this,
                        "Error al conectar con la base de datos.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            // R34: Asegurar columna telefono_contacto en compra
            try (Statement stCol = conex.createStatement()) {
                stCol.execute("ALTER TABLE compra ADD COLUMN telefono_contacto TEXT DEFAULT '-'");
            } catch (SQLException ignored) {}

            try {
                conex.setAutoCommit(false);

                // Obtener RUT del proveedor
                String rutProveedor;
                try (PreparedStatement psProveedor = conex.prepareStatement(
                         "SELECT rut_proveedor FROM Proveedor WHERE nombre_proveedor = ?")) {

                    psProveedor.setString(1, nombreProveedor);

                    try (ResultSet rsProv = psProveedor.executeQuery()) {
                        if (rsProv.next()) {
                            rutProveedor = rsProv.getString("rut_proveedor");
                        } else {
                            JOptionPane.showMessageDialog(this, "Proveedor no encontrado.");
                            conex.rollback();
                            return;
                        }
                    }
                }

                // Insertar la compra (incluyendo total_compra y telefono_contacto - R34)
                int idCompra;
                try (PreparedStatement psCompra = conex.prepareStatement(
                         "INSERT INTO Compra (fecha_compra, rut_proveedor, total_compra, telefono_contacto) " +
                         "VALUES (datetime('now','localtime'), ?, ?, ?)",
                         Statement.RETURN_GENERATED_KEYS)) {

                    psCompra.setString(1, rutProveedor);
                    psCompra.setLong(2, totalCompra);
                    psCompra.setString(3, telefonoCompleto);
                    psCompra.executeUpdate();

                    try (ResultSet rsCompraID = psCompra.getGeneratedKeys()) {
                        if (rsCompraID.next()) {
                            idCompra = rsCompraID.getInt(1);
                        } else {
                            throw new SQLException("No se pudo obtener el ID de la compra.");
                        }
                    }
                }

                // Sentencias para detalle_compra y actualización de stock
                try (PreparedStatement psBuscaProducto = conex.prepareStatement(
                         "SELECT cod_producto FROM Producto WHERE nombre_producto = ?");
                     PreparedStatement psDetalle = conex.prepareStatement(
                         "INSERT INTO detalle_compra (id_compra, cod_producto, cantidad_compra, precio_unitario_compra) " +
                         "VALUES (?, ?, ?, ?)");
                     PreparedStatement psActualizaStock = conex.prepareStatement(
                         "UPDATE Producto SET stock_actual = stock_actual + ? WHERE cod_producto = ?")) {

                    for (int i = 0; i < modelo.getRowCount(); i++) {
                        String nombreProducto = modelo.getValueAt(i, 0).toString();
                        double cantidad = Double.parseDouble(modelo.getValueAt(i, 1).toString());
                        int precioUnitarioCompra = Integer.parseInt(modelo.getValueAt(i, 2).toString());

                        // Buscar código del producto
                        String codProducto;
                        psBuscaProducto.setString(1, nombreProducto);
                        try (ResultSet rsProd = psBuscaProducto.executeQuery()) {
                            if (rsProd.next()) {
                                codProducto = rsProd.getString("cod_producto");
                            } else {
                                throw new SQLException("Producto no encontrado: " + nombreProducto);
                            }
                        }

                        // Insertar detalle de compra
                        psDetalle.setInt(1, idCompra);
                        psDetalle.setString(2, codProducto);
                        psDetalle.setDouble(3, cantidad);
                        psDetalle.setInt(4, precioUnitarioCompra);
                        psDetalle.addBatch();

                        // Actualizar stock_actual (sumar la cantidad comprada)
                        psActualizaStock.setDouble(1, cantidad);
                        psActualizaStock.setString(2, codProducto);
                        psActualizaStock.addBatch();
                    }

                    psDetalle.executeBatch();
                    psActualizaStock.executeBatch();
                }

                conex.commit();

                // R34: Generar comprobante (voucher) opcional con teléfono internacional
                boolean incluirTel = chkIncluirTelVoucherCompra != null && chkIncluirTelVoucherCompra.isSelected();
                generarVoucherCompra(nombreProveedor, rutProveedor, totalCompra, telefonoCompleto, incluirTel);

                // Limpiar tabla y total
                modelo.setRowCount(0);
                txtTotal.setText("");

            } catch (Exception e) {
                try {
                    conex.rollback();
                } catch (SQLException ignore) {}
                JOptionPane.showMessageDialog(this, "Error al registrar compra: " + e.getMessage());
            } finally {
                try {
                    conex.setAutoCommit(true);
                } catch (SQLException ignore) {}
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Error de conexión al registrar la compra: " + e.getMessage());
        }
    }

    public CompraAProveedoresPage() {
        initComponents();
        setLocationRelativeTo(null);
        setResizable(false);
        cargarProveedores();
        
        // Bloquear letras en Precio de Compra (Solo números enteros)
        txtPrecioCompra.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent evt) {
                if (!Character.isDigit(evt.getKeyChar())) {
                    evt.consume();
                }
            }
        });
        // Bloquear letras en Cantidad
        txtCantProveedor.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent evt) {
                char c = evt.getKeyChar();
                if (!Character.isDigit(c) && c != '.' && c != ',') {
                    evt.consume();
                }
            }
        });

        // --- INICIO REQ R26 / R29: Soporte Optimizado Escáner Bluetooth HID / USB + Acumulación (+1) en Compras ---
        txtProductoProveedor.addActionListener(e -> {
            String codigo = txtProductoProveedor.getText().trim();
            if (!codigo.isEmpty()) {
                procesarCodigoEscaneado(codigo);
            }
        });

        txtCantProveedor.addActionListener(e -> txtPrecioCompra.requestFocusInWindow());

        txtPrecioCompra.addActionListener(e -> {
            cmdAgregarProductoCompra.doClick();
            txtProductoProveedor.requestFocusInWindow(); // Foco listo para escanear el siguiente producto
        });

        // Enfocar automáticamente el campo de código al mostrar la vista Compras (listo para escanear)
        jPanel1.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && jPanel1.isShowing()) {
                javax.swing.SwingUtilities.invokeLater(() -> txtProductoProveedor.requestFocusInWindow());
            }
        });

        // Indicador visual + guía rápida Bluetooth HID (sin subir imágenes)
        javax.swing.JButton btnAyudaEscaner = new javax.swing.JButton("Guía Escáner Bluetooth");
        btnAyudaEscaner.setBackground(new java.awt.Color(168, 197, 227));
        btnAyudaEscaner.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        btnAyudaEscaner.setFocusPainted(false);
        btnAyudaEscaner.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnAyudaEscaner.setBounds(
            jLabel41.getX(),
            cmdAgregarProductoCompra.getY(),
            200,
            cmdAgregarProductoCompra.getHeight()
        );
        btnAyudaEscaner.addActionListener(e -> mostrarGuiaEscanerBluetooth());
        jPanel1.add(btnAyudaEscaner);

        javax.swing.JLabel lblEstadoLector = new javax.swing.JLabel("Lector Bluetooth HID / USB (+1 automático)");
        lblEstadoLector.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        lblEstadoLector.setForeground(new java.awt.Color(34, 139, 34));
        lblEstadoLector.setBounds(
            jLabel41.getX() + 212,
            cmdAgregarProductoCompra.getY() + 5,
            340,
            22
        );
        jPanel1.add(lblEstadoLector);
        // --- FIN REQ R26 / R29 ---

        // --- INICIO REQ R34: Teléfono con prefijo de país y opción en voucher de compra ---
        JLabel lblTelCompra = new JLabel("Tel. Contacto:");
        lblTelCompra.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 14));
        lblTelCompra.setBounds(225, txtTotal.getY() + 3, 98, 22);
        jPanel1.add(lblTelCompra);

        cmbPrefijoCompra = PrefijoPaisUtil.crearComboPrefijos();
        cmbPrefijoCompra.setBounds(325, txtTotal.getY(), 145, 28);
        jPanel1.add(cmbPrefijoCompra);

        txtTelefonoCompra = new JTextField();
        txtTelefonoCompra.setBackground(new java.awt.Color(237, 237, 237));
        txtTelefonoCompra.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 13));
        txtTelefonoCompra.setBounds(478, txtTotal.getY(), 150, 28);
        txtTelefonoCompra.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyTyped(java.awt.event.KeyEvent evt) {
                if (!Character.isDigit(evt.getKeyChar()) || txtTelefonoCompra.getText().length() >= 12) {
                    evt.consume();
                }
            }
        });
        jPanel1.add(txtTelefonoCompra);

        chkIncluirTelVoucherCompra = new JCheckBox("Incluir teléfono en voucher", true);
        chkIncluirTelVoucherCompra.setBackground(new java.awt.Color(250, 250, 250));
        chkIncluirTelVoucherCompra.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
        chkIncluirTelVoucherCompra.setBounds(325, txtTotal.getY() + 34, 240, 24);
        jPanel1.add(chkIncluirTelVoucherCompra);

        cargarTelefonoProveedorSeleccionado();
        // --- FIN REQ R34 ---

        // 2. Atajos Globales
        javax.swing.InputMap inputMap = jPanel1.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        javax.swing.ActionMap actionMap = jPanel1.getActionMap();

        // Tecla F12 -> Confirmar Compra Global
        inputMap.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F12, 0), "ConfirmarCompra");
        actionMap.put("ConfirmarCompra", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                cmdCompra.doClick();
            }
        });
       
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jLabel39 = new javax.swing.JLabel();
        jLabel40 = new javax.swing.JLabel();
        cmbProveedor = new javax.swing.JComboBox<>();
        txtProductoProveedor = new javax.swing.JTextField();
        jLabel41 = new javax.swing.JLabel();
        jLabel42 = new javax.swing.JLabel();
        txtCantProveedor = new javax.swing.JTextField();
        cmdAgregarProductoCompra = new javax.swing.JButton();
        jScrollPane7 = new javax.swing.JScrollPane();
        tblCompra = new javax.swing.JTable();
        jLabel44 = new javax.swing.JLabel();
        txtTotal = new javax.swing.JTextField();
        cmdCompra = new javax.swing.JButton();
        jLabel43 = new javax.swing.JLabel();
        txtPrecioCompra = new javax.swing.JTextField();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("compra a proveedores");
        setBackground(new java.awt.Color(250, 250, 250));
        getContentPane().setLayout(new javax.swing.OverlayLayout(getContentPane()));

        jPanel1.setBackground(new java.awt.Color(250, 250, 250));

        jLabel39.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        jLabel39.setText("Compra a proveedores");
        jLabel39.setToolTipText("");

        jLabel40.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel40.setText("Proveedor");

        cmbProveedor.setBackground(new java.awt.Color(237, 237, 237));
        cmbProveedor.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        cmbProveedor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbProveedorActionPerformed(evt);
            }
        });

        txtProductoProveedor.setBackground(new java.awt.Color(237, 237, 237));
        txtProductoProveedor.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N

        jLabel41.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel41.setText("Búsqueda de producto:");

        jLabel42.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel42.setText("Cantidad:");

        txtCantProveedor.setBackground(new java.awt.Color(237, 237, 237));

        cmdAgregarProductoCompra.setBackground(new java.awt.Color(211, 211, 211));
        cmdAgregarProductoCompra.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdAgregarProductoCompra.setText("Agregar producto");
        cmdAgregarProductoCompra.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdAgregarProductoCompraActionPerformed(evt);
            }
        });

        tblCompra.setBackground(new java.awt.Color(237, 237, 237));
        tblCompra.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblCompra.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Producto", "Cantidad", "Precio compra", "Subtotal"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblCompra.setFocusable(false);
        tblCompra.setShowGrid(true);
        jScrollPane7.setViewportView(tblCompra);

        jLabel44.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel44.setText("Total:      $");

        txtTotal.setEditable(false);
        txtTotal.setBackground(new java.awt.Color(237, 237, 237));

        cmdCompra.setBackground(new java.awt.Color(168, 197, 227));
        cmdCompra.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdCompra.setText("Registrar Compra");
        cmdCompra.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdCompraActionPerformed(evt);
            }
        });

        jLabel43.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel43.setText("Precio de compra: $");

        txtPrecioCompra.setBackground(new java.awt.Color(237, 237, 237));

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane7)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel44, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, Short.MAX_VALUE))))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addGap(20, 20, 20)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel41)
                            .addComponent(jLabel40))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cmbProveedor, 0, 311, Short.MAX_VALUE)
                            .addComponent(txtProductoProveedor))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel43)
                            .addComponent(jLabel42))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(txtCantProveedor, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(106, 106, 106))
                            .addComponent(txtPrecioCompra, javax.swing.GroupLayout.DEFAULT_SIZE, 176, Short.MAX_VALUE)))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(cmdAgregarProductoCompra, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(28, 28, 28))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGap(269, 269, 269)
                                .addComponent(jLabel39))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(cmdCompra, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel39, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel42, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(cmbProveedor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel40)
                        .addComponent(txtCantProveedor, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel41)
                    .addComponent(txtProductoProveedor, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel43)
                    .addComponent(txtPrecioCompra, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(cmdAgregarProductoCompra, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane7, javax.swing.GroupLayout.PREFERRED_SIZE, 230, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel44)
                    .addComponent(txtTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(37, 37, 37)
                .addComponent(cmdCompra, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(76, Short.MAX_VALUE))
        );

        getContentPane().add(jPanel1);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cmdAgregarProductoCompraActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdAgregarProductoCompraActionPerformed
        String codProducto = txtProductoProveedor.getText().trim().toUpperCase();
        String cantidadTexto = txtCantProveedor.getText().trim();
        String precioTexto = txtPrecioCompra.getText().trim();

        if (codProducto.isEmpty() || cantidadTexto.isEmpty() || precioTexto.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Debes ingresar código, cantidad y precio de compra.");
            return;
        }

        double cantidad;
        int precioCompra;
        try {
            cantidad = Double.parseDouble(cantidadTexto.replace(',', '.')); // permite 1,5 o 1.5
            precioCompra = Integer.parseInt(precioTexto);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Cantidad o precio inválido.");
            return;
        }

        if (cantidad <= 0) {
            JOptionPane.showMessageDialog(this, "La cantidad debe ser mayor a 0.");
            return;
        }
        if (precioCompra <= 0) {
            JOptionPane.showMessageDialog(this, "El precio de compra debe ser mayor a 0.");
            return;
        }

        // Buscar nombre de producto y unidad de medida a partir del código
        String nombreProducto;
        String unidadMedida;

        Connection conex = null;
        try {
            conex = ConexionDB.getConexion();
        } catch (SQLException ex) {
            System.getLogger(CompraAProveedoresPage.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
        if (conex == null) {
            JOptionPane.showMessageDialog(this,
                    "Error al conectar con la base de datos.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        String sql = "SELECT nombre_producto, unidad_medida " +
                     "FROM Producto WHERE UPPER(cod_producto) = ?";

        try (Connection c = conex;
             PreparedStatement psProducto = c.prepareStatement(sql)) {

            psProducto.setString(1, codProducto);

            try (ResultSet rsProducto = psProducto.executeQuery()) {
                if (rsProducto.next()) {
                    nombreProducto = rsProducto.getString("nombre_producto");
                    unidadMedida = rsProducto.getString("unidad_medida");
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Producto no encontrado para código: " + codProducto);
                    return;
                }
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error al buscar producto: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        boolean esKg = "Kilogramo".equalsIgnoreCase(unidadMedida);
        if (!esKg) {
            // si no es Kilogramo, la cantidad debe ser int
            if (Math.abs(cantidad - Math.round(cantidad)) > 1e-9) {
                JOptionPane.showMessageDialog(this,
                    "Solo los productos en Kilogramo pueden tener decimales.\n" +
                    "El producto " + nombreProducto + " está en " + unidadMedida +
                    ", por lo que la cantidad debe ser un número entero.");
                return;
            }
            // forzar a valor entero limpio
            cantidad = Math.round(cantidad);
        }

        DefaultTableModel model = (DefaultTableModel) tblCompra.getModel();

        // Si el producto ya está en la tabla, sumar cantidades y actualizar subtotal
        boolean encontrada = false;
        for (int i = 0; i < model.getRowCount(); i++) {
            String nombreFila = model.getValueAt(i, 0).toString();
            if (nombreFila.equals(nombreProducto)) {
                double cantFila = Double.parseDouble(model.getValueAt(i, 1).toString());
                double nuevaCantidad = cantFila + cantidad;
                double nuevoSubtotal = nuevaCantidad * precioCompra;
                Object cantidadTabla = esKg ? nuevaCantidad : (int) Math.round(nuevaCantidad);

                model.setValueAt(cantidadTabla, i, 1);
                model.setValueAt(precioCompra, i, 2); // por si cambia el precio
                model.setValueAt(nuevoSubtotal, i, 3);
                tblCompra.setRowSelectionInterval(i, i);
                encontrada = true;
                break;
            }
        }

        // Si no estaba, agregar una fila nueva
        if (!encontrada) {
            double subtotal = cantidad * precioCompra;
            Object cantidadTabla = esKg ? cantidad : (int) Math.round(cantidad);
            model.addRow(new Object[]{ nombreProducto, cantidadTabla, precioCompra, subtotal });
        }

        // Recalcular total de la compra
        recalcularTotalCompra();

        // Limpiar campos y dejar listo para el siguiente escaneo
        txtProductoProveedor.setText("");
        txtCantProveedor.setText("");
        txtPrecioCompra.setText("");
        txtProductoProveedor.requestFocusInWindow();
    }//GEN-LAST:event_cmdAgregarProductoCompraActionPerformed

    private void cmdCompraActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdCompraActionPerformed
        RegistrarCompra();
    }//GEN-LAST:event_cmdCompraActionPerformed

    private void cmbProveedorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbProveedorActionPerformed
        cargarTelefonoProveedorSeleccionado();
    }//GEN-LAST:event_cmbProveedorActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new CompraAProveedoresPage().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JComboBox<String> cmbProveedor;
    private javax.swing.JButton cmdAgregarProductoCompra;
    private javax.swing.JButton cmdCompra;
    private javax.swing.JLabel jLabel39;
    private javax.swing.JLabel jLabel40;
    private javax.swing.JLabel jLabel41;
    private javax.swing.JLabel jLabel42;
    private javax.swing.JLabel jLabel43;
    private javax.swing.JLabel jLabel44;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane7;
    private javax.swing.JTable tblCompra;
    private javax.swing.JTextField txtCantProveedor;
    private javax.swing.JTextField txtPrecioCompra;
    private javax.swing.JTextField txtProductoProveedor;
    private javax.swing.JTextField txtTotal;
    // End of variables declaration//GEN-END:variables
}
