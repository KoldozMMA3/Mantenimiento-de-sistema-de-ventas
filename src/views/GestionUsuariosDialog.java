package views;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import posglagerman.ConexionDB;
import posglagerman.Sesion;

public class GestionUsuariosDialog extends JDialog {
    private static final String MASCARA_PASSWORD = "\u2022\u2022\u2022\u2022\u2022\u2022";

    private JTable tablaUsuarios;
    private JTextField txtUser;
    private JPasswordField txtPass;
    private JComboBox<String> cmbRol;
    private JCheckBox chkMostrarPass;
    private char echoCharOriginal;
    private final List<String> passwordsReales = new ArrayList<>();
    private boolean accesoPermitido = false;

    public GestionUsuariosDialog(Frame parent) {
        super(parent, "Gestión de Usuarios", true);

        // R27 / R33: Acceso exclusivo para el Administrador único (SUPERVISOR y VENDEDOR bloqueados)
        if (!Sesion.esAdmin()) {
            JOptionPane.showMessageDialog(
                parent,
                "Acceso denegado. Este módulo es exclusivo para el Administrador principal (rol ADMIN).",
                "Acceso Restringido",
                JOptionPane.ERROR_MESSAGE
            );
            return;
        }
        accesoPermitido = true;

        setSize(740, 460);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(250, 250, 250));

