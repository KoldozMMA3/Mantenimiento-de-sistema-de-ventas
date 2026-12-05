package posglagerman;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public class Sesion {
    public static int idUsuario = -1;
    public static String username = null;
    public static String rol = null;

    public static final String ROL_ADMIN = "ADMIN";
    public static final String ROL_SUPERVISOR = "SUPERVISOR";
    public static final String ROL_VENDEDOR = "VENDEDOR";

    // Crea la tabla si no existe, inserta el admin por defecto y garantiza un único ADMIN principal (R33)
    public static void inicializarBD() {
        try (Connection conex = ConexionDB.getConexion();
             Statement st = conex.createStatement()) {
            
            st.execute("CREATE TABLE IF NOT EXISTS Usuario (" +
                       "id_usuario INTEGER PRIMARY KEY AUTOINCREMENT, " +
                       "username TEXT UNIQUE NOT NULL, " +
                       "password TEXT NOT NULL, " +
                       "rol TEXT NOT NULL)");
            
            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Usuario");
            if (rs.next() && rs.getInt(1) == 0) {
                st.execute("INSERT INTO Usuario (username, password, rol) VALUES ('admin', 'admin123', 'ADMIN')");
            }
            rs.close();

            // R33: Si existían múltiples cuentas ADMIN de versiones anteriores,
            // conserva únicamente al Administrador principal y convierte las demás a SUPERVISOR.
            ResultSet rsAdmins = st.executeQuery("SELECT COUNT(*) FROM Usuario WHERE UPPER(rol) = 'ADMIN'");
            int totalAdmins = rsAdmins.next() ? rsAdmins.getInt(1) : 0;
            rsAdmins.close();

            if (totalAdmins > 1) {
                st.execute(
                    "UPDATE Usuario SET rol = 'SUPERVISOR' " +
                    "WHERE UPPER(rol) = 'ADMIN' AND id_usuario <> (" +
                    "  SELECT id_usuario FROM Usuario WHERE UPPER(rol) = 'ADMIN' " +
                    "  ORDER BY CASE WHEN LOWER(username) = 'admin' THEN 0 ELSE 1 END, id_usuario ASC LIMIT 1" +
                    ")"
                );
            }
        } catch (Exception e) {
            System.err.println("Error al inicializar tabla Usuario: " + e.getMessage());
        }
    }

    public static boolean login(String user, String pass) {
        String sql = "SELECT id_usuario, rol FROM Usuario WHERE username = ? AND password = ?";
        try (Connection conex = ConexionDB.getConexion();
             PreparedStatement ps = conex.prepareStatement(sql)) {
            ps.setString(1, user);
            ps.setString(2, pass);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    idUsuario = rs.getInt("id_usuario");
                    username = user;
                    rol = rs.getString("rol");
                    return true;
                }
            }
        } catch (Exception e) {
            System.err.println("Error en login: " + e.getMessage());
        }
        return false;
    }

    public static void cerrarSesion() {
        idUsuario = -1;
        username = null;
        rol = null;
    }

    public static boolean haySesionActiva() {
        return username != null;
    }

    public static boolean esAdmin() {
        return ROL_ADMIN.equalsIgnoreCase(rol);
    }

    public static boolean esSupervisor() {
        return ROL_SUPERVISOR.equalsIgnoreCase(rol);
    }

    public static boolean esVendedor() {
        return ROL_VENDEDOR.equalsIgnoreCase(rol);
    }

    /**
     * ADMIN y SUPERVISOR tienen acceso operativo a compras, proveedores, inventario completo y reportes.
     * Solo ADMIN puede gestionar cuentas de usuario.
     */
    public static boolean tienePermisoGestionOperativa() {
        return esAdmin() || esSupervisor();
    }
}