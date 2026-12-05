package Utils;

import java.awt.Font;
import javax.swing.JComboBox;

/**
 * R34 (R02): Utilidad estándar para prefijos telefónicos internacionales
 * compartida entre Ventas, Compras, Proveedores y Comprobantes (Vouchers).
 */
public class PrefijoPaisUtil {

    public static final String[] PREFIJOS_PAIS = {
        "+51 Perú",
        "+56 Chile",
        "+57 Colombia",
        "+54 Argentina",
        "+591 Bolivia",
        "+593 Ecuador",
        "+52 México",
        "+55 Brasil",
        "+58 Venezuela",
        "+595 Paraguay",
        "+598 Uruguay",
        "+1 EE.UU./Canadá",
        "+34 España"
    };

    public static JComboBox<String> crearComboPrefijos() {
        JComboBox<String> combo = new JComboBox<>(PREFIJOS_PAIS);
        combo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        combo.setSelectedIndex(0); // +51 Perú por defecto
        return combo;
    }

    /**
     * Extrae solo el código numérico con '+' (ej. "+51 Perú" -> "+51").
     */
    public static String extraerCodigo(Object itemSeleccionado) {
        if (itemSeleccionado == null) {
            return "+51";
        }
        String texto = itemSeleccionado.toString().trim();
        int idxEspacio = texto.indexOf(' ');
        return idxEspacio > 0 ? texto.substring(0, idxEspacio) : texto;
    }

    /**
     * Limpia el número local dejando solo dígitos.
     */
    public static String limpiarDigitos(String numero) {
        if (numero == null) {
            return "";
        }
        return numero.replaceAll("[^0-9]", "");
    }

    /**
     * Devuelve el número con formato internacional estándar (ej. "+51 987654321"),
     * o "-" si el número local está vacío.
     */
    public static String formatearTelefonoCompleto(Object itemPrefijo, String numeroLocal) {
        String digitos = limpiarDigitos(numeroLocal);
        if (digitos.isEmpty()) {
            return "-";
        }
        return extraerCodigo(itemPrefijo) + " " + digitos;
    }

    /**
     * Valida la longitud del número local según el país seleccionado:
     * - Perú (+51): exactamente 9 dígitos.
     * - Otros países: entre 7 y 12 dígitos.
     */
    public static boolean esNumeroValido(Object itemPrefijo, String numeroLocal) {
        String digitos = limpiarDigitos(numeroLocal);
        String codigo = extraerCodigo(itemPrefijo);
        if ("+51".equals(codigo)) {
            return digitos.length() == 9;
        }
        return digitos.length() >= 7 && digitos.length() <= 12;
    }

    public static String mensajeReglaLongitud(Object itemPrefijo) {
        String codigo = extraerCodigo(itemPrefijo);
        if ("+51".equals(codigo)) {
            return "Para Perú (+51) ingresa un número válido de 9 dígitos.";
        }
        return "Para " + itemPrefijo + " ingresa un número válido de entre 7 y 12 dígitos.";
    }

    /**
     * Separa un teléfono almacenado (ej. "+56 912345678") seleccionando su prefijo en el combo
     * y devolviendo únicamente los dígitos locales para el campo de texto.
     */
    public static String separarPrefijoYNumero(String telefonoGuardado, JComboBox<String> combo) {
        if (telefonoGuardado == null || telefonoGuardado.trim().isEmpty() || "-".equals(telefonoGuardado.trim())) {
            if (combo != null && combo.getItemCount() > 0) {
                combo.setSelectedIndex(0);
            }
            return "";
        }
        String limpio = telefonoGuardado.trim();
        if (combo != null) {
            for (int i = 0; i < combo.getItemCount(); i++) {
                String cod = extraerCodigo(combo.getItemAt(i));
                if (limpio.startsWith(cod + " ") || limpio.startsWith(cod)) {
                    combo.setSelectedIndex(i);
                    return limpiarDigitos(limpio.substring(cod.length()));
                }
            }
            combo.setSelectedIndex(0);
        }
        return limpiarDigitos(limpio);
    }
}