        // 0. Panel Norte (Opción de seguridad para revelar contraseñas - R27 / Info roles - R33)
        JPanel panelNorte = new JPanel(new BorderLayout(5, 4));
        panelNorte.setBackground(new Color(250, 250, 250));
        panelNorte.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));

        JPanel panelTitulos = new JPanel(new GridLayout(2, 1));
        panelTitulos.setOpaque(false);
        JLabel lblTitulo = new JLabel("Cuentas registradas en el sistema");
        lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblTitulo.setForeground(new Color(40, 40, 40));

        JLabel lblRolesInfo = new JLabel("ADMIN (único) | SUPERVISOR (compras, inventario y reportes) | VENDEDOR (ventas e inventario)");
        lblRolesInfo.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblRolesInfo.setForeground(new Color(95, 95, 95));
        panelTitulos.add(lblTitulo);
        panelTitulos.add(lblRolesInfo);

        chkMostrarPass = new JCheckBox("Mostrar contraseñas");
        chkMostrarPass.setBackground(new Color(250, 250, 250));
        chkMostrarPass.setFont(new Font("SansSerif", Font.BOLD, 13));
        chkMostrarPass.setFocusPainted(false);
        chkMostrarPass.setCursor(new Cursor(Cursor.HAND_CURSOR));
        chkMostrarPass.addActionListener(e -> actualizarVisibilidadContrasenas());

        panelNorte.add(panelTitulos, BorderLayout.WEST);
        panelNorte.add(chkMostrarPass, BorderLayout.EAST);
        add(panelNorte, BorderLayout.NORTH);

        // 1. Tabla Central (con columna Contraseña - R27)
        tablaUsuarios = new JTable();
        tablaUsuarios.setModel(new DefaultTableModel(new Object[]{"ID", "Usuario", "Contraseña", "Rol"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        });
        tablaUsuarios.setRowHeight(25);
        tablaUsuarios.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaUsuarios.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));
        tablaUsuarios.getTableHeader().setBackground(new Color(168, 197, 227));
        tablaUsuarios.getColumnModel().getColumn(0).setPreferredWidth(50);
        tablaUsuarios.getColumnModel().getColumn(0).setMaxWidth(70);

        // R28: Al seleccionar una fila, cargar sus datos en el formulario para edición
        tablaUsuarios.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarFilaSeleccionadaEnFormulario();
            }
        });

        JScrollPane scrollPane = new JScrollPane(tablaUsuarios);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));
        add(scrollPane, BorderLayout.CENTER);

        // 2. Panel Sur (Formulario y Botones)
        JPanel panelSur = new JPanel(new GridBagLayout());
        panelSur.setBackground(new Color(230, 235, 240));
        panelSur.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        panelSur.add(new JLabel("Usuario:"), gbc);
        
        txtUser = new JTextField(12);
        gbc.gridx = 1;
        panelSur.add(txtUser, gbc);

        gbc.gridx = 2;
        panelSur.add(new JLabel("Contraseña:"), gbc);
        
        txtPass = new JPasswordField(12);
        echoCharOriginal = txtPass.getEchoChar();
        gbc.gridx = 3;
        panelSur.add(txtPass, gbc);

        gbc.gridx = 4;
        panelSur.add(new JLabel("Rol:"), gbc);
        
        cmbRol = new JComboBox<>(new String[]{Sesion.ROL_VENDEDOR, Sesion.ROL_SUPERVISOR, Sesion.ROL_ADMIN});
        gbc.gridx = 5;
        panelSur.add(cmbRol, gbc);

        // Botones (R28: se añade Guardar Cambios y Limpiar)
        JPanel panelBotones = new JPanel(new GridLayout(1, 4, 8, 0));
        panelBotones.setOpaque(false);

        JButton btnAgregar = new JButton("Agregar Usuario");
        btnAgregar.setBackground(new Color(40, 167, 69));
        btnAgregar.setForeground(Color.WHITE);
        btnAgregar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAgregar.addActionListener(e -> agregarUsuario());

        JButton btnEditar = new JButton("Guardar Cambios");
        btnEditar.setBackground(new Color(168, 197, 227));
        btnEditar.setForeground(Color.BLACK);
        btnEditar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnEditar.addActionListener(e -> editarUsuario());

        JButton btnEliminar = new JButton("Eliminar Seleccionado");
        btnEliminar.setBackground(new Color(244, 168, 168));
        btnEliminar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnEliminar.addActionListener(e -> eliminarUsuario());

        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.setBackground(new Color(220, 220, 220));
        btnLimpiar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLimpiar.addActionListener(e -> limpiarFormulario());

        panelBotones.add(btnAgregar);
        panelBotones.add(btnEditar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnLimpiar);

        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 6;
        panelSur.add(panelBotones, gbc);

        add(panelSur, BorderLayout.SOUTH);

        // Cargar datos al iniciar
        cargarUsuarios();
    }

    @Override
    public void setVisible(boolean b) {
        if (b && !accesoPermitido) {
            dispose();
            return;
        }
        super.setVisible(b);
    }

    private void actualizarVisibilidadContrasenas() {
        DefaultTableModel model = (DefaultTableModel) tablaUsuarios.getModel();
        boolean mostrar = chkMostrarPass.isSelected();
        for (int i = 0; i < model.getRowCount() && i < passwordsReales.size(); i++) {
            model.setValueAt(mostrar ? passwordsReales.get(i) : MASCARA_PASSWORD, i, 2);
        }
        if (txtPass != null) {
            txtPass.setEchoChar(mostrar ? (char) 0 : echoCharOriginal);
        }
    }

    private void cargarFilaSeleccionadaEnFormulario() {
        int fila = tablaUsuarios.getSelectedRow();
        if (fila == -1 || fila >= passwordsReales.size()) {
            return;
        }
        txtUser.setText(String.valueOf(tablaUsuarios.getValueAt(fila, 1)));
        txtPass.setText(passwordsReales.get(fila));
        cmbRol.setSelectedItem(String.valueOf(tablaUsuarios.getValueAt(fila, 3)));
    }

    private void limpiarFormulario() {
        tablaUsuarios.clearSelection();
        txtUser.setText("");
        txtPass.setText("");
        cmbRol.setSelectedItem("VENDEDOR");
    }

    private void cargarUsuarios() {
        DefaultTableModel model = (DefaultTableModel) tablaUsuarios.getModel();
        model.setRowCount(0);
        passwordsReales.clear();
        boolean mostrar = chkMostrarPass != null && chkMostrarPass.isSelected();

        try (Connection con = ConexionDB.getConexion();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id_usuario, username, password, rol FROM Usuario ORDER BY id_usuario")) {
            while (rs.next()) {
                String pass = rs.getString("password");
                passwordsReales.add(pass != null ? pass : "");
                model.addRow(new Object[]{
                    rs.getInt("id_usuario"),
                    rs.getString("username"),
                    mostrar ? (pass != null ? pass : "") : MASCARA_PASSWORD,
                    rs.getString("rol")
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar usuarios.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean existeOtroAdministrador(Connection con, int idExcluir) throws Exception {
        String sql = "SELECT COUNT(*) FROM Usuario WHERE UPPER(rol) = 'ADMIN' AND id_usuario <> ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private void agregarUsuario() {
        String u = txtUser.getText().trim();
        String p = new String(txtPass.getPassword());
        String r = cmbRol.getSelectedItem().toString();

        if (u.isEmpty() || p.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Usuario y contraseña son obligatorios.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try (Connection con = ConexionDB.getConexion()) {
            // R33: Limitar el sistema a una única cuenta con rol ADMIN principal
            if (Sesion.ROL_ADMIN.equalsIgnoreCase(r) && existeOtroAdministrador(con, -1)) {
                JOptionPane.showMessageDialog(
                    this,
                    "Solo puede existir una única cuenta con rol ADMIN en el sistema.\n" +
                    "Para delegar acceso a reportes, compras e inventario sin gestión de usuarios, asigna el rol SUPERVISOR.",
                    "Administrador Único",
                    JOptionPane.WARNING_MESSAGE
                );
                cmbRol.setSelectedItem(Sesion.ROL_SUPERVISOR);
                return;
            }

            try (PreparedStatement ps = con.prepareStatement("INSERT INTO Usuario (username, password, rol) VALUES (?, ?, ?)")) {
                ps.setString(1, u);
                ps.setString(2, p);
                ps.setString(3, r);
                ps.executeUpdate();
            }

            limpiarFormulario();
            cargarUsuarios();
            JOptionPane.showMessageDialog(this, "Usuario agregado exitosamente.");
        } catch (Exception e) {
            String msg = (e.getMessage() != null && e.getMessage().toUpperCase().contains("UNIQUE"))
                ? "El nombre de usuario ya existe."
                : "Error al agregar usuario: " + e.getMessage();
            JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void editarUsuario() {
        int fila = tablaUsuarios.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario de la tabla para editar.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = (int) tablaUsuarios.getValueAt(fila, 0);
        String usuarioOriginal = String.valueOf(tablaUsuarios.getValueAt(fila, 1));
        String rolOriginal = String.valueOf(tablaUsuarios.getValueAt(fila, 3));
        String nuevoUsuario = txtUser.getText().trim();
        String nuevaPass = new String(txtPass.getPassword());
        String nuevoRol = cmbRol.getSelectedItem().toString();
        boolean esAdminPrincipal = (id == 1) || "admin".equalsIgnoreCase(usuarioOriginal) || Sesion.ROL_ADMIN.equalsIgnoreCase(rolOriginal);

        if (nuevoUsuario.isEmpty() || nuevaPass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Usuario y contraseña son obligatorios.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // R28: Impedir que el administrador conectado se quite a sí mismo el rol ADMIN
        if (id == Sesion.idUsuario && !Sesion.ROL_ADMIN.equalsIgnoreCase(nuevoRol)) {
            JOptionPane.showMessageDialog(
                this,
                "No puedes quitarte a ti mismo el rol ADMIN mientras estás conectado.",
                "Acción Denegada",
                JOptionPane.ERROR_MESSAGE
            );
            cmbRol.setSelectedItem(Sesion.ROL_ADMIN);
            return;
        }

        // R28 / R33: Impedir degradar la cuenta del administrador principal
        if (esAdminPrincipal && !Sesion.ROL_ADMIN.equalsIgnoreCase(nuevoRol)) {
            JOptionPane.showMessageDialog(
                this,
                "No se puede quitar el rol ADMIN a la cuenta del administrador principal.",
                "Acción Denegada",
                JOptionPane.ERROR_MESSAGE
            );
            cmbRol.setSelectedItem(Sesion.ROL_ADMIN);
            return;
        }

        try (Connection con = ConexionDB.getConexion()) {
            // R33: Impedir asignar rol ADMIN a una segunda cuenta
            if (Sesion.ROL_ADMIN.equalsIgnoreCase(nuevoRol) && existeOtroAdministrador(con, id)) {
                JOptionPane.showMessageDialog(
                    this,
                    "Ya existe una cuenta con rol ADMIN principal. Solo se permite un único Administrador en el sistema.\n" +
                    "Usa el rol SUPERVISOR para otorgar permisos de compras, inventario y reportes.",
                    "Administrador Único",
                    JOptionPane.WARNING_MESSAGE
                );
                cmbRol.setSelectedItem(rolOriginal);
                return;
            }

            try (PreparedStatement ps = con.prepareStatement("UPDATE Usuario SET username = ?, password = ?, rol = ? WHERE id_usuario = ?")) {
                ps.setString(1, nuevoUsuario);
                ps.setString(2, nuevaPass);
                ps.setString(3, nuevoRol);
                ps.setInt(4, id);
                int filas = ps.executeUpdate();

                if (filas > 0) {
                    if (id == Sesion.idUsuario) {
                        Sesion.username = nuevoUsuario;
                    }
                    limpiarFormulario();
                    cargarUsuarios();
                    JOptionPane.showMessageDialog(this, "Usuario actualizado exitosamente.");
                } else {
                    JOptionPane.showMessageDialog(this, "No se encontró el usuario seleccionado.", "Advertencia", JOptionPane.WARNING_MESSAGE);
                }
            }
        } catch (Exception e) {
            String msg = (e.getMessage() != null && e.getMessage().toUpperCase().contains("UNIQUE"))
                ? "El nombre de usuario '" + nuevoUsuario + "' ya está registrado en otra cuenta."
                : "Error al actualizar usuario: " + e.getMessage();
            JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarUsuario() {
        int fila = tablaUsuarios.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario de la tabla para eliminar.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = (int) tablaUsuarios.getValueAt(fila, 0);
        String nombre = (String) tablaUsuarios.getValueAt(fila, 1);

        // Evitar que el usuario se borre a sí mismo
        if (id == Sesion.idUsuario) {
            JOptionPane.showMessageDialog(this, "No puedes eliminar tu propia cuenta mientras estás conectado.", "Acción Denegada", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Evitar eliminar la cuenta del administrador principal (admin)
        if (id == 1 || "admin".equalsIgnoreCase(nombre)) {
            JOptionPane.showMessageDialog(this, "No se puede eliminar la cuenta del administrador principal.", "Acción Denegada", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this, "¿Seguro que deseas eliminar al usuario " + nombre + "?", "Confirmar Eliminación", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection con = ConexionDB.getConexion();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM Usuario WHERE id_usuario = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                limpiarFormulario();
                cargarUsuarios();
                JOptionPane.showMessageDialog(this, "Usuario eliminado correctamente.");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error al eliminar usuario.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}