package views;

import posglagerman.ConexionDB;
import javax.swing.JOptionPane;

import java.sql.*;
import javax.swing.table.DefaultTableModel;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 *
 * @author Usuario
 */
public class ReportesPage extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(ReportesPage.class.getName());
    private javax.swing.JTable tblMermas;
    private javax.swing.JLabel lblResumenMermas;

    /**
     * Creates new form ReportesPage
     */
public ReportesPage() {
        initComponents();
        setLocationRelativeTo(null);
        setResizable(true); 

        // R32: Pestaña dedicada "Mermas" en ReportesPage (sin alterar ventas ni ganancias)
        inicializarPestanaMermas();

        // R02 / R32: Transformar el botón "Volver" en un botón de "Exportar a Excel"
        cmdVolverReportes.setText("📥 Exportar a Excel (CSV)");
        cmdVolverReportes.setBackground(new java.awt.Color(40, 167, 69)); // Verde tipo Excel
        cmdVolverReportes.setForeground(java.awt.Color.WHITE);
        cmdVolverReportes.setVisible(true);

        // Eliminar el comportamiento antiguo de "Volver" de forma dinámica
        for(java.awt.event.ActionListener al : cmdVolverReportes.getActionListeners()) {
            cmdVolverReportes.removeActionListener(al);
        }

        // Agregar la nueva acción de exportar dependiendo de la pestaña activa
        cmdVolverReportes.addActionListener(e -> {
            int tab = jTabbedPane1.getSelectedIndex();
            if (tab == 0) {
                exportarCSV(tblCompras, "Reporte_Compras");
            } else if (tab == 1) {
                exportarCSV(tblVentas, "Reporte_Ventas");
            } else {
                exportarCSV(tblMermas, "Reporte_Mermas");
            }
        });

        tblCompras.setFillsViewportHeight(true);
        tblVentas.setFillsViewportHeight(true);

        cargarTodo();

        aplicarEstiloModerno(jdcInicio);
        aplicarEstiloModerno(jdcFin);

        // R30 / R32: Recargar reportes automáticamente al volver a la pestaña Reportes (si no hay filtro de fecha activo)
        jTabbedPane1.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && jTabbedPane1.isShowing()) {
                if (jdcInicio.getDate() == null && jdcFin.getDate() == null) {
                    cargarTodo();
                }
            }
        });
    }

    private void inicializarPestanaMermas() {
        tblMermas = new javax.swing.JTable();
        tblMermas.setAutoCreateRowSorter(true);
        tblMermas.setBackground(new java.awt.Color(237, 237, 237));
        tblMermas.setFont(new java.awt.Font("SansSerif", 0, 14));
        tblMermas.setShowGrid(true);
        tblMermas.setFillsViewportHeight(true);
        tblMermas.setRowHeight(25);
        tblMermas.getTableHeader().setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
        tblMermas.getTableHeader().setBackground(new java.awt.Color(168, 197, 227));

        javax.swing.JScrollPane scrollMermas = new javax.swing.JScrollPane(tblMermas);

        javax.swing.JPanel panelResumenMermas = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 12, 6));
        panelResumenMermas.setBackground(new java.awt.Color(255, 245, 235));
        panelResumenMermas.setBorder(javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, new java.awt.Color(220, 170, 120)));

        lblResumenMermas = new javax.swing.JLabel("Registros de merma: 0  |  Pérdida estimada del período: S/ 0");
        lblResumenMermas.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
        lblResumenMermas.setForeground(new java.awt.Color(180, 70, 0));
        panelResumenMermas.add(lblResumenMermas);

        javax.swing.JPanel panelMermas = new javax.swing.JPanel(new java.awt.BorderLayout());
        panelMermas.add(scrollMermas, java.awt.BorderLayout.CENTER);
        panelMermas.add(panelResumenMermas, java.awt.BorderLayout.SOUTH);

        jTabbedPane1.addTab("Mermas", panelMermas);
    }

    // ---> MÉTODO RECUPERADO QUE FALTABA <---
    private void cargarTodo() {
        String inicio = "0000-01-01"; // fecha mínima
        String fin = "9999-12-31"; // fecha máxima
        cargarCompras(inicio, fin);
        cargarVentas(inicio, fin);
        cargarMermas(inicio, fin);
        cargarGanancias();
    }

    // Método universal para exportar cualquier JTable a Excel (CSV)
    private void exportarCSV(javax.swing.JTable tabla, String nombreArchivo) {
        javax.swing.JFileChooser fileChooser = new javax.swing.JFileChooser();
        fileChooser.setDialogTitle("Exportar a Excel (CSV)");

        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyyMMdd_HHmm");
        fileChooser.setSelectedFile(new java.io.File(nombreArchivo + "_" + sdf.format(new java.util.Date()) + ".csv"));

        if (fileChooser.showSaveDialog(this) == javax.swing.JFileChooser.APPROVE_OPTION) {
            java.io.File archivoDestino = fileChooser.getSelectedFile();
            if (!archivoDestino.getName().toLowerCase().endsWith(".csv")) {
                archivoDestino = new java.io.File(archivoDestino.getAbsolutePath() + ".csv");
            }
            try (java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.FileWriter(archivoDestino))) {
                javax.swing.table.TableModel modelo = tabla.getModel();
                // Escribir cabeceras
                for (int i = 0; i < modelo.getColumnCount(); i++) {
                    pw.print(modelo.getColumnName(i));
                    if (i < modelo.getColumnCount() - 1) pw.print(",");
                }
                pw.println();

                // Escribir datos
                for (int i = 0; i < modelo.getRowCount(); i++) {
                    for (int j = 0; j < modelo.getColumnCount(); j++) {
                        Object valor = modelo.getValueAt(i, j);
                        // Reemplazar comas por puntos para no romper el formato CSV
                        pw.print(valor != null ? valor.toString().replace(",", ".") : "");
                        if (j < modelo.getColumnCount() - 1) pw.print(",");
                    }
                    pw.println();
                }
                JOptionPane.showMessageDialog(this, "Reporte exportado con éxito a:\n" + archivoDestino.getAbsolutePath());
            } catch (java.io.IOException e) {
                JOptionPane.showMessageDialog(this, "Error al exportar: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
   
    
    
    
    private int cargarCompras(String inicio, String fin) {
        DefaultTableModel model = new DefaultTableModel(
            new Object[][]{},
            new String[]{"Fecha", "Proveedor", "Teléfono Contacto", "Total"}
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblCompras.setModel(model);

        String sql = "SELECT fecha_compra, total_compra, rut_proveedor, "
                   + "COALESCE(telefono_contacto, '-') AS telefono_contacto FROM Compra "
                   + "WHERE DATE(fecha_compra) BETWEEN DATE(?) AND DATE(?) "
                   + "ORDER BY fecha_compra DESC";

        int totalGeneral = 0;

        Connection conn;
        try {
            conn = ConexionDB.getConexion();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Error al conectar con la base de datos: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            txtComprasT.setText("0");
            return 0;
        }

        if (conn == null) {
            JOptionPane.showMessageDialog(this,
                    "Error al conectar con la base de datos.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            txtComprasT.setText("0");
            return 0;
        }

        try (Connection c = conn) {
            try (Statement st = c.createStatement()) {
                st.execute("ALTER TABLE compra ADD COLUMN telefono_contacto TEXT DEFAULT '-'");
            } catch (SQLException ignored) {}

            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, inicio);
                ps.setString(2, fin);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String fecha = rs.getString("fecha_compra");
                        int total = rs.getInt("total_compra");
                        String proveedor = rs.getString("rut_proveedor");
                        String telefono = rs.getString("telefono_contacto");

                        model.addRow(new Object[]{fecha, proveedor, telefono, total});
                        totalGeneral += total;
                    }
                }
            }

            txtComprasT.setText(String.valueOf(totalGeneral));

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Error cargando compras: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            txtComprasT.setText("0");
            return 0;
        }

        return totalGeneral;
    }


    private int cargarVentas(String inicio, String fin) {
        // Configurar dinámicamente las columnas de la tabla Ventas (R30: incluye desglose Efectivo / Digital para Pago Mixto)
        DefaultTableModel model = new DefaultTableModel(
            new Object[][]{},
            new String[]{"Fecha", "Total", "Método Pago", "Efectivo", "Digital", "Total Pagado", "Vuelto", "DNI", "Celular", "Billetes / Detalle"}
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblVentas.setModel(model);
        tblVentas.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        int[] anchos = {145, 70, 175, 75, 75, 95, 65, 85, 130, 260};
        for (int i = 0; i < anchos.length; i++) {
            tblVentas.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }

        String sql = "SELECT fecha_venta, total_venta, " +
                     "COALESCE(metodo_pago, 'EFECTIVO') AS metodo_pago, " +
                     "COALESCE(monto_pagado, total_venta) AS monto_pagado, " +
                     "COALESCE(monto_efectivo, 0) AS monto_efectivo, " +
                     "COALESCE(monto_digital, 0) AS monto_digital, " +
                     "COALESCE(vuelto, 0) AS vuelto, " +
                     "COALESCE(dni_cliente, '-') AS dni_cliente, " +
                     "COALESCE(celular_cliente, '-') AS celular_cliente, " +
                     "COALESCE(detalle_billetes, '-') AS detalle_billetes " +
                     "FROM Venta WHERE DATE(fecha_venta) BETWEEN DATE(?) AND DATE(?) " +
                     "ORDER BY fecha_venta DESC";

        int totalGeneral = 0;
        try (Connection c = ConexionDB.getConexion()) {
            if (c == null) {
                txtVentasT.setText("0");
                return 0;
            }
            // Asegurar que las columnas existan por si se abre Reportes antes de hacer una venta nueva
            String[] cols = {
                "ALTER TABLE venta ADD COLUMN metodo_pago TEXT DEFAULT 'EFECTIVO'",
                "ALTER TABLE venta ADD COLUMN monto_pagado INTEGER DEFAULT 0",
                "ALTER TABLE venta ADD COLUMN monto_efectivo INTEGER DEFAULT 0",
                "ALTER TABLE venta ADD COLUMN monto_digital INTEGER DEFAULT 0",
                "ALTER TABLE venta ADD COLUMN vuelto INTEGER DEFAULT 0",
                "ALTER TABLE venta ADD COLUMN dni_cliente TEXT DEFAULT '-'",
                "ALTER TABLE venta ADD COLUMN celular_cliente TEXT DEFAULT '-'",
                "ALTER TABLE venta ADD COLUMN detalle_billetes TEXT DEFAULT '-'"
            };
            for (String alter : cols) {
                try (Statement st = c.createStatement()) { st.execute(alter); } catch (SQLException ignored) {}
            }

            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, inicio);
                ps.setString(2, fin);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String fecha = rs.getString("fecha_venta");
                        int total = rs.getInt("total_venta");
                        String metodo = rs.getString("metodo_pago");
                        long pagado = rs.getLong("monto_pagado");
                        long efectivo = rs.getLong("monto_efectivo");
                        long digital = rs.getLong("monto_digital");
                        // Retrocompatibilidad con ventas anteriores a R30
                        if (efectivo == 0 && digital == 0 && pagado > 0) {
                            if ("EFECTIVO".equalsIgnoreCase(metodo)) {
                                efectivo = pagado;
                            } else if ("YAPE".equalsIgnoreCase(metodo) || "PLIN".equalsIgnoreCase(metodo)) {
                                digital = pagado;
                            }
                        }
                        long vuelto = rs.getLong("vuelto");
                        String dni = rs.getString("dni_cliente");
                        String cel = rs.getString("celular_cliente");
                        String billetes = rs.getString("detalle_billetes");

                        model.addRow(new Object[]{fecha, total, metodo, efectivo, digital, pagado, vuelto, dni, cel, billetes});
                        totalGeneral += total;
                    }
                }
            }
            txtVentasT.setText(String.valueOf(totalGeneral));
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Error cargando ventas: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            txtVentasT.setText("0");
            return 0;
        }
        return totalGeneral;
    }

    // R32: Cargar historial y valorización de mermas registradas en el rango de fechas
    private void cargarMermas(String inicio, String fin) {
        if (tblMermas == null) {
            return;
        }
        DefaultTableModel model = new DefaultTableModel(
            new Object[][]{},
            new String[]{"Fecha", "Código", "Producto", "Cant. Perdida", "Unidad", "Precio Unit.", "Pérdida Est. (S/)", "Motivo"}
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblMermas.setModel(model);
        tblMermas.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        int[] anchos = {145, 85, 160, 100, 85, 90, 115, 290};
        for (int i = 0; i < anchos.length; i++) {
            tblMermas.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }

        String sql = "SELECT a.fecha_ajuste, a.cod_producto, p.nombre_producto, " +
                     "ABS(a.cantidad_ajustada) AS cant_perdida, p.unidad_medida, " +
                     "p.precio_unitario_venta, a.motivo_ajuste " +
                     "FROM ajuste_inventario a " +
                     "JOIN Producto p ON a.cod_producto = p.cod_producto " +
                     "WHERE UPPER(a.motivo_ajuste) LIKE 'MERMA%' " +
                     "AND DATE(a.fecha_ajuste) BETWEEN DATE(?) AND DATE(?) " +
                     "ORDER BY a.fecha_ajuste DESC";

        long perdidaTotal = 0;
        int registros = 0;

        try (Connection c = ConexionDB.getConexion()) {
            if (c == null) {
                lblResumenMermas.setText("Registros de merma: 0  |  Pérdida estimada del período: S/ 0");
                return;
            }
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, inicio);
                ps.setString(2, fin);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String fecha = rs.getString("fecha_ajuste");
                        String cod = rs.getString("cod_producto");
                        String prod = rs.getString("nombre_producto");
                        double cant = rs.getDouble("cant_perdida");
                        String unidad = rs.getString("unidad_medida");
                        int precio = rs.getInt("precio_unitario_venta");
                        String motivo = rs.getString("motivo_ajuste");

                        boolean esKg = "Kilogramo".equalsIgnoreCase(unidad);
                        Object cantMostrar = esKg ? cant : (int) Math.round(cant);
                        long perdidaEst = Math.round(cant * precio);

                        model.addRow(new Object[]{fecha, cod, prod, cantMostrar, unidad, precio, perdidaEst, motivo});
                        perdidaTotal += perdidaEst;
                        registros++;
                    }
                }
            }
            lblResumenMermas.setText("Registros de merma: " + registros + "  |  Pérdida estimada del período: S/ " + perdidaTotal);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Error cargando reporte de mermas: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            lblResumenMermas.setText("Registros de merma: 0  |  Pérdida estimada del período: S/ 0");
        }
    }

