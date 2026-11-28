package views;

import javax.swing.JOptionPane;
import java.sql.*;
import javax.swing.table.DefaultTableModel;
import posglagerman.ConexionDB;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.JFileChooser;

public class VentasPage extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(VentasPage.class.getName());

    /**
     * Creates new form Ventas
     */
public VentasPage() {
        initComponents();
        setLocationRelativeTo(null);
        setResizable(false);
        
        // Bloquear letras en Cantidad (Permite decimales para los Kilos)
        txtCantidad.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent evt) {
                char c = evt.getKeyChar();
                if (!Character.isDigit(c) && c != '.' && c != ',') {
                    evt.consume();
                }
            }
        });

        // --- INICIO REQ R26 / R29: Soporte Optimizado para Escáner Bluetooth HID / USB + Acumulación (+1) ---
        // Al escanear con celular (HID Barcode Scanner Bluetooth) o pistola USB, el lector envía código + Enter.
        txtProducto.addActionListener(e -> {
            String codigo = txtProducto.getText().trim();
            if (!codigo.isEmpty()) {
                if (txtCantidad.getText().trim().isEmpty()) {
                    procesarCodigoEscaneado(codigo);
                } else {
                    agregarProducto();
                    txtProducto.requestFocusInWindow();
                }
            }
        });

        // Por si el cajero quiere agregar cantidades manualmente (ej. 2.5 kg)
        txtCantidad.addActionListener(e -> {
            agregarProducto();
            txtProducto.requestFocusInWindow();
        });

        // Enfocar automáticamente el campo de código al mostrar la vista Ventas (listo para escanear)
        jPanel4.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && jPanel4.isShowing()) {
                javax.swing.SwingUtilities.invokeLater(() -> txtProducto.requestFocusInWindow());
            }
        });

        // Indicador visual de lector activo + botón de guía rápida Bluetooth HID (sin subir imágenes)
        javax.swing.JLabel lblEstadoLector = new javax.swing.JLabel("Lector Bluetooth HID / USB (+1)");
        lblEstadoLector.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        lblEstadoLector.setForeground(new java.awt.Color(34, 139, 34));
        lblEstadoLector.setBounds(
            txtProducto.getX() + txtProducto.getWidth() + 14,
            txtProducto.getY() + 3,
            240,
            22
        );
        jPanel4.add(lblEstadoLector);

        javax.swing.JButton btnAyudaEscaner = new javax.swing.JButton("Guía Escáner Bluetooth");
        btnAyudaEscaner.setBackground(new java.awt.Color(168, 197, 227));
        btnAyudaEscaner.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        btnAyudaEscaner.setFocusPainted(false);
        btnAyudaEscaner.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnAyudaEscaner.setBounds(
            txtProducto.getX() + txtProducto.getWidth() + 14,
            txtCantidad.getY() - 1,
            200,
            30
        );
        btnAyudaEscaner.addActionListener(e -> mostrarGuiaEscanerBluetooth());
        jPanel4.add(btnAyudaEscaner);
        // --- FIN REQ R26 / R29 ---

        // 2. EL INTERCEPTOR MÁGICO GLOBAL
        // Captura las teclas antes de que la tabla o los textos las bloqueen
        java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(new java.awt.KeyEventDispatcher() {
            @Override
            public boolean dispatchKeyEvent(java.awt.event.KeyEvent e) {
                // Solo actuamos si la ventana de Ventas está abierta y activa
                if (VentasPage.this.isActive() && e.getID() == java.awt.event.KeyEvent.KEY_PRESSED) {
                    
                    int tecla = e.getKeyCode();
                    
                    // Tecla ESCAPE -> Limpiar Tabla (Vaciar carrito)
                    if (tecla == java.awt.event.KeyEvent.VK_ESCAPE) {
                        cmdLimpiarTabla.doClick();
                        e.consume(); // Destruimos el evento
                        return true;
                    }
                    // Tecla SUPRIMIR (Delete) -> Eliminar Fila seleccionada
                    else if (tecla == java.awt.event.KeyEvent.VK_DELETE) {
                        cmdEliminarProducto.doClick();
                        e.consume();
                        return true;
                    }
                    // Tecla F12 (o la tecla '+' del teclado numérico) -> Confirmar Venta
                    else if (tecla == java.awt.event.KeyEvent.VK_F12 || tecla == java.awt.event.KeyEvent.VK_ADD) {
                        cmdConfirmarVenta.doClick();
                        e.consume();
                        return true;
                    }
                }
                return false;
            }
        });
        
    }

    // R29: Procesar código recibido desde escáner Bluetooth HID o pistola láser USB (+1 automático)
    private void procesarCodigoEscaneado(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return;
        }
        txtProducto.setText(codigo.trim().toUpperCase());
        txtCantidad.setText("1");
        agregarProducto();
        txtProducto.requestFocusInWindow();
    }

    private void mostrarGuiaEscanerBluetooth() {
        JOptionPane.showMessageDialog(
            this,
            "Cómo usar tu celular como escáner gratis e ilimitado (Bluetooth HID):\n\n" +
            "1. Instala en Android 'HID Barcode Scanner' (open-source en F-Droid o GitHub: Fabi019/hid-barcode-scanner).\n" +
            "2. Activa el Bluetooth en Windows y en tu celular, y emparéjalos desde la app (Windows lo reconocerá como teclado).\n" +
            "3. En la app, verifica que esté activado el envío de 'Enter' al finalizar cada lectura.\n" +
            "4. Deja el cursor en 'Código de producto' y escanea: cada lectura repetida sumará +1 automáticamente.\n\n" +
            "También es 100% compatible con pistolas láser USB físicas.",
            "Guía de Escáner Bluetooth HID / USB",
            JOptionPane.INFORMATION_MESSAGE
        );
        txtProducto.requestFocusInWindow();
    }

    private void agregarProducto(){
        String cod = txtProducto.getText().toUpperCase().trim();
        String cantidadStr = txtCantidad.getText().trim();
        double cantidad;

        if (cod.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingresa el código del producto.");
            return;
        }
        if (cantidadStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingresa la cantidad.");
            return;
        }

        try {
            cantidad = Double.parseDouble(cantidadStr.replace(',', '.')); // permitir , o .
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "La cantidad debe ser un número.");
            return;
        }

        if (cantidad <= 0) {
            JOptionPane.showMessageDialog(this, "La cantidad debe ser mayor a 0.");
            return;
        }

        String nombre;
        String unidadMedida;
        int precioUnitario;
        double stockActual;

        // Buscar producto
        try (Connection conex = ConexionDB.getConexion()) {
            
            if (conex == null) {
                JOptionPane.showMessageDialog(this,
                    "Error al conectar con la base de datos.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            String sql = "SELECT nombre_producto, precio_unitario_venta, stock_actual, unidad_medida " +
                "FROM Producto WHERE UPPER(cod_producto) = ?";
            
            try (PreparedStatement ps = conex.prepareStatement(sql)) {
            ps.setString(1, cod);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        JOptionPane.showMessageDialog(this, "No existe un producto con el código: " + cod);
                        txtProducto.setText("");
                        txtCantidad.setText("");
                        txtProducto.requestFocusInWindow();
                        return;
                    }
                    nombre = rs.getString("nombre_producto");
                    precioUnitario = rs.getInt("precio_unitario_venta");
                    stockActual = rs.getDouble("stock_actual");
                    unidadMedida = rs.getString("unidad_medida");
                }
            }
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al buscar producto: " + e.getMessage());
            return;
        }

        // Solo Kilogramos puede tener decimales
        boolean esKg = "Kilogramo".equalsIgnoreCase(unidadMedida);
        if (!esKg) {
            if (Math.abs(cantidad - Math.round(cantidad)) > 1e-9) {
                JOptionPane.showMessageDialog(this,
                    """
                    Solo los productos vendidos en Kilogramo pueden tener decimales.
                    El producto """ + " " + nombre +  " está en " + unidadMedida +
                    ", por lo que la cantidad debe ser un número entero.");
                return;
            }
            cantidad = Math.round(cantidad);
        }

        DefaultTableModel model = (DefaultTableModel) tblVenta.getModel();

        // Ver si el producto ya está en la tabla para sumar cantidad
        boolean encontrada = false;
        for (int i = 0; i < model.getRowCount(); i++) {
            String nombreFila = model.getValueAt(i, 0).toString();
            if (nombreFila.equals(nombre)) {
                double cantFila = Double.parseDouble(model.getValueAt(i, 1).toString());
                double nuevaCantidad = cantFila + cantidad;

                // validar stock con la nueva cantidad total
                if (nuevaCantidad > stockActual) {
                    JOptionPane.showMessageDialog(this,
                        "Stock insuficiente.\nDisponible: " + stockActual +
                        " " + unidadMedida + "\nYa tienes " + cantFila +
                        " agregados a la venta.");
                    return;
                }

                double nuevoSubtotal = nuevaCantidad * precioUnitario;

                Object cantidadTabla = esKg ? nuevaCantidad : (int) Math.round(nuevaCantidad);

                model.setValueAt(cantidadTabla, i, 1); // cantidad
                model.setValueAt(precioUnitario, i, 2); // precio unitario (por si cambia)
                model.setValueAt(nuevoSubtotal, i, 3); // subtotal
                tblVenta.setRowSelectionInterval(i, i);
                encontrada = true;
                break;
            }
        }

        // Si no estaba en la tabla, agregar una fila nueva
        if (!encontrada) {
            if (cantidad > stockActual) {
                JOptionPane.showMessageDialog(this,
                    "Stock insuficiente. Disponible: " + stockActual + " " + unidadMedida);
                return;
            }

            double subtotal = cantidad * precioUnitario;
            Object cantidadTabla = esKg ? cantidad : (int) Math.round(cantidad);

            model.addRow(new Object[]{
                nombre,
                cantidadTabla,
                precioUnitario,
                subtotal
            });
        }

        // Recalcular total (double) y redondear a entero para mostrar
        double total = 0.0;
        for (int i = 0; i < model.getRowCount(); i++) {
            Object v = model.getValueAt(i, 3); // subtotal
            if (v != null) {
                total += Double.parseDouble(v.toString());
            }
        }
        long totalRedondeado = Math.round(total); // sin decimales
        txtTotal.setText(String.valueOf(totalRedondeado));

        // Limpiar campos y dejar foco listo para el siguiente escaneo
        txtProducto.setText("");
        txtCantidad.setText("");
        txtProducto.requestFocusInWindow();
        }

