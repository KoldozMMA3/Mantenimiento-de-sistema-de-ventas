package views.administrar_inventario;

import views.InicioPage;
import posglagerman.ConexionDB;
import Utils.StockRenderer;
import java.sql.*;
import javax.swing.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.table.DefaultTableModel;

/**
 * @author Usuario
 */
public class AdminInvPage extends javax.swing.JFrame {
    
    private String productoSeleccionado = null;
    private boolean modoBajoStock = false;
    private javax.swing.JButton btnRegistrarMerma;
    private javax.swing.JPanel panelAlertaStock;
    private javax.swing.JLabel lblAlertaBajoStock;
    private javax.swing.JCheckBox chkBajoStock; 
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(AdminInvPage.class.getName());

    public AdminInvPage() {
        initComponents();
        setLocationRelativeTo(null);
        setResizable(false);
        
        // --- INICIO REQ 04: Búsqueda Reactiva (Live Search) ---
        txtBuscar.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                buscarProducto(); 
            }
        });
        cmdBuscar.setVisible(false);
        // --- FIN REQ 04 ---
        
        // --- INICIO REQ R35: Panel de Alerta y Filtro de Stock Mínimo reubicado y alineado con la barra de búsqueda ---
        panelAlertaStock = new javax.swing.JPanel(new java.awt.BorderLayout(10, 0));
        panelAlertaStock.setBackground(new java.awt.Color(255, 243, 243));
        panelAlertaStock.setBorder(javax.swing.BorderFactory.createCompoundBorder(
            javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 120, 120), 1, true),
            javax.swing.BorderFactory.createEmptyBorder(2, 10, 2, 10)
        ));

        lblAlertaBajoStock = new javax.swing.JLabel("Stock mínimo: verificando...");
        lblAlertaBajoStock.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        lblAlertaBajoStock.setForeground(new java.awt.Color(180, 30, 30));

        chkBajoStock = new javax.swing.JCheckBox("Solo bajo stock");
        chkBajoStock.setOpaque(false);
        chkBajoStock.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 13));
        chkBajoStock.setForeground(new java.awt.Color(180, 30, 30));
        chkBajoStock.setFocusPainted(false);
        chkBajoStock.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        chkBajoStock.addActionListener(e -> {
            modoBajoStock = chkBajoStock.isSelected();
            buscarProducto();
        });

        panelAlertaStock.add(lblAlertaBajoStock, java.awt.BorderLayout.CENTER);
        panelAlertaStock.add(chkBajoStock, java.awt.BorderLayout.EAST);

        // Posicionado en la misma fila horizontal de la barra de búsqueda, eliminando el descuadre del borde superior izquierdo
        int xAlerta = txtBuscar.getX() + txtBuscar.getWidth() + 18;
        int anchoAlerta = Math.max(380, this.getContentPane().getWidth() - xAlerta - 14);
        panelAlertaStock.setBounds(xAlerta, txtBuscar.getY() - 3, anchoAlerta, 31);
        this.getContentPane().add(panelAlertaStock);
        // --- FIN REQ R35 ---
        
        cargarProductos();
        Utils.StockRenderer renderer = new Utils.StockRenderer(4, 5); 
        tblCompra.setDefaultRenderer(Object.class, renderer);
        seleccionarProductoTabla();
        
        // Desactivar botones de edición por defecto
        cmdEditar.setEnabled(false);
        cmdEditar.setBackground(new java.awt.Color(211, 211, 211)); 
        cmdEliminar.setEnabled(false);
        cmdEliminar.setBackground(new java.awt.Color(211, 211, 211));

        // --- INICIO REQ R21 / R31: Menú Contextual para Código de Barras y Registro de Merma ---
        javax.swing.JPopupMenu popupMenu = new javax.swing.JPopupMenu();
        javax.swing.JMenuItem itemCodBarras = new javax.swing.JMenuItem("🖨️ Generar y Guardar Código de Barras");
        itemCodBarras.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
        itemCodBarras.addActionListener(e -> {
            int fila = tblCompra.getSelectedRow();
            if (fila != -1) {
                String cod = tblCompra.getValueAt(fila, 0).toString();
                String nom = tblCompra.getValueAt(fila, 1).toString();
                String prec = tblCompra.getValueAt(fila, 2).toString();
                Utils.CodigoBarrasUtil.generarYMostrar(this, cod, nom, prec);
            } else {
                javax.swing.JOptionPane.showMessageDialog(this, "Por favor, seleccione un producto de la tabla primero.");
            }
        });
        popupMenu.add(itemCodBarras);

        javax.swing.JMenuItem itemMerma = new javax.swing.JMenuItem("Registrar Merma (Caducado / Deterioro)");
        itemMerma.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
        itemMerma.addActionListener(e -> {
            if (!posglagerman.Sesion.tienePermisoGestionOperativa()) {
                JOptionPane.showMessageDialog(this, "Solo ADMIN o SUPERVISOR pueden registrar mermas.", "Acceso Restringido", JOptionPane.WARNING_MESSAGE);
                return;
            }
            abrirRegistroMerma();
        });
        popupMenu.add(itemMerma);

        tblCompra.setComponentPopupMenu(popupMenu);
        // --- FIN REQ R21 / R31 ---

        // --- INICIO REQ R31: Botón dedicado para Registro de Merma accesible desde AdminInvPage ---
        btnRegistrarMerma = new javax.swing.JButton("Registrar Merma");
        btnRegistrarMerma.setBackground(new java.awt.Color(240, 173, 78));
        btnRegistrarMerma.setForeground(java.awt.Color.BLACK);
        btnRegistrarMerma.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
        btnRegistrarMerma.setFocusPainted(false);
        btnRegistrarMerma.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnRegistrarMerma.setToolTipText("Registrar pérdida por vencimiento o deterioro descontando del stock actual");
        btnRegistrarMerma.setBounds(
            cmdHistorial.getX() + cmdHistorial.getWidth() + 30,
            cmdHistorial.getY(),
            194,
            cmdHistorial.getHeight()
        );
        btnRegistrarMerma.addActionListener(e -> abrirRegistroMerma());
        this.getContentPane().add(btnRegistrarMerma);

        // R24 / R33: Aplicar permisos según el rol activo (ADMIN y SUPERVISOR gestionan inventario; VENDEDOR solo consulta)
        aplicarPermisosPorRol();

        // Recargar inventario y permisos automáticamente al volver a la pestaña Inventario
        this.getContentPane().addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && this.getContentPane().isShowing()) {
                aplicarPermisosPorRol();
                buscarProducto();
            }
        });
        // --- FIN REQ R31 ---
    }

    private void aplicarPermisosPorRol() {
        boolean puedeGestionar = posglagerman.Sesion.tienePermisoGestionOperativa();
        java.awt.Color gris = new java.awt.Color(211, 211, 211);
        java.awt.Color celeste = new java.awt.Color(168, 197, 227);
        java.awt.Color ambar = new java.awt.Color(240, 173, 78);

        cmdAgregar.setEnabled(puedeGestionar);
        cmdAgregar.setBackground(puedeGestionar ? celeste : gris);
        cmdCategorias.setEnabled(puedeGestionar);
        cmdCategorias.setBackground(puedeGestionar ? celeste : gris);
        cmdHistorial.setEnabled(puedeGestionar);
        cmdHistorial.setBackground(puedeGestionar ? celeste : gris);
        if (btnRegistrarMerma != null) {
            btnRegistrarMerma.setEnabled(puedeGestionar);
            btnRegistrarMerma.setBackground(puedeGestionar ? ambar : gris);
        }

        boolean filaSeleccionada = tblCompra.getSelectedRow() != -1;
        boolean habilitarFila = puedeGestionar && filaSeleccionada;
        cmdEditar.setEnabled(habilitarFila);
        cmdEditar.setBackground(habilitarFila ? celeste : gris);
        cmdEliminar.setEnabled(habilitarFila);
        cmdEliminar.setBackground(habilitarFila ? celeste : gris);
    }

    private void abrirRegistroMerma() {
        String codSel = null;
        int fila = tblCompra.getSelectedRow();
        if (fila != -1) {
            codSel = tblCompra.getValueAt(fila, 0).toString();
        }
        java.awt.Window owner = javax.swing.SwingUtilities.getWindowAncestor(tblCompra);
        RegistroMermaDialog dialog = new RegistroMermaDialog(owner, codSel);
        dialog.setVisible(true);
        if (dialog.isMermaRegistrada()) {
            buscarProducto();
        }
    }

    private void cargarProductos() {
        DefaultTableModel model = (DefaultTableModel) tblCompra.getModel();
        model.setRowCount(0);
        
        String sql = 
            "SELECT p.cod_producto, p.nombre_producto, " +
            "COALESCE(c.nombre_categoria, '(Sin categoría)') AS categoria, " +
            "p.unidad_medida, p.precio_unitario_venta, p.stock_actual, p.stock_minimo " +
            "FROM Producto p " +
            "LEFT JOIN Categoria c ON c.id_categoria = p.id_categoria ";
            
        // R03: Condición SQL dinámica para el filtro de bajo stock
        if (modoBajoStock) {
            sql += "WHERE p.stock_actual <= p.stock_minimo ";
        }
        
        sql += "ORDER BY p.nombre_producto";

        try (Connection conn = ConexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String cod = rs.getString("cod_producto");
                String nombre = rs.getString("nombre_producto");
                int precio = rs.getInt("precio_unitario_venta");
                String unidad = rs.getString("unidad_medida");
                double stockAct = rs.getDouble("stock_actual");
                double stockMin = rs.getDouble("stock_minimo");
                String categoria = rs.getString("categoria");
                
                model.addRow(new Object[]{
                    cod, nombre, precio, unidad, stockAct, stockMin, categoria
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar inventario: " + e.getMessage());
        }
        actualizarResumenBajoStock();
    }

    // R35: Actualiza el aviso visible de productos con stock actual <= stock mínimo
    private void actualizarResumenBajoStock() {
        if (lblAlertaBajoStock == null || panelAlertaStock == null) {
            return;
        }
        String sql = "SELECT COUNT(*) FROM Producto WHERE stock_actual <= stock_minimo";
        try (Connection conn = ConexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int criticos = rs.next() ? rs.getInt(1) : 0;
            if (criticos > 0) {
                lblAlertaBajoStock.setText("Alerta: " + criticos + " producto(s) por agotarse");
                lblAlertaBajoStock.setForeground(new java.awt.Color(180, 30, 30));
                chkBajoStock.setForeground(new java.awt.Color(180, 30, 30));
                panelAlertaStock.setBackground(new java.awt.Color(255, 240, 240));
                panelAlertaStock.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                    javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 110, 110), 1, true),
                    javax.swing.BorderFactory.createEmptyBorder(2, 10, 2, 10)
                ));
            } else {
                lblAlertaBajoStock.setText("Stock saludable (0 productos críticos)");
                lblAlertaBajoStock.setForeground(new java.awt.Color(34, 125, 50));
                chkBajoStock.setForeground(new java.awt.Color(34, 125, 50));
                panelAlertaStock.setBackground(new java.awt.Color(238, 249, 240));
                panelAlertaStock.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                    javax.swing.BorderFactory.createLineBorder(new java.awt.Color(130, 195, 140), 1, true),
                    javax.swing.BorderFactory.createEmptyBorder(2, 10, 2, 10)
                ));
            }
        } catch (SQLException ignored) {}
    }

    private void seleccionarProductoTabla() {
        tblCompra.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int fila = tblCompra.getSelectedRow();
                if (fila != -1) {
                    productoSeleccionado = tblCompra.getValueAt(fila, 0).toString();
                    
                    // R24 / R33: Activar botones al seleccionar fila (Celeste) para ADMIN y SUPERVISOR
                    if (posglagerman.Sesion.tienePermisoGestionOperativa()) {
                        cmdEditar.setEnabled(true);
                        cmdEditar.setBackground(new java.awt.Color(168, 197, 227)); 
                        cmdEliminar.setEnabled(true);
                        cmdEliminar.setBackground(new java.awt.Color(168, 197, 227));
                    }
                }
            }
        });
    }

    private void buscarProducto() {
        String busqueda = txtBuscar.getText().trim();
        DefaultTableModel model = (DefaultTableModel) tblCompra.getModel();
        model.setRowCount(0);
        
        String sql =
            "SELECT p.cod_producto, p.nombre_producto, p.precio_unitario_venta, " +
            "p.unidad_medida, p.stock_actual, p.stock_minimo, " +
            "COALESCE(c.nombre_categoria, '(Sin categoría)') AS categoria " +
            "FROM Producto p " +
            "LEFT JOIN Categoria c ON p.id_categoria = c.id_categoria " +
            "WHERE (p.nombre_producto LIKE ? OR p.cod_producto LIKE ?) ";
            
        // R03: Condición SQL combinada con la barra de búsqueda
        if (modoBajoStock) {
            sql += "AND p.stock_actual <= p.stock_minimo ";
        }
        
        sql += "ORDER BY p.nombre_producto";

        try (Connection conn = ConexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + busqueda + "%");
            ps.setString(2, "%" + busqueda + "%");
            
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String cod       = rs.getString("cod_producto");
                    String nombre    = rs.getString("nombre_producto");
                    int precio       = rs.getInt("precio_unitario_venta");
                    String unidad    = rs.getString("unidad_medida");
                    double stockAct  = rs.getDouble("stock_actual");
                    double stockMin  = rs.getDouble("stock_minimo");
                    String categoria = rs.getString("categoria");
                    
                    model.addRow(new Object[]{
                        cod, nombre, precio, unidad, stockAct, stockMin, categoria
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al buscar: " + e.getMessage());
        }
        actualizarResumenBajoStock();
    }

    private void eliminarProducto() {
        if (productoSeleccionado == null) {
            JOptionPane.showMessageDialog(this, "Selecciona un producto primero.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "¿Seguro que deseas eliminar el producto " + productoSeleccionado + "?",
                "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        String sqlHijos1 = "DELETE FROM detalle_venta WHERE cod_producto = ?";
        String sqlHijos2 = "DELETE FROM detalle_compra WHERE cod_producto = ?";
        String sqlHijos3 = "DELETE FROM ajuste_inventario WHERE cod_producto = ?";
        String sqlPadre = "DELETE FROM Producto WHERE cod_producto = ?";

        try (Connection conn = ConexionDB.getConexion()) {
            try(PreparedStatement ps1 = conn.prepareStatement(sqlHijos1)){ ps1.setString(1, productoSeleccionado); ps1.executeUpdate(); }
            try(PreparedStatement ps2 = conn.prepareStatement(sqlHijos2)){ ps2.setString(1, productoSeleccionado); ps2.executeUpdate(); }
            try(PreparedStatement ps3 = conn.prepareStatement(sqlHijos3)){ ps3.setString(1, productoSeleccionado); ps3.executeUpdate(); }
            try(PreparedStatement ps4 = conn.prepareStatement(sqlPadre)){ 
                ps4.setString(1, productoSeleccionado); 
                ps4.executeUpdate(); 
            }
            JOptionPane.showMessageDialog(this, "Producto eliminado correctamente.");
            productoSeleccionado = null;
            cargarProductos();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al eliminar: Verifica la base de datos.");
        }
    }
    


    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    
    
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        cmdSalir1 = new javax.swing.JButton();
        jLabel39 = new javax.swing.JLabel();
        jScrollPane7 = new javax.swing.JScrollPane();
        tblCompra = new javax.swing.JTable();
        jLabel1 = new javax.swing.JLabel();
        txtBuscar = new javax.swing.JTextField();
        cmdBuscar = new javax.swing.JButton();
        cmdEditar = new javax.swing.JButton();
        cmdEliminar = new javax.swing.JButton();
        cmdAgregar = new javax.swing.JButton();
        cmdHistorial = new javax.swing.JButton();
        cmdCategorias = new javax.swing.JButton();

        cmdSalir1.setBackground(new java.awt.Color(244, 168, 168));
        cmdSalir1.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdSalir1.setText("Salir");

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Administrar inventario");
        setBackground(new java.awt.Color(250, 250, 250));

        jLabel39.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        jLabel39.setText("Administrar Inventario");
        jLabel39.setToolTipText("");

        tblCompra.setBackground(new java.awt.Color(237, 237, 237));
        tblCompra.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblCompra.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Código", "Producto", "Precio unitario venta", "Unidad de medida", "Stock actual", "Stock mínimo", "Categoría"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblCompra.setShowGrid(true);
        jScrollPane7.setViewportView(tblCompra);

        jLabel1.setText("Búsqueda de productos por nombre:");

        txtBuscar.setBackground(new java.awt.Color(237, 237, 237));
        txtBuscar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtBuscarActionPerformed(evt);
            }
        });

        cmdBuscar.setText("Buscar");
        cmdBuscar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdBuscarActionPerformed(evt);
            }
        });

        cmdEditar.setBackground(new java.awt.Color(168, 197, 227));
        cmdEditar.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdEditar.setText("Editar Producto");
        cmdEditar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdEditarActionPerformed(evt);
            }
        });

        cmdEliminar.setBackground(new java.awt.Color(168, 197, 227));
        cmdEliminar.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdEliminar.setText("Eliminar");
        cmdEliminar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdEliminarActionPerformed(evt);
            }
        });

        cmdAgregar.setBackground(new java.awt.Color(168, 197, 227));
        cmdAgregar.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdAgregar.setText("Agregar Producto");
        cmdAgregar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdAgregarActionPerformed(evt);
            }
        });

        cmdHistorial.setBackground(new java.awt.Color(168, 197, 227));
        cmdHistorial.setFont(new java.awt.Font("SansSerif", 0, 10)); // NOI18N
        cmdHistorial.setText("Historial de modificaciones de Stock");
        cmdHistorial.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdHistorialActionPerformed(evt);
            }
        });

        cmdCategorias.setBackground(new java.awt.Color(168, 197, 227));
        cmdCategorias.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdCategorias.setText("Administrar categorias");
        cmdCategorias.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdCategoriasActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane7)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jLabel39)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel1)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addComponent(txtBuscar, javax.swing.GroupLayout.PREFERRED_SIZE, 216, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addComponent(cmdBuscar, javax.swing.GroupLayout.PREFERRED_SIZE, 108, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(6, 6, 6)))
                                .addGap(0, 0, Short.MAX_VALUE)))
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(0, 121, Short.MAX_VALUE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addComponent(cmdCategorias, javax.swing.GroupLayout.PREFERRED_SIZE, 196, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(49, 49, 49)
                                .addComponent(cmdHistorial)
                                .addGap(230, 230, 230))
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addComponent(cmdAgregar, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(38, 38, 38)
                                .addComponent(cmdEditar, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(32, 32, 32)
                                .addComponent(cmdEliminar, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(121, 121, 121))))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel39, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(50, 50, 50)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel1)
                        .addComponent(cmdBuscar))
                    .addComponent(txtBuscar, javax.swing.GroupLayout.DEFAULT_SIZE, 25, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane7, javax.swing.GroupLayout.DEFAULT_SIZE, 297, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(cmdHistorial, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(cmdCategorias, javax.swing.GroupLayout.DEFAULT_SIZE, 86, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cmdEditar, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmdAgregar, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmdEliminar, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(7, 7, 7))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void txtBuscarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtBuscarActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtBuscarActionPerformed

    private void cmdBuscarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdBuscarActionPerformed
        buscarProducto();        // TODO add your handling code here:
    }//GEN-LAST:event_cmdBuscarActionPerformed

    private void cmdEditarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdEditarActionPerformed
        int fila = tblCompra.getSelectedRow();
            if (fila == -1) {
                JOptionPane.showMessageDialog(this, "Debe seleccionar un producto de la lista haciendo clic sobre él primero.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                String cod = tblCompra.getValueAt(fila, 0).toString();
                String nombre = tblCompra.getValueAt(fila, 1).toString();
                double precio = Double.parseDouble(tblCompra.getValueAt(fila, 2).toString());
                String unidad = tblCompra.getValueAt(fila, 3).toString();
                double stockAct = Double.parseDouble(tblCompra.getValueAt(fila, 4).toString());
                double stockMin = Double.parseDouble(tblCompra.getValueAt(fila, 5).toString());
                String categoria = tblCompra.getValueAt(fila, 6).toString();

                EditarProducto editar = new EditarProducto(cod, nombre, String.valueOf(precio), unidad, String.valueOf(stockAct), String.valueOf(stockMin), categoria);
                editar.setVisible(true);
                this.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Fila corrupta. No se puede editar este producto.", "Error", JOptionPane.ERROR_MESSAGE);
            }
    }//GEN-LAST:event_cmdEditarActionPerformed

    private void cmdEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdEliminarActionPerformed
        eliminarProducto();        // TODO add your handling code here:
    }//GEN-LAST:event_cmdEliminarActionPerformed

    private void cmdAgregarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdAgregarActionPerformed
        try {
                AgregarProductoPage agregarProductoPage = new AgregarProductoPage();
                agregarProductoPage.setVisible(true);
                this.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al abrir la pantalla de Agregar Producto.", "Error de Navegación", JOptionPane.ERROR_MESSAGE);
            }
    }//GEN-LAST:event_cmdAgregarActionPerformed

    private void cmdHistorialActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdHistorialActionPerformed
        try {
                HistorialStockPage historialStockPage = new HistorialStockPage();
                historialStockPage.setVisible(true);
                this.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al abrir el Historial.", "Error", JOptionPane.ERROR_MESSAGE);
            }
    }//GEN-LAST:event_cmdHistorialActionPerformed

    private void cmdCategoriasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdCategoriasActionPerformed
        try {
                AdministrarCategoriasPage administrarCategoriasPage = new AdministrarCategoriasPage();
                administrarCategoriasPage.setVisible(true);
                this.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al abrir la pantalla de Categorías.", "Error", JOptionPane.ERROR_MESSAGE);
            }
    }//GEN-LAST:event_cmdCategoriasActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        java.awt.EventQueue.invokeLater(() -> new AdminInvPage().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton cmdAgregar;
    private javax.swing.JButton cmdBuscar;
    private javax.swing.JButton cmdCategorias;
    private javax.swing.JButton cmdEditar;
    private javax.swing.JButton cmdEliminar;
    private javax.swing.JButton cmdHistorial;
    private javax.swing.JButton cmdSalir1;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel39;
    private javax.swing.JScrollPane jScrollPane7;
    private javax.swing.JTable tblCompra;
    private javax.swing.JTextField txtBuscar;
    // End of variables declaration//GEN-END:variables

}