private void cargarGanancias() {
        long totalVentas = 0;
        long totalCompras = 0;

        try {
            totalVentas = Long.parseLong(txtVentasT.getText().trim());
            totalCompras = Long.parseLong(txtComprasT.getText().trim());
        } catch (NumberFormatException ignored) {
            txtTotal.setText("0");
            return;
        }

        long ganancias = totalVentas - totalCompras;
        txtTotal.setText(String.valueOf(ganancias));
        
        // REQUERIMIENTO EXTRA: Resaltado inteligente de rentabilidad
        txtTotal.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 16));
        if (ganancias > 0) {
            // Verde si hay utilidades
            txtTotal.setForeground(new java.awt.Color(34, 139, 34)); 
        } else if (ganancias < 0) {
            // Rojo si hay pérdidas
            txtTotal.setForeground(java.awt.Color.RED); 
        } else {
            // Negro si es cero
            txtTotal.setForeground(java.awt.Color.BLACK); 
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel3 = new javax.swing.JLabel();
        cmdBuscar = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        cmdVolverReportes = new javax.swing.JButton();
        jLabel5 = new javax.swing.JLabel();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jScrollPane8 = new javax.swing.JScrollPane();
        tblCompras = new javax.swing.JTable();
        jScrollPane7 = new javax.swing.JScrollPane();
        tblVentas = new javax.swing.JTable();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        txtComprasT = new javax.swing.JTextField();
        txtVentasT = new javax.swing.JTextField();
        jdcFin = new com.toedter.calendar.JDateChooser();
        jdcInicio = new com.toedter.calendar.JDateChooser();
        jLabel8 = new javax.swing.JLabel();
        txtTotal = new javax.swing.JTextField();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Reportes");
        setBackground(new java.awt.Color(250, 250, 250));

        jLabel3.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        jLabel3.setText("REPORTES DE VENTAS Y COMPRAS");
        jLabel3.setToolTipText("");

        cmdBuscar.setBackground(new java.awt.Color(211, 211, 211));
        cmdBuscar.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdBuscar.setText("Buscar");
        cmdBuscar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdBuscarActionPerformed(evt);
            }
        });

        jLabel4.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel4.setText("Fecha Inicio:");

        cmdVolverReportes.setBackground(new java.awt.Color(244, 168, 168));
        cmdVolverReportes.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdVolverReportes.setText("Volver");
        cmdVolverReportes.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdVolverReportesActionPerformed(evt);
            }
        });

        jLabel5.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel5.setText("Fecha fin:");

        tblCompras.setBackground(new java.awt.Color(237, 237, 237));
        tblCompras.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblCompras.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Fecha", "Proveedor", "Total"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblCompras.setFocusable(false);
        tblCompras.setShowGrid(true);
        jScrollPane8.setViewportView(tblCompras);

        jTabbedPane1.addTab("Compras", jScrollPane8);

        tblVentas.setAutoCreateRowSorter(true);
        tblVentas.setBackground(new java.awt.Color(237, 237, 237));
        tblVentas.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblVentas.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Fecha", "Total"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblVentas.setFocusable(false);
        tblVentas.setShowGrid(true);
        jScrollPane7.setViewportView(tblVentas);

        jTabbedPane1.addTab("Ventas", jScrollPane7);

        jLabel6.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel6.setText("Ganancias totales:");

        jLabel7.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel7.setText("Total Ventas:");

        txtComprasT.setEditable(false);
        txtComprasT.setBackground(new java.awt.Color(237, 237, 237));
        txtComprasT.setFocusable(false);
        txtComprasT.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtComprasTActionPerformed(evt);
            }
        });

        txtVentasT.setEditable(false);
        txtVentasT.setBackground(new java.awt.Color(237, 237, 237));
        txtVentasT.setFocusable(false);
        txtVentasT.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtVentasTActionPerformed(evt);
            }
        });

        jLabel8.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel8.setText("Total Compras:");

        txtTotal.setEditable(false);
        txtTotal.setBackground(new java.awt.Color(237, 237, 237));
        txtTotal.setFocusable(false);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(254, 254, 254)
                        .addComponent(cmdVolverReportes, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(24, 24, 24)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(131, 131, 131)
                                .addComponent(jLabel3))
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(jTabbedPane1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 688, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGroup(layout.createSequentialGroup()
                                    .addComponent(jLabel4)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                    .addComponent(jdcInicio, javax.swing.GroupLayout.PREFERRED_SIZE, 154, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(18, 18, 18)
                                    .addComponent(jLabel5)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                    .addComponent(jdcFin, javax.swing.GroupLayout.PREFERRED_SIZE, 154, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(34, 34, 34)
                                    .addComponent(cmdBuscar, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                .addGroup(layout.createSequentialGroup()
                                    .addGap(109, 109, 109)
                                    .addComponent(txtComprasT, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(18, 18, 18)
                                    .addComponent(jLabel7)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addComponent(txtVentasT, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(18, 18, 18)
                                    .addComponent(jLabel6)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addComponent(txtTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE))))))
                .addContainerGap(24, Short.MAX_VALUE))
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                    .addGap(34, 34, 34)
                    .addComponent(jLabel8)
                    .addContainerGap(605, Short.MAX_VALUE)))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(27, 27, 27)
                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(jdcInicio, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jdcFin, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel5, javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(cmdBuscar, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jLabel4))
                .addGap(18, 18, 18)
                .addComponent(jTabbedPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 399, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 27, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtComprasT, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel7)
                    .addComponent(txtVentasT, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel6)
                    .addComponent(txtTotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(38, 38, 38)
                .addComponent(cmdVolverReportes, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                    .addContainerGap(545, Short.MAX_VALUE)
                    .addComponent(jLabel8)
                    .addGap(125, 125, 125)))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cmdBuscarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdBuscarActionPerformed
        Date fechaInicioDate = jdcInicio.getDate();
        Date fechaFinDate = jdcFin.getDate();
        
        if (fechaInicioDate == null) {
            JOptionPane.showMessageDialog(this, "Debes seleccionar una fecha de inicio.", "Fecha inválida", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        SimpleDateFormat fechaFormato = new SimpleDateFormat("yyyy-MM-dd");
        
        String fechaInicio = fechaFormato.format(fechaInicioDate);
        String fechaFin;
        
        if (fechaFinDate == null) {
            fechaFin = "9999-12-31";
        } else {
            // Validar que fin no sea antes que inicio
            if (fechaFinDate.before(fechaInicioDate)) {
                JOptionPane.showMessageDialog(this, "La fecha de fin no puede ser anterior a la fecha de inicio.", "Rango de fechas inválido", JOptionPane.WARNING_MESSAGE);
                return;
            }
            fechaFin = fechaFormato.format(fechaFinDate);
        }
        
        cargarVentas(fechaInicio, fechaFin);
        cargarCompras(fechaInicio, fechaFin);
        cargarMermas(fechaInicio, fechaFin);
        cargarGanancias();
    }//GEN-LAST:event_cmdBuscarActionPerformed
    private void aplicarEstiloModerno(com.toedter.calendar.JDateChooser jdc) {
            // 1. Estilo del campo de texto (limpio, fondo blanco y borde sutil)
            com.toedter.calendar.JTextFieldDateEditor editor = (com.toedter.calendar.JTextFieldDateEditor) jdc.getDateEditor();
            editor.setEditable(false);
            editor.setBackground(new java.awt.Color(255, 255, 255));
            editor.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(new java.awt.Color(200, 200, 200)),
                javax.swing.BorderFactory.createEmptyBorder(5, 5, 5, 5)
            ));

            // 2. Estilo del botón (quitar el aspecto 3D antiguo y poner color celeste)
            javax.swing.JButton boton = jdc.getCalendarButton();
            boton.setBackground(new java.awt.Color(168, 197, 227)); 
            boton.setBorder(javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)); // Botón plano
            boton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR)); // Manito al pasar el mouse
            boton.setFocusPainted(false);

            // 3. Estilo del panel interior del calendario emergente
            com.toedter.calendar.JCalendar calendario = jdc.getJCalendar();
            calendario.setBackground(java.awt.Color.WHITE);
            calendario.setDecorationBackgroundColor(new java.awt.Color(237, 237, 237));
            calendario.setDecorationBordersVisible(false); // Quitar marcos viejos
        }
    private void cmdVolverReportesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdVolverReportesActionPerformed
        InicioPage inicioPage = new InicioPage();
        inicioPage.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_cmdVolverReportesActionPerformed

    private void txtComprasTActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtComprasTActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtComprasTActionPerformed

    private void txtVentasTActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtVentasTActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtVentasTActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new ReportesPage().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton cmdBuscar;
    private javax.swing.JButton cmdVolverReportes;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JScrollPane jScrollPane7;
    private javax.swing.JScrollPane jScrollPane8;
    private javax.swing.JTabbedPane jTabbedPane1;
    private com.toedter.calendar.JDateChooser jdcFin;
    private com.toedter.calendar.JDateChooser jdcInicio;
    private javax.swing.JTable tblCompras;
    private javax.swing.JTable tblVentas;
    private javax.swing.JTextField txtComprasT;
    private javax.swing.JTextField txtTotal;
    private javax.swing.JTextField txtVentasT;
    // End of variables declaration//GEN-END:variables
}