// Verifica y agrega automáticamente las columnas de pago en SQLite si no existen aún
        private void asegurarColumnasPagoEnBD(Connection conex) {
            String[] alterQueries = {
                "ALTER TABLE venta ADD COLUMN metodo_pago TEXT DEFAULT 'EFECTIVO'",
                "ALTER TABLE venta ADD COLUMN monto_pagado INTEGER DEFAULT 0",
                "ALTER TABLE venta ADD COLUMN monto_efectivo INTEGER DEFAULT 0",
                "ALTER TABLE venta ADD COLUMN monto_digital INTEGER DEFAULT 0",
                "ALTER TABLE venta ADD COLUMN vuelto INTEGER DEFAULT 0",
                "ALTER TABLE venta ADD COLUMN dni_cliente TEXT DEFAULT '-'",
                "ALTER TABLE venta ADD COLUMN celular_cliente TEXT DEFAULT '-'",
                "ALTER TABLE venta ADD COLUMN detalle_billetes TEXT DEFAULT '-'"
            };
            for (String sql : alterQueries) {
                try (Statement st = conex.createStatement()) {
                    st.execute(sql);
                } catch (SQLException ignored) {
                    // Si la columna ya existe en la tabla venta, SQLite la ignora y continúa
                }
            }
        }

        private void confirmarVenta() {
            DefaultTableModel model = (DefaultTableModel) tblVenta.getModel();
            if (model.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "Agrega al menos un producto.");
                return;
            }
            double total = 0.0;
            for (int i = 0; i < model.getRowCount(); i++) {
                Object v = model.getValueAt(i, 3); // Subtotal
                if (v != null) {
                    total += Double.parseDouble(v.toString());
                }
            }
            long totalRedondeado = Math.round(total);

            // --- ABRIR PASARELA DE PAGO ANTES DE GUARDAR EN BD E IMPRIMIR TICKET ---
            java.awt.Frame parentFrame = (java.awt.Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
            PasarelaPagoDialog pasarela = new PasarelaPagoDialog(parentFrame, totalRedondeado);
            pasarela.setVisible(true);

            if (!pasarela.isPagoConfirmado()) {
                return;
            }
            String datosPagoTicket = pasarela.getResumenPagoTicket();
            // --- FIN PASARELA DE PAGO ---

            try (Connection conex = ConexionDB.getConexion()) {
                if (conex == null) {
                    JOptionPane.showMessageDialog(this,
                        "Error al conectar con la base de datos.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
                // Aseguramos que la tabla 'venta' tenga las columnas de la pasarela
                asegurarColumnasPagoEnBD(conex);

                try {
                    conex.setAutoCommit(false);
                    int idVenta;
                    // Insertar en tabla venta incluyendo todos los datos del método de pago (R30: incluye monto_efectivo y monto_digital)
                    String sqlInsertVenta = 
                        "INSERT INTO venta (total_venta, fecha_venta, metodo_pago, monto_pagado, monto_efectivo, monto_digital, vuelto, dni_cliente, celular_cliente, detalle_billetes) " +
                        "VALUES (?, datetime('now','localtime'), ?, ?, ?, ?, ?, ?, ?, ?)";

                    try (PreparedStatement psVenta = conex.prepareStatement(sqlInsertVenta, Statement.RETURN_GENERATED_KEYS)) {
                        psVenta.setLong(1, totalRedondeado);
                        psVenta.setString(2, pasarela.getMetodoPagoBD());
                        psVenta.setLong(3, pasarela.getMontoPagadoBD());
                        psVenta.setLong(4, pasarela.getMontoEfectivoBD());
                        psVenta.setLong(5, pasarela.getMontoDigitalBD());
                        psVenta.setLong(6, pasarela.getVueltoBD());
                        psVenta.setString(7, pasarela.getDniClienteBD());
                        psVenta.setString(8, pasarela.getCelularClienteBD());
                        psVenta.setString(9, pasarela.getDetalleBilletesBD());
                        psVenta.executeUpdate();

                        try (ResultSet rs = psVenta.getGeneratedKeys()) {
                            if (!rs.next()) {
                                throw new SQLException("No se obtuvo id venta.");
                            }
                            idVenta = rs.getInt(1);
                        }
                    }

                    // Preparar búsquedas, actualización de stock y detalle_venta
                    try (PreparedStatement psBusca = conex.prepareStatement(
                                "SELECT cod_producto, stock_actual, unidad_medida " +
                                "FROM Producto WHERE nombre_producto = ?");
                         PreparedStatement psStock = conex.prepareStatement(
                                "UPDATE Producto " +
                                "SET stock_actual = stock_actual - ? " +
                                "WHERE cod_producto = ? AND stock_actual >= ?");
                         PreparedStatement psDet = conex.prepareStatement(
                                "INSERT INTO detalle_venta " +
                                "(id_venta, cod_producto, cantidad_venta, precio_unitario_venta) " +
                                "VALUES (?, ?, ?, ?)")) {
                        for (int i = 0; i < model.getRowCount(); i++) {
                            String nombre = model.getValueAt(i, 0).toString();
                            double cantidadTabla = Double.parseDouble(model.getValueAt(i, 1).toString());
                            int precioUnit = Integer.parseInt(model.getValueAt(i, 2).toString());
                            String cod;
                            double stock;
                            String unidadMedida;

                            psBusca.setString(1, nombre);
                            try (ResultSet rs = psBusca.executeQuery()) {
                                if (!rs.next()) {
                                    throw new SQLException("Producto no encontrado: " + nombre);
                                }
                                cod = rs.getString("cod_producto");
                                stock = rs.getDouble("stock_actual");
                                unidadMedida = rs.getString("unidad_medida");
                            }
                            boolean esKg = "Kilogramo".equalsIgnoreCase(unidadMedida);
                            double cantidadReal = esKg ? cantidadTabla : Math.round(cantidadTabla);
                            if (cantidadReal > stock + 1e-9) {
                                throw new SQLException(
                                    "Stock insuficiente para " + nombre +
                                    ". Disponible: " + stock
                                );
                            }
                            psStock.setDouble(1, cantidadReal);
                            psStock.setString(2, cod);
                            psStock.setDouble(3, cantidadReal);
                            int ok = psStock.executeUpdate();
                            if (ok == 0) {
                                throw new SQLException(
                                    "Stock insuficiente para " + nombre +
                                    " al confirmar la venta. Stock actual: " + stock
                                );
                            }
                            psDet.setInt(1, idVenta);
                            psDet.setString(2, cod);
                            psDet.setDouble(3, cantidadReal);
                            psDet.setInt(4, precioUnit);
                            psDet.addBatch();
                        }
                        psDet.executeBatch();
                    }
                    conex.commit();

                    // Generar el Ticket con el resumen de pago
                    generarTicketVenta(totalRedondeado, datosPagoTicket);

                    // Limpiar carrito
                    model.setRowCount(0);
                    txtProducto.setText("");
                    txtCantidad.setText("");
                    txtTotal.setText("");
                } catch (SQLException e) {
                    try {
                        conex.rollback();
                    } catch (SQLException ignore) {}
                    JOptionPane.showMessageDialog(this, "No se pudo registrar la venta: " + e.getMessage());
                } finally {
                    try {
                        conex.setAutoCommit(true);
                    } catch (SQLException ignore) {}
                }
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Error de conexión al registrar la venta: " + e.getMessage());
            }
        }
    // Generación de Comprobante / Ticket de Venta con Detalle de Pasarela de Pago

    
    private void limpiarTabla(){
        DefaultTableModel m = (DefaultTableModel) tblVenta.getModel();
        
        int ok = JOptionPane.showConfirmDialog(this, "¿Vaciar la lista?", "Vaciar", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            m.setRowCount(0);
            txtTotal.setText("");
            txtProducto.setText("");
            txtCantidad.setText("");
        }
        
    }
    
// Generación de Comprobante / Ticket de Venta con Detalle de Pasarela de Pago
    private void generarTicketVenta(long totalPagado, String detallePago) {
        DefaultTableModel model = (DefaultTableModel) tblVenta.getModel();

        StringBuilder ticket = new StringBuilder();
        ticket.append("========================================\n");
        ticket.append("         VERDULERÍA GLAGERMAN         \n");
        ticket.append("========================================\n");

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        ticket.append("Fecha: ").append(sdf.format(new Date())).append("\n");
        
        // CORRECCIÓN R20: Obtener el nombre del usuario logueado o poner CAJA por defecto
        String cajeroActual = posglagerman.Sesion.username != null ? posglagerman.Sesion.username.toUpperCase() : "CAJA";
        ticket.append("Cajero: ").append(cajeroActual).append("\n");
        
        ticket.append("----------------------------------------\n");
        ticket.append(String.format("%-15s %-10s %-10s\n", "Producto", "Cant.", "Subtotal"));
        ticket.append("----------------------------------------\n");

        for (int i = 0; i < model.getRowCount(); i++) {
            String prod = model.getValueAt(i, 0).toString();
            String cant = model.getValueAt(i, 1).toString();
            String sub = "S/" + model.getValueAt(i, 3).toString();

            if (prod.length() > 14) prod = prod.substring(0, 14);
            ticket.append(String.format("%-15s %-10s %-10s\n", prod, cant, sub));
        }

        ticket.append("----------------------------------------\n");
        ticket.append(String.format("%-26s S/ %d\n", "TOTAL A PAGAR:", totalPagado));
        ticket.append("----------------------------------------\n");
        ticket.append("DETALLE DE PAGO:\n");
        ticket.append(detallePago);
        ticket.append("========================================\n");
        ticket.append("   ¡Gracias por su compra en Glagerman!  \n");
        ticket.append("========================================\n");

        int opc = JOptionPane.showConfirmDialog(this,
                "Venta y pago registrados con éxito.\n" + detallePago + "\n¿Desea guardar el ticket de compra?",
                "Venta Exitosa", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);

        if (opc == JOptionPane.YES_OPTION) {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Guardar Ticket de Venta");

            SimpleDateFormat sdfFile = new SimpleDateFormat("yyyyMMdd_HHmmss");
            fileChooser.setSelectedFile(new File("Ticket_Venta_" + sdfFile.format(new Date()) + ".txt"));

            int seleccion = fileChooser.showSaveDialog(this);
            if (seleccion == JFileChooser.APPROVE_OPTION) {
                File archivoDestino = fileChooser.getSelectedFile();
                if (!archivoDestino.getName().toLowerCase().endsWith(".txt")) {
                    archivoDestino = new File(archivoDestino.getAbsolutePath() + ".txt");
                }

                try (FileWriter fw = new FileWriter(archivoDestino)) {
                    fw.write(ticket.toString());
                    JOptionPane.showMessageDialog(this, "Ticket guardado en:\n" + archivoDestino.getAbsolutePath());
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(this, "Error al guardar el ticket: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        buttonGroup1 = new javax.swing.ButtonGroup();
        jPanel4 = new javax.swing.JPanel();
        jLabel3 = new javax.swing.JLabel();
        txtProducto = new javax.swing.JTextField();
        cmdAgregarProducto = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblVenta = new javax.swing.JTable();
        cmdConfirmarVenta = new javax.swing.JButton();
        cmdVolver = new javax.swing.JButton();
        jLabel5 = new javax.swing.JLabel();
        txtTotal = new javax.swing.JTextField();
        txtCantidad = new javax.swing.JTextField();
        jLabel6 = new javax.swing.JLabel();
        cmdLimpiarTabla = new javax.swing.JButton();
        cmdEliminarProducto = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Ventas");

        jPanel4.setBackground(new java.awt.Color(250, 250, 250));

        jLabel3.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        jLabel3.setText("REGISTRO DE VENTA");
        jLabel3.setToolTipText("");

        txtProducto.setBackground(new java.awt.Color(237, 237, 237));

        cmdAgregarProducto.setBackground(new java.awt.Color(211, 211, 211));
        cmdAgregarProducto.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdAgregarProducto.setText("Agregar producto");
        cmdAgregarProducto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdAgregarProductoActionPerformed(evt);
            }
        });

        jLabel4.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel4.setText("Código de producto:");

        tblVenta.setBackground(new java.awt.Color(237, 237, 237));
        tblVenta.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblVenta.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Producto", "Cantidad", "Precio Unitario", "Subtotal"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblVenta.setShowGrid(true);
        jScrollPane1.setViewportView(tblVenta);

        cmdConfirmarVenta.setBackground(new java.awt.Color(168, 197, 227));
        cmdConfirmarVenta.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdConfirmarVenta.setText("Confirmar venta");
        cmdConfirmarVenta.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdConfirmarVentaActionPerformed(evt);
            }
        });

        cmdVolver.setBackground(new java.awt.Color(244, 168, 168));
        cmdVolver.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdVolver.setText("Volver");
        cmdVolver.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdVolverActionPerformed(evt);
            }
        });

        jLabel5.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel5.setText("Total:");

        txtTotal.setEditable(false);

        txtCantidad.setBackground(new java.awt.Color(237, 237, 237));

        jLabel6.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel6.setText("Cantidad:");

        cmdLimpiarTabla.setBackground(new java.awt.Color(168, 197, 227));
        cmdLimpiarTabla.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdLimpiarTabla.setText("Limpiar tabla");
        cmdLimpiarTabla.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdLimpiarTablaActionPerformed(evt);
            }
        });

        cmdEliminarProducto.setBackground(new java.awt.Color(244, 168, 168));
        cmdEliminarProducto.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdEliminarProducto.setText("Eliminar producto");
        cmdEliminarProducto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdEliminarProductoActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addGap(268, 268, 268)
                        .addComponent(jLabel3))
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addGap(24, 24, 24)
                        .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel4Layout.createSequentialGroup()
                                .addComponent(jLabel5)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 83, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addGroup(jPanel4Layout.createSequentialGroup()
                                    .addComponent(cmdConfirmarVenta, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(80, 80, 80)
                                    .addComponent(cmdLimpiarTabla, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(cmdVolver, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 742, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel4Layout.createSequentialGroup()
                                    .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel4)
                                        .addComponent(jLabel6))
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(txtCantidad, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtProducto, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(cmdAgregarProducto, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(cmdEliminarProducto, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)))))))
                .addGap(0, 34, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(33, 33, 33)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtProducto, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4)
                    .addComponent(cmdAgregarProducto, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtCantidad, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel6)
                    .addComponent(cmdEliminarProducto, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 307, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(txtTotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(25, 25, 25)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cmdConfirmarVenta, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmdVolver, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmdLimpiarTabla, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(22, 22, 22))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel4, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cmdAgregarProductoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdAgregarProductoActionPerformed
        agregarProducto();
    }//GEN-LAST:event_cmdAgregarProductoActionPerformed

    private void cmdConfirmarVentaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdConfirmarVentaActionPerformed
        confirmarVenta();
    }//GEN-LAST:event_cmdConfirmarVentaActionPerformed

    private void cmdVolverActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdVolverActionPerformed
        InicioPage inicioPage = new InicioPage();
        inicioPage.setVisible(true);
        this.dispose(); 
    }//GEN-LAST:event_cmdVolverActionPerformed

    private void cmdLimpiarTablaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdLimpiarTablaActionPerformed
        limpiarTabla();
    }//GEN-LAST:event_cmdLimpiarTablaActionPerformed

    private void cmdEliminarProductoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdEliminarProductoActionPerformed
        DefaultTableModel model = (DefaultTableModel) tblVenta.getModel();
        int fila = tblVenta.getSelectedRow();

        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona un producto a eliminar en la tabla.");
            return;
        }

        int ok = JOptionPane.showConfirmDialog(
                this,
                "¿Eliminar el producto seleccionado?",
                "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION
        );

        if (ok != JOptionPane.YES_OPTION) {
            return;
        }

        // Eliminar fila
        model.removeRow(fila);

        // Recalcular total
        double total = 0.0;
        for (int i = 0; i < model.getRowCount(); i++) {
            Object v = model.getValueAt(i, 3); // columna de subtotal
            if (v != null) {
                total += Double.parseDouble(v.toString());
            }
        }

        if (model.getRowCount() == 0) {
            txtTotal.setText("");
        } else {
            long totalRedondeado = Math.round(total);
            txtTotal.setText(String.valueOf(totalRedondeado));
        }
    }//GEN-LAST:event_cmdEliminarProductoActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new VentasPage().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.ButtonGroup buttonGroup1;
    private javax.swing.JButton cmdAgregarProducto;
    private javax.swing.JButton cmdConfirmarVenta;
    private javax.swing.JButton cmdEliminarProducto;
    private javax.swing.JButton cmdLimpiarTabla;
    private javax.swing.JButton cmdVolver;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tblVenta;
    private javax.swing.JTextField txtCantidad;
    private javax.swing.JTextField txtProducto;
    private javax.swing.JTextField txtTotal;
    // End of variables declaration//GEN-END:variables
}
