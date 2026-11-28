/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package views.administrar_inventario;

import javax.swing.table.DefaultTableModel;
import posglagerman.ConexionDB;
import views.InicioPage;
import java.sql.*;
import javax.swing.JOptionPane;

/**
 *
 * @author conta
 */
public class HistorialStockPage extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(HistorialStockPage.class.getName());
    private javax.swing.JCheckBox chkSoloMermas;

    /**
     * Creates new form HistorialStockPage
     */
    public HistorialStockPage() {
            initComponents();

            // Evitar que cerrar esta ventana cierre el sistema
            setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
            setLocationRelativeTo(null);
            setResizable(true); 

            // R02 / R32: Barra de menú superior para exportar a Excel y filtrar solo mermas
            javax.swing.JMenuBar menuBar = new javax.swing.JMenuBar();
            javax.swing.JMenu menuOpciones = new javax.swing.JMenu("📁 Archivo");
            javax.swing.JMenuItem itemExportar = new javax.swing.JMenuItem("📥 Exportar Historial a Excel (CSV)");

            itemExportar.addActionListener(e -> exportarCSV(tblHistorial, chkSoloMermas.isSelected() ? "Historial_Mermas" : "Historial_Stock"));
            menuOpciones.add(itemExportar);
            menuBar.add(menuOpciones);

            menuBar.add(javax.swing.Box.createHorizontalGlue());
            chkSoloMermas = new javax.swing.JCheckBox("Ver solo mermas  ");
            chkSoloMermas.setOpaque(false);
            chkSoloMermas.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 13));
            chkSoloMermas.setForeground(new java.awt.Color(180, 70, 0));
            chkSoloMermas.setFocusPainted(false);
            chkSoloMermas.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            chkSoloMermas.addActionListener(e -> cargarHistorial(false));
            menuBar.add(chkSoloMermas);

            this.setJMenuBar(menuBar);

            cargarHistorial(true);
        }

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
                    for (int i = 0; i < modelo.getColumnCount(); i++) {
                        pw.print(modelo.getColumnName(i));
                        if (i < modelo.getColumnCount() - 1) pw.print(",");
                    }
                    pw.println();
                    for (int i = 0; i < modelo.getRowCount(); i++) {
                        for (int j = 0; j < modelo.getColumnCount(); j++) {
                            Object valor = modelo.getValueAt(i, j);
                            pw.print(valor != null ? valor.toString().replace(",", ".") : "");
                            if (j < modelo.getColumnCount() - 1) pw.print(",");
                        }
                        pw.println();
                    }
                    JOptionPane.showMessageDialog(this, "Historial exportado con éxito a:\n" + archivoDestino.getAbsolutePath());
                } catch (java.io.IOException e) {
                    JOptionPane.showMessageDialog(this, "Error al exportar: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    
    private void cargarHistorial(boolean mostrarMensajeVacio) {
        DefaultTableModel model = (DefaultTableModel) tblHistorial.getModel();
        model.setRowCount(0);  // limpiar tabla

        boolean soloMermas = chkSoloMermas != null && chkSoloMermas.isSelected();
        String sql =
            "SELECT p.nombre_producto AS producto, " +
            "a.cantidad_ajustada, " +
            "a.fecha_ajuste, " +
            "a.motivo_ajuste " +
            "FROM ajuste_inventario a " +
            "JOIN Producto p ON a.cod_producto = p.cod_producto " +
            (soloMermas ? "WHERE UPPER(a.motivo_ajuste) LIKE 'MERMA%' " : "") +
            "ORDER BY a.fecha_ajuste DESC";

        try (Connection con = ConexionDB.getConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                if (mostrarMensajeVacio) {
                    JOptionPane.showMessageDialog(this,
                        soloMermas ? "No hay mermas registradas aún." : "No hay ajustes de stock registrados aún.");
                }
                return;
            }
            do {
                String nombreProducto = rs.getString("producto");
                double cantidad = rs.getDouble("cantidad_ajustada");
                String fecha = rs.getString("fecha_ajuste");
                String motivo = rs.getString("motivo_ajuste");

                model.addRow(new Object[]{nombreProducto, cantidad, fecha, motivo});
            } while (rs.next());

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al cargar historial de ajustes: " + e.getMessage());
            e.printStackTrace();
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

        jPanel1 = new javax.swing.JPanel();
        jLabel39 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblHistorial = new javax.swing.JTable();
        cmdSalir = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Modificaciones de Stock");

        jLabel39.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        jLabel39.setText("Historial de Modificaciones de Stock");
        jLabel39.setToolTipText("");

        tblHistorial.setAutoCreateRowSorter(true);
        tblHistorial.setBackground(new java.awt.Color(237, 237, 237));
        tblHistorial.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblHistorial.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Producto", "Cantidad ajustada", "Fecha", "Motivo de ajuste"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblHistorial.setShowGrid(true);
        jScrollPane1.setViewportView(tblHistorial);

        cmdSalir.setBackground(new java.awt.Color(244, 168, 168));
        cmdSalir.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmdSalir.setText("Salir");
        cmdSalir.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmdSalirActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(28, 28, 28)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 742, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(30, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel39)
                        .addGap(183, 183, 183))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(cmdSalir, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap())))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel39, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 449, Short.MAX_VALUE)
                .addGap(18, 18, 18)
                .addComponent(cmdSalir, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cmdSalirActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmdSalirActionPerformed

        this.dispose();
    }//GEN-LAST:event_cmdSalirActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new HistorialStockPage().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton cmdSalir;
    private javax.swing.JLabel jLabel39;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tblHistorial;
    // End of variables declaration//GEN-END:variables
}
