package views;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;
import Utils.PrefijoPaisUtil;

public class PasarelaPagoDialog extends JDialog {

    private final long totalVenta;
    private boolean pagoConfirmado = false;
    private String resumenPagoTicket = "";

    // Variables para guardar en la Base de Datos SQLite
    private String metodoPagoBD = "EFECTIVO";
    private long montoPagadoBD = 0;
    private long montoEfectivoBD = 0;
    private long montoDigitalBD = 0;
    private long vueltoBD = 0;
    private String dniClienteBD = "-";
    private String celularClienteBD = "-";
    private String detalleBilletesBD = "-";

    // Denominaciones de billetes peruanos
    private final int[] denominaciones = {10, 20, 50, 100, 200};
    private final String[] archivosImagen = {
        "billete_10s.jpg", "billete_20s.jpg", "billete_50s.jpg", "billete_100s.jpg", "billete_200s.jpg"
    };
    private final Map<Integer, Integer> conteoBilletes = new LinkedHashMap<>();
    private final Map<Integer, JLabel> etiquetasContador = new LinkedHashMap<>();

    // Componentes Efectivo
    private JTextField txtMonedasExtra;
    private JComboBox<String> cmbPrefijoEfectivo;
    private JTextField txtCelularEfectivo;
    private JCheckBox chkIncluirTelEfectivo;
    private JLabel lblMontoRecibido;
    private JLabel lblVuelto;
    private JLabel lblDetalleBilletes;

    // Componentes Yape / Plin
    private JRadioButton rbEfectivo;
    private JRadioButton rbYape;
    private JRadioButton rbPlin;
    private JRadioButton rbMixto;
    private JPanel panelContenedorModos;
    private CardLayout cardLayout;
    private JTextField txtDni;
    private JComboBox<String> cmbPrefijoDigital;
    private JTextField txtCelular;
    private JCheckBox chkIncluirTelDigital;
    private JTextField txtMontoDigital;

    // Componentes Pago Mixto (R30)
    private final Map<Integer, Integer> conteoBilletesMixto = new LinkedHashMap<>();
    private final Map<Integer, JLabel> etiquetasContadorMixto = new LinkedHashMap<>();
    private JTextField txtMonedasExtraMixto;
    private JComboBox<String> cmbBilleteraMixto;
    private JTextField txtDniMixto;
    private JComboBox<String> cmbPrefijoMixto;
    private JTextField txtCelularMixto;
    private JCheckBox chkIncluirTelMixto;
    private JTextField txtMontoDigitalMixto;
    private JLabel lblDetalleBilletesMixto;
    private JLabel lblEfectivoMixto;
    private JLabel lblDigitalMixto;
    private JLabel lblSumaMixto;
    private JLabel lblVueltoMixto;
    private boolean montoDigitalMixtoEditado = false;

    public PasarelaPagoDialog(Frame parent, long totalVenta) {
        super(parent, "Pasarela de Pago - Verdulería Glagerman", true);
        this.totalVenta = totalVenta;
        for (int den : denominaciones) {
            conteoBilletes.put(den, 0);
            conteoBilletesMixto.put(den, 0);
        }
        construirInterfaz();
        actualizarCalculoEfectivo();
        actualizarCalculoMixto();
    }

    private void construirInterfaz() {
        // Permite redimensionar y maximizar la ventana libremente
        setSize(940, 660);
        setMinimumSize(new Dimension(820, 580));
        setLocationRelativeTo(getParent());
        setResizable(true);
        getContentPane().setBackground(new Color(250, 250, 250));
        setLayout(new BorderLayout(10, 10));

        // 1. CABECERA EN DOS FILAS SEPARADAS (Evita que las letras choquen)
        JPanel panelNorte = new JPanel(new GridLayout(2, 1, 5, 8));
        panelNorte.setBackground(new Color(230, 235, 240));
        panelNorte.setBorder(new EmptyBorder(12, 20, 12, 20));

        JLabel lblTituloTotal = new JLabel("TOTAL A COBRAR: S/ " + totalVenta, SwingConstants.CENTER);
        lblTituloTotal.setFont(new Font("Segoe UI", Font.BOLD, 26));
        lblTituloTotal.setForeground(new Color(22, 54, 92));

        JPanel panelMetodos = new JPanel(new FlowLayout(FlowLayout.CENTER, 25, 0));
        panelMetodos.setOpaque(false);

        JLabel lblMetodo = new JLabel("Seleccione Método de Pago:");
        lblMetodo.setFont(new Font("Segoe UI", Font.BOLD, 15));

        rbEfectivo = new JRadioButton("Efectivo (Billetes)", true);
        rbYape = new JRadioButton("Yape");
        rbPlin = new JRadioButton("Plin");
        rbMixto = new JRadioButton("Pago Mixto (Efectivo + Yape/Plin)");

        Font fontRadio = new Font("Segoe UI", Font.BOLD, 15);
        rbEfectivo.setFont(fontRadio);
        rbYape.setFont(fontRadio);
        rbPlin.setFont(fontRadio);
        rbMixto.setFont(fontRadio);
        rbEfectivo.setOpaque(false);
        rbYape.setOpaque(false);
        rbPlin.setOpaque(false);
        rbMixto.setOpaque(false);
        rbEfectivo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        rbYape.setCursor(new Cursor(Cursor.HAND_CURSOR));
        rbPlin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        rbMixto.setCursor(new Cursor(Cursor.HAND_CURSOR));

        ButtonGroup grupoMetodo = new ButtonGroup();
        grupoMetodo.add(rbEfectivo);
        grupoMetodo.add(rbYape);
        grupoMetodo.add(rbPlin);
        grupoMetodo.add(rbMixto);

        panelMetodos.add(lblMetodo);
        panelMetodos.add(rbEfectivo);
        panelMetodos.add(rbYape);
        panelMetodos.add(rbPlin);
        panelMetodos.add(rbMixto);

        panelNorte.add(lblTituloTotal);
        panelNorte.add(panelMetodos);
        add(panelNorte, BorderLayout.NORTH);

        // 2. CONTENEDOR CENTRAL ADAPTABLE
        cardLayout = new CardLayout();
        panelContenedorModos = new JPanel(cardLayout);
        panelContenedorModos.setBorder(new EmptyBorder(5, 15, 5, 15));
        panelContenedorModos.setBackground(new Color(250, 250, 250));

        panelContenedorModos.add(crearPanelEfectivo(), "EFECTIVO");
        panelContenedorModos.add(crearPanelDigital(), "DIGITAL");
        panelContenedorModos.add(crearPanelMixto(), "MIXTO");

        rbEfectivo.addActionListener(e -> cardLayout.show(panelContenedorModos, "EFECTIVO"));
        rbYape.addActionListener(e -> cardLayout.show(panelContenedorModos, "DIGITAL"));
        rbPlin.addActionListener(e -> cardLayout.show(panelContenedorModos, "DIGITAL"));
        rbMixto.addActionListener(e -> {
            cardLayout.show(panelContenedorModos, "MIXTO");
            actualizarCalculoMixto();
        });

        add(panelContenedorModos, BorderLayout.CENTER);

        // 3. PIE DE PÁGINA: Botones Confirmar y Cancelar
        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 12));
        panelSur.setBackground(new Color(230, 235, 240));

        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnCancelar.setBackground(new Color(244, 168, 168));
        btnCancelar.setPreferredSize(new Dimension(150, 45));
        btnCancelar.addActionListener(e -> dispose());

        JButton btnConfirmar = new JButton("Confirmar Pago y Generar Ticket");
        btnConfirmar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnConfirmar.setBackground(new Color(40, 167, 69));
        btnConfirmar.setForeground(Color.WHITE);
        btnConfirmar.setPreferredSize(new Dimension(280, 45));
        btnConfirmar.addActionListener(e -> validarYConfirmarPago());

        panelSur.add(btnCancelar);
        panelSur.add(btnConfirmar);
        add(panelSur, BorderLayout.SOUTH);
    }

    private JPanel crearPanelEfectivo() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(250, 250, 250));

        JLabel lblInstruccion = new JLabel(
            "Haz clic en cada billete para sumarlo al pago. Usa el botón '[-] Quitar' (o clic derecho) si te equivocaste:"
        );
        lblInstruccion.setFont(new Font("Segoe UI", Font.BOLD, 14));
        panel.add(lblInstruccion, BorderLayout.NORTH);

        // Grilla responsiva de los 5 billetes
        JPanel panelBilletes = new JPanel(new GridLayout(1, 5, 12, 12));
        panelBilletes.setBackground(new Color(250, 250, 250));

        for (int i = 0; i < denominaciones.length; i++) {
            final int valor = denominaciones[i];
            final String nombreImg = archivosImagen[i];

            JPanel tarjetaBillete = new JPanel(new BorderLayout(5, 5));
            tarjetaBillete.setBackground(Color.WHITE);
            tarjetaBillete.setBorder(new LineBorder(new Color(180, 180, 180), 1, true));

            JButton btnBillete = new JButton();
            btnBillete.setLayout(new BorderLayout(0, 5));
            btnBillete.setBackground(new Color(245, 250, 255));
            btnBillete.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnBillete.setFocusPainted(false);
            btnBillete.setToolTipText("Clic izquierdo: Sumar S/ " + valor + " | Clic derecho: Quitar 1 billete");

            ImageIcon icono = cargarImagenBillete(nombreImg, 145, 80);
            JLabel lblImg = new JLabel();
            lblImg.setHorizontalAlignment(SwingConstants.CENTER);
            if (icono != null) {
                lblImg.setIcon(icono);
            } else {
                lblImg.setText("S/ " + valor);
                lblImg.setFont(new Font("Segoe UI", Font.BOLD, 22));
            }

            JLabel lblValorTitulo = new JLabel("+ S/ " + valor + " Soles", SwingConstants.CENTER);
            lblValorTitulo.setFont(new Font("Segoe UI", Font.BOLD, 15));
            lblValorTitulo.setForeground(new Color(22, 54, 92));
            lblValorTitulo.setBorder(new EmptyBorder(5, 0, 0, 0));

            btnBillete.add(lblValorTitulo, BorderLayout.NORTH);
            btnBillete.add(lblImg, BorderLayout.CENTER);

            btnBillete.addActionListener(e -> modificarBillete(valor, 1));
            btnBillete.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e)) {
                        modificarBillete(valor, -1);
                    }
                }
            });

            JPanel panelControlBillete = new JPanel(new BorderLayout(4, 4));
            panelControlBillete.setBackground(Color.WHITE);
            panelControlBillete.setBorder(new EmptyBorder(6, 6, 6, 6));

            JLabel lblCantidad = new JLabel("Recibidos: 0", SwingConstants.CENTER);
            lblCantidad.setFont(new Font("Segoe UI", Font.BOLD, 13));
            etiquetasContador.put(valor, lblCantidad);

            JButton btnRestar = new JButton("[-] Quitar S/ " + valor);
            btnRestar.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnRestar.setBackground(new Color(255, 220, 220));
            btnRestar.setForeground(new Color(180, 0, 0));
            btnRestar.setFocusPainted(false);
            btnRestar.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnRestar.addActionListener(e -> modificarBillete(valor, -1));

            panelControlBillete.add(lblCantidad, BorderLayout.NORTH);
            panelControlBillete.add(btnRestar, BorderLayout.SOUTH);

            tarjetaBillete.add(btnBillete, BorderLayout.CENTER);
            tarjetaBillete.add(panelControlBillete, BorderLayout.SOUTH);
            panelBilletes.add(tarjetaBillete);
        }

        panel.add(panelBilletes, BorderLayout.CENTER);

        // Panel inferior de resumen de Efectivo, Teléfono Opcional y Vuelto
        JPanel panelResumen = new JPanel(new GridLayout(5, 1, 5, 5));
        panelResumen.setBackground(Color.WHITE);
        panelResumen.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(168, 197, 227), 2),
            new EmptyBorder(10, 18, 10, 18)
        ));

        JPanel filaMonedas = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaMonedas.setOpaque(false);
        JLabel lblMonedas = new JLabel("Sencillo / Monedas adicionales (S/):");
        lblMonedas.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        filaMonedas.add(lblMonedas);

        txtMonedasExtra = new JTextField("0", 6);
        txtMonedasExtra.setFont(new Font("Segoe UI", Font.BOLD, 14));
        txtMonedasExtra.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar())) e.consume();
            }
            @Override
            public void keyReleased(KeyEvent e) {
                actualizarCalculoEfectivo();
            }
        });

        JButton btnReiniciarBilletes = new JButton("Reiniciar todos los billetes a 0");
        btnReiniciarBilletes.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnReiniciarBilletes.setBackground(new Color(230, 230, 230));
        btnReiniciarBilletes.addActionListener(e -> {
            for (int den : denominaciones) conteoBilletes.put(den, 0);
            for (int den : denominaciones) etiquetasContador.get(den).setText("Recibidos: 0");
            txtMonedasExtra.setText("0");
            actualizarCalculoEfectivo();
        });
        filaMonedas.add(txtMonedasExtra);
        filaMonedas.add(btnReiniciarBilletes);

        // R34: Teléfono opcional del cliente con selector de código de país y opción de incluir en voucher
        JPanel filaTelefonoEfectivo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filaTelefonoEfectivo.setOpaque(false);
        JLabel lblTelEf = new JLabel("Teléfono cliente (opcional):");
        lblTelEf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cmbPrefijoEfectivo = PrefijoPaisUtil.crearComboPrefijos();
        txtCelularEfectivo = new JTextField(12);
        txtCelularEfectivo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtCelularEfectivo.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar()) || txtCelularEfectivo.getText().length() >= 12) {
                    e.consume();
                }
            }
        });
        chkIncluirTelEfectivo = new JCheckBox("Incluir teléfono en voucher", true);
        chkIncluirTelEfectivo.setOpaque(false);
        chkIncluirTelEfectivo.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        filaTelefonoEfectivo.add(lblTelEf);
        filaTelefonoEfectivo.add(cmbPrefijoEfectivo);
        filaTelefonoEfectivo.add(txtCelularEfectivo);
        filaTelefonoEfectivo.add(chkIncluirTelEfectivo);

        lblDetalleBilletes = new JLabel("Billetes recibidos: Ninguno");
        lblDetalleBilletes.setFont(new Font("Segoe UI", Font.ITALIC, 14));

        lblMontoRecibido = new JLabel("EFECTIVO TOTAL RECIBIDO: S/ 0");
        lblMontoRecibido.setFont(new Font("Segoe UI", Font.BOLD, 18));

        lblVuelto = new JLabel("VUELTO A ENTREGAR (SACAR DE CAJA): S/ 0");
        lblVuelto.setFont(new Font("Segoe UI", Font.BOLD, 20));

        panelResumen.add(filaMonedas);
        panelResumen.add(filaTelefonoEfectivo);
        panelResumen.add(lblDetalleBilletes);
        panelResumen.add(lblMontoRecibido);
        panelResumen.add(lblVuelto);

        panel.add(panelResumen, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearPanelDigital() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new LineBorder(new Color(168, 197, 227), 2));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 12, 12, 12);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel lblInfo = new JLabel("Registro de Pago por Billetera Digital (Yape / Plin)");
        lblInfo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblInfo.setForeground(new Color(114, 28, 142));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(lblInfo, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1; gbc.gridx = 0;
        JLabel lbl1 = new JLabel("DNI del Cliente (8 dígitos):");
        lbl1.setFont(new Font("Segoe UI", Font.BOLD, 15));
        panel.add(lbl1, gbc);

        txtDni = new JTextField(15);
        txtDni.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        txtDni.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar()) || txtDni.getText().length() >= 8) {
                    e.consume();
                }
            }
        });
        gbc.gridx = 1;
        panel.add(txtDni, gbc);

        gbc.gridy = 2; gbc.gridx = 0;
        JLabel lbl2 = new JLabel("Número de Celular:");
        lbl2.setFont(new Font("Segoe UI", Font.BOLD, 15));
        panel.add(lbl2, gbc);

        JPanel panelTelDigital = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panelTelDigital.setOpaque(false);
        cmbPrefijoDigital = PrefijoPaisUtil.crearComboPrefijos();
        cmbPrefijoDigital.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtCelular = new JTextField(12);
        txtCelular.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        txtCelular.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar()) || txtCelular.getText().length() >= 12) {
                    e.consume();
                }
            }
        });
        panelTelDigital.add(cmbPrefijoDigital);
        panelTelDigital.add(txtCelular);
        gbc.gridx = 1;
        panel.add(panelTelDigital, gbc);

        gbc.gridy = 3; gbc.gridx = 0;
        JLabel lbl3 = new JLabel("Monto Pagado (S/):");
        lbl3.setFont(new Font("Segoe UI", Font.BOLD, 15));
        panel.add(lbl3, gbc);

        txtMontoDigital = new JTextField(String.valueOf(totalVenta), 15);
        txtMontoDigital.setFont(new Font("Segoe UI", Font.BOLD, 16));
        txtMontoDigital.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar())) e.consume();
            }
        });
        gbc.gridx = 1;
        panel.add(txtMontoDigital, gbc);

        gbc.gridy = 4; gbc.gridx = 0; gbc.gridwidth = 2;
        chkIncluirTelDigital = new JCheckBox("Incluir número de teléfono en el comprobante (voucher)", true);
        chkIncluirTelDigital.setOpaque(false);
        chkIncluirTelDigital.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        panel.add(chkIncluirTelDigital, gbc);

        return panel;
    }

    // --- R30: Panel de Pago Mixto (Efectivo + Yape/Plin) ---
    private JPanel crearPanelMixto() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(new Color(250, 250, 250));

        // 1. Parte Superior: Selección de Billetes y Monedas (Efectivo)
        JPanel panelEfectivoParte = new JPanel(new BorderLayout(6, 6));
        panelEfectivoParte.setBackground(Color.WHITE);
        panelEfectivoParte.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(168, 197, 227), 1, true),
            new EmptyBorder(8, 10, 8, 10)
        ));

        JLabel lblParte1 = new JLabel("1) Parte en Efectivo — Haz clic en los billetes entregados (clic derecho o '[-] Quitar' para restar):");
        lblParte1.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblParte1.setForeground(new Color(22, 54, 92));
        panelEfectivoParte.add(lblParte1, BorderLayout.NORTH);

        JPanel panelBilletesMixto = new JPanel(new GridLayout(1, 5, 8, 8));
        panelBilletesMixto.setBackground(Color.WHITE);

        for (int i = 0; i < denominaciones.length; i++) {
            final int valor = denominaciones[i];
            final String nombreImg = archivosImagen[i];

            JPanel tarjeta = new JPanel(new BorderLayout(3, 3));
            tarjeta.setBackground(Color.WHITE);
            tarjeta.setBorder(new LineBorder(new Color(190, 190, 190), 1, true));

            JButton btnBillete = new JButton();
            btnBillete.setLayout(new BorderLayout(0, 2));
            btnBillete.setBackground(new Color(245, 250, 255));
            btnBillete.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnBillete.setFocusPainted(false);
            btnBillete.setToolTipText("Clic izquierdo: +S/ " + valor + " | Clic derecho: -1 billete");

            ImageIcon icono = cargarImagenBillete(nombreImg, 115, 58);
            JLabel lblImg = new JLabel();
            lblImg.setHorizontalAlignment(SwingConstants.CENTER);
            if (icono != null) {
                lblImg.setIcon(icono);
            } else {
                lblImg.setText("S/ " + valor);
                lblImg.setFont(new Font("Segoe UI", Font.BOLD, 18));
            }

            JLabel lblVal = new JLabel("+ S/ " + valor, SwingConstants.CENTER);
            lblVal.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lblVal.setForeground(new Color(22, 54, 92));

            btnBillete.add(lblVal, BorderLayout.NORTH);
            btnBillete.add(lblImg, BorderLayout.CENTER);
            btnBillete.addActionListener(e -> modificarBilleteMixto(valor, 1));
            btnBillete.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e)) {
                        modificarBilleteMixto(valor, -1);
                    }
                }
            });

            JPanel panelCtrl = new JPanel(new BorderLayout(2, 2));
            panelCtrl.setBackground(Color.WHITE);
            panelCtrl.setBorder(new EmptyBorder(3, 4, 3, 4));

            JLabel lblCant = new JLabel("Recibidos: 0", SwingConstants.CENTER);
            lblCant.setFont(new Font("Segoe UI", Font.BOLD, 12));
            etiquetasContadorMixto.put(valor, lblCant);

            JButton btnRestar = new JButton("[-] Quitar");
            btnRestar.setFont(new Font("Segoe UI", Font.BOLD, 11));
            btnRestar.setBackground(new Color(255, 220, 220));
            btnRestar.setForeground(new Color(180, 0, 0));
            btnRestar.setFocusPainted(false);
            btnRestar.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnRestar.addActionListener(e -> modificarBilleteMixto(valor, -1));

            panelCtrl.add(lblCant, BorderLayout.NORTH);
            panelCtrl.add(btnRestar, BorderLayout.SOUTH);

            tarjeta.add(btnBillete, BorderLayout.CENTER);
            tarjeta.add(panelCtrl, BorderLayout.SOUTH);
            panelBilletesMixto.add(tarjeta);
        }
        panelEfectivoParte.add(panelBilletesMixto, BorderLayout.CENTER);

        JPanel filaMonedasMixto = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        filaMonedasMixto.setOpaque(false);
        JLabel lblMon = new JLabel("Monedas adicionales (S/):");
        lblMon.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtMonedasExtraMixto = new JTextField("0", 5);
        txtMonedasExtraMixto.setFont(new Font("Segoe UI", Font.BOLD, 13));
        txtMonedasExtraMixto.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar())) e.consume();
            }
            @Override
            public void keyReleased(KeyEvent e) {
                actualizarCalculoMixto();
            }
        });

        JButton btnReiniciarMixto = new JButton("Reiniciar Efectivo a 0");
        btnReiniciarMixto.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnReiniciarMixto.setBackground(new Color(230, 230, 230));
        btnReiniciarMixto.addActionListener(e -> {
            for (int den : denominaciones) conteoBilletesMixto.put(den, 0);
            for (int den : denominaciones) etiquetasContadorMixto.get(den).setText("Recibidos: 0");
            txtMonedasExtraMixto.setText("0");
            montoDigitalMixtoEditado = false;
            actualizarCalculoMixto();
        });

        lblDetalleBilletesMixto = new JLabel("Billetes: Ninguno");
        lblDetalleBilletesMixto.setFont(new Font("Segoe UI", Font.ITALIC, 12));

        filaMonedasMixto.add(lblMon);
        filaMonedasMixto.add(txtMonedasExtraMixto);
        filaMonedasMixto.add(btnReiniciarMixto);
        filaMonedasMixto.add(lblDetalleBilletesMixto);
        panelEfectivoParte.add(filaMonedasMixto, BorderLayout.SOUTH);

        panel.add(panelEfectivoParte, BorderLayout.CENTER);

        // 2. Parte Inferior: Saldo Digital (Yape/Plin) a la izquierda + Resumen del Pago Mixto a la derecha
        JPanel panelInferior = new JPanel(new GridLayout(1, 2, 10, 0));
        panelInferior.setOpaque(false);

        // Izquierda: Datos Yape / Plin
        JPanel panelDigitalParte = new JPanel(new GridBagLayout());
        panelDigitalParte.setBackground(Color.WHITE);
        panelDigitalParte.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(168, 197, 227), 1, true),
            new EmptyBorder(8, 12, 8, 12)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblParte2 = new JLabel("2) Saldo por Billetera Digital (Yape / Plin)");
        lblParte2.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblParte2.setForeground(new Color(114, 28, 142));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 3;
        panelDigitalParte.add(lblParte2, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1; gbc.gridx = 0;
        panelDigitalParte.add(new JLabel("Billetera:"), gbc);
        cmbBilleteraMixto = new JComboBox<>(new String[]{"YAPE", "PLIN"});
        cmbBilleteraMixto.setFont(new Font("Segoe UI", Font.BOLD, 13));
        cmbBilleteraMixto.addActionListener(e -> actualizarEtiquetasResumenMixto());
        gbc.gridx = 1; gbc.gridwidth = 2;
        panelDigitalParte.add(cmbBilleteraMixto, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 2; gbc.gridx = 0;
        panelDigitalParte.add(new JLabel("DNI (8 dígitos):"), gbc);
        txtDniMixto = new JTextField(12);
        txtDniMixto.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtDniMixto.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar()) || txtDniMixto.getText().length() >= 8) {
                    e.consume();
                }
            }
        });
        gbc.gridx = 1; gbc.gridwidth = 2;
        panelDigitalParte.add(txtDniMixto, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 3; gbc.gridx = 0;
        panelDigitalParte.add(new JLabel("Celular:"), gbc);
        JPanel panelTelMixto = new JPanel(new BorderLayout(4, 0));
        panelTelMixto.setOpaque(false);
        cmbPrefijoMixto = PrefijoPaisUtil.crearComboPrefijos();
        txtCelularMixto = new JTextField(10);
        txtCelularMixto.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtCelularMixto.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar()) || txtCelularMixto.getText().length() >= 12) {
                    e.consume();
                }
            }
        });
        panelTelMixto.add(cmbPrefijoMixto, BorderLayout.WEST);
        panelTelMixto.add(txtCelularMixto, BorderLayout.CENTER);
        gbc.gridx = 1; gbc.gridwidth = 2;
        panelDigitalParte.add(panelTelMixto, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 4; gbc.gridx = 0;
        panelDigitalParte.add(new JLabel("Monto Digital (S/):"), gbc);
        txtMontoDigitalMixto = new JTextField(String.valueOf(totalVenta), 8);
        txtMontoDigitalMixto.setFont(new Font("Segoe UI", Font.BOLD, 14));
        txtMontoDigitalMixto.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar())) e.consume();
            }
            @Override
            public void keyReleased(KeyEvent e) {
                montoDigitalMixtoEditado = true;
                actualizarEtiquetasResumenMixto();
            }
        });
        gbc.gridx = 1;
        panelDigitalParte.add(txtMontoDigitalMixto, gbc);

        JButton btnCompletarSaldo = new JButton("Saldo restante");
        btnCompletarSaldo.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnCompletarSaldo.setBackground(new Color(168, 197, 227));
        btnCompletarSaldo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCompletarSaldo.setToolTipText("Calcula automáticamente Total - Efectivo recibido");
        btnCompletarSaldo.addActionListener(e -> {
            montoDigitalMixtoEditado = false;
            actualizarCalculoMixto();
        });
        gbc.gridx = 2;
        panelDigitalParte.add(btnCompletarSaldo, gbc);

        gbc.gridy = 5; gbc.gridx = 0; gbc.gridwidth = 3;
        chkIncluirTelMixto = new JCheckBox("Incluir teléfono en el comprobante (voucher)", true);
        chkIncluirTelMixto.setOpaque(false);
        chkIncluirTelMixto.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        panelDigitalParte.add(chkIncluirTelMixto, gbc);

        // Derecha: Resumen Total Mixto y Vuelto
        JPanel panelResumenMixto = new JPanel(new GridLayout(5, 1, 4, 4));
        panelResumenMixto.setBackground(Color.WHITE);
        panelResumenMixto.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(168, 197, 227), 2, true),
            new EmptyBorder(10, 14, 10, 14)
        ));

        JLabel lblTitRes = new JLabel("Resumen de Pago Mixto");
        lblTitRes.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTitRes.setForeground(new Color(22, 54, 92));

        lblEfectivoMixto = new JLabel("Efectivo Recibido: S/ 0");
        lblEfectivoMixto.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        lblDigitalMixto = new JLabel("Monto YAPE: S/ " + totalVenta);
        lblDigitalMixto.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        lblSumaMixto = new JLabel("SUMA TOTAL RECIBIDA: S/ " + totalVenta);
        lblSumaMixto.setFont(new Font("Segoe UI", Font.BOLD, 16));

        lblVueltoMixto = new JLabel("VUELTO (EFECTIVO): S/ 0");
        lblVueltoMixto.setFont(new Font("Segoe UI", Font.BOLD, 17));

        panelResumenMixto.add(lblTitRes);
        panelResumenMixto.add(lblEfectivoMixto);
        panelResumenMixto.add(lblDigitalMixto);
        panelResumenMixto.add(lblSumaMixto);
        panelResumenMixto.add(lblVueltoMixto);

        panelInferior.add(panelDigitalParte);
        panelInferior.add(panelResumenMixto);
        panel.add(panelInferior, BorderLayout.SOUTH);

        return panel;
    }

    private void modificarBilleteMixto(int denominacion, int delta) {
        int actual = conteoBilletesMixto.getOrDefault(denominacion, 0);
        int nuevo = Math.max(0, actual + delta);
        conteoBilletesMixto.put(denominacion, nuevo);
        etiquetasContadorMixto.get(denominacion).setText("Recibidos: " + nuevo);
        actualizarCalculoMixto();
    }

    private long obtenerTotalEfectivoMixto() {
        long suma = 0;
        for (Map.Entry<Integer, Integer> entry : conteoBilletesMixto.entrySet()) {
            suma += (long) entry.getKey() * entry.getValue();
        }
        String extraStr = txtMonedasExtraMixto.getText().trim();
        if (!extraStr.isEmpty()) {
            try {
                suma += Long.parseLong(extraStr);
            } catch (NumberFormatException ignored) {}
        }
        return suma;
    }

    private long obtenerMontoDigitalMixto() {
        String str = txtMontoDigitalMixto.getText().trim();
        if (str.isEmpty()) return 0;
        try {
            return Long.parseLong(str);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String construirDesgloseBilletesMixto() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Integer, Integer> entry : conteoBilletesMixto.entrySet()) {
            if (entry.getValue() > 0) {
                if (sb.length() > 0) sb.append(" + ");
                sb.append("S/").append(entry.getKey()).append("(x").append(entry.getValue()).append(")");
            }
        }
        String extraStr = txtMonedasExtraMixto.getText().trim();
        if (!extraStr.isEmpty() && !extraStr.equals("0")) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append("Monedas(S/").append(extraStr).append(")");
        }
        return sb.length() == 0 ? "Ninguno" : sb.toString();
    }

    private void actualizarCalculoMixto() {
        long efectivo = obtenerTotalEfectivoMixto();
        if (!montoDigitalMixtoEditado) {
            long saldoRestante = Math.max(0, totalVenta - efectivo);
            txtMontoDigitalMixto.setText(String.valueOf(saldoRestante));
        }
        actualizarEtiquetasResumenMixto();
    }

    private void actualizarEtiquetasResumenMixto() {
        long efectivo = obtenerTotalEfectivoMixto();
        long digital = obtenerMontoDigitalMixto();
        long sumaTotal = efectivo + digital;
        long diferencia = sumaTotal - totalVenta;
        String billetera = String.valueOf(cmbBilleteraMixto.getSelectedItem());

        lblDetalleBilletesMixto.setText("Billetes: " + construirDesgloseBilletesMixto());
        lblEfectivoMixto.setText("Efectivo Recibido: S/ " + efectivo);
        lblDigitalMixto.setText("Monto " + billetera + ": S/ " + digital);
        lblSumaMixto.setText("SUMA TOTAL RECIBIDA: S/ " + sumaTotal);

        if (diferencia >= 0) {
            lblVueltoMixto.setText("VUELTO A ENTREGAR (EFECTIVO): S/ " + diferencia);
            lblVueltoMixto.setForeground(new Color(34, 139, 34));
        } else {
            lblVueltoMixto.setText("FALTA CUBRIR: S/ " + Math.abs(diferencia));
            lblVueltoMixto.setForeground(Color.RED);
        }
    }

    private void modificarBillete(int denominacion, int delta) {
        int actual = conteoBilletes.getOrDefault(denominacion, 0);
        int nuevo = Math.max(0, actual + delta);
        conteoBilletes.put(denominacion, nuevo);
        etiquetasContador.get(denominacion).setText("Recibidos: " + nuevo);
        actualizarCalculoEfectivo();
    }

    private long obtenerTotalEfectivoRecibido() {
        long suma = 0;
        for (Map.Entry<Integer, Integer> entry : conteoBilletes.entrySet()) {
            suma += (long) entry.getKey() * entry.getValue();
        }
        String extraStr = txtMonedasExtra.getText().trim();
        if (!extraStr.isEmpty()) {
            try {
                suma += Long.parseLong(extraStr);
            } catch (NumberFormatException ignored) {}
        }
        return suma;
    }

    private String construirDesgloseBilletes() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Integer, Integer> entry : conteoBilletes.entrySet()) {
            if (entry.getValue() > 0) {
                if (sb.length() > 0) sb.append(" + ");
                sb.append("S/").append(entry.getKey()).append("(x").append(entry.getValue()).append(")");
            }
        }
        String extraStr = txtMonedasExtra.getText().trim();
        if (!extraStr.isEmpty() && !extraStr.equals("0")) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append("Monedas(S/").append(extraStr).append(")");
        }
        return sb.length() == 0 ? "Ninguno" : sb.toString();
    }

    private void actualizarCalculoEfectivo() {
        long recibido = obtenerTotalEfectivoRecibido();
        long diferencia = recibido - totalVenta;

        lblDetalleBilletes.setText("Billetes recibidos: " + construirDesgloseBilletes());
        lblMontoRecibido.setText("EFECTIVO TOTAL RECIBIDO: S/ " + recibido);

        if (diferencia >= 0) {
            lblVuelto.setText("VUELTO A ENTREGAR (SACAR DE CAJA): S/ " + diferencia);
            lblVuelto.setForeground(new Color(34, 139, 34));
        } else {
            lblVuelto.setText("FALTA CUBRIR: S/ " + Math.abs(diferencia));
            lblVuelto.setForeground(Color.RED);
        }
    }

    private void validarYConfirmarPago() {
        if (rbEfectivo.isSelected()) {
            long recibido = obtenerTotalEfectivoRecibido();
            if (recibido < totalVenta) {
                JOptionPane.showMessageDialog(this,
                    "El monto recibido en efectivo (S/ " + recibido + ") es menor al total a cobrar (S/ " + totalVenta + ").\n" +
                    "Selecciona los billetes entregados por el cliente.",
                    "Pago Insuficiente", JOptionPane.WARNING_MESSAGE);
                return;
            }
            long vuelto = recibido - totalVenta;
            String telLocalEf = txtCelularEfectivo.getText().trim();
            String telCompletoEf = "-";
            if (!telLocalEf.isEmpty()) {
                if (!PrefijoPaisUtil.esNumeroValido(cmbPrefijoEfectivo.getSelectedItem(), telLocalEf)) {
                    JOptionPane.showMessageDialog(this,
                        PrefijoPaisUtil.mensajeReglaLongitud(cmbPrefijoEfectivo.getSelectedItem()),
                        "Teléfono inválido", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                telCompletoEf = PrefijoPaisUtil.formatearTelefonoCompleto(cmbPrefijoEfectivo.getSelectedItem(), telLocalEf);
            }

            // Guardar datos para la Base de Datos
            this.metodoPagoBD = "EFECTIVO";
            this.montoPagadoBD = recibido;
            this.montoEfectivoBD = recibido;
            this.montoDigitalBD = 0;
            this.vueltoBD = vuelto;
            this.dniClienteBD = "-";
            this.celularClienteBD = telCompletoEf;
            this.detalleBilletesBD = construirDesgloseBilletes();

            String lineaTelEf = (!"-".equals(telCompletoEf) && chkIncluirTelEfectivo.isSelected())
                ? "Teléfono:       " + telCompletoEf + "\n"
                : "";
            resumenPagoTicket =
                "Método de Pago: EFECTIVO\n" +
                "Billetes:       " + this.detalleBilletesBD + "\n" +
                lineaTelEf +
                "Monto Recibido: S/ " + recibido + "\n" +
                "Vuelto Caja:    S/ " + vuelto + "\n";
            pagoConfirmado = true;
            dispose();
        } else if (rbMixto.isSelected()) {
            String billetera = String.valueOf(cmbBilleteraMixto.getSelectedItem());
            long efectivoRecibido = obtenerTotalEfectivoMixto();
            String dni = txtDniMixto.getText().trim();
            String celularLocal = txtCelularMixto.getText().trim();
            String montoDigitalStr = txtMontoDigitalMixto.getText().trim();

            if (efectivoRecibido <= 0) {
                JOptionPane.showMessageDialog(this,
                    "En Pago Mixto debes ingresar un monto en efectivo mayor a S/ 0 (selecciona billetes o monedas).",
                    "Efectivo requerido", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (dni.length() != 8) {
                JOptionPane.showMessageDialog(this, "Ingresa un DNI válido de 8 dígitos para el pago por " + billetera + ".", "Datos incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!PrefijoPaisUtil.esNumeroValido(cmbPrefijoMixto.getSelectedItem(), celularLocal)) {
                JOptionPane.showMessageDialog(this, PrefijoPaisUtil.mensajeReglaLongitud(cmbPrefijoMixto.getSelectedItem()), "Datos incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String celularCompleto = PrefijoPaisUtil.formatearTelefonoCompleto(cmbPrefijoMixto.getSelectedItem(), celularLocal);

            long montoDigital;
            try {
                montoDigital = Long.parseLong(montoDigitalStr);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Ingresa un monto digital válido.", "Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (montoDigital <= 0) {
                JOptionPane.showMessageDialog(this, "En Pago Mixto el monto por " + billetera + " debe ser mayor a S/ 0.", "Monto digital inválido", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (montoDigital >= totalVenta) {
                JOptionPane.showMessageDialog(this,
                    "El monto por " + billetera + " (S/ " + montoDigital + ") ya cubre el total de la venta (S/ " + totalVenta + ").\n" +
                    "Reduce el monto digital o selecciona directamente la opción " + billetera + ".",
                    "Monto digital excedido", JOptionPane.WARNING_MESSAGE);
                return;
            }

            long sumaTotal = efectivoRecibido + montoDigital;
            if (sumaTotal < totalVenta) {
                JOptionPane.showMessageDialog(this,
                    "La suma de Efectivo (S/ " + efectivoRecibido + ") + " + billetera + " (S/ " + montoDigital + ") = S/ " + sumaTotal +
                    " es menor al total a cobrar (S/ " + totalVenta + ").\nFalta cubrir: S/ " + (totalVenta - sumaTotal) + ".",
                    "Pago Insuficiente", JOptionPane.WARNING_MESSAGE);
                return;
            }

            long vuelto = sumaTotal - totalVenta;
            String desgloseEfectivo = construirDesgloseBilletesMixto();

            // Guardar datos para la Base de Datos
            this.metodoPagoBD = "MIXTO (EFECTIVO + " + billetera + ")";
            this.montoPagadoBD = sumaTotal;
            this.montoEfectivoBD = efectivoRecibido;
            this.montoDigitalBD = montoDigital;
            this.vueltoBD = vuelto;
            this.dniClienteBD = dni;
            this.celularClienteBD = celularCompleto;
            this.detalleBilletesBD = "Efectivo: S/" + efectivoRecibido + " [" + desgloseEfectivo + "] | " + billetera + ": S/" + montoDigital;

            String lineaCelMixto = chkIncluirTelMixto.isSelected()
                ? "  Nro. Celular: " + celularCompleto + "\n"
                : "";
            resumenPagoTicket =
                "Método de Pago: " + this.metodoPagoBD + "\n" +
                "----------------------------------------\n" +
                "* Efectivo:     S/ " + efectivoRecibido + "\n" +
                "  Billetes:     " + desgloseEfectivo + "\n" +
                "* " + billetera + ":         S/ " + montoDigital + "\n" +
                "  DNI Cliente:  " + dni + "\n" +
                lineaCelMixto +
                "----------------------------------------\n" +
                "Total Recibido: S/ " + sumaTotal + "\n" +
                "Vuelto Caja:    S/ " + vuelto + "\n";
            pagoConfirmado = true;
            dispose();
        } else {
            String metodo = rbYape.isSelected() ? "YAPE" : "PLIN";
            String dni = txtDni.getText().trim();
            String celularLocal = txtCelular.getText().trim();
            String montoStr = txtMontoDigital.getText().trim();

            if (dni.length() != 8) {
                JOptionPane.showMessageDialog(this, "Ingresa un DNI válido de 8 dígitos.", "Datos incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!PrefijoPaisUtil.esNumeroValido(cmbPrefijoDigital.getSelectedItem(), celularLocal)) {
                JOptionPane.showMessageDialog(this, PrefijoPaisUtil.mensajeReglaLongitud(cmbPrefijoDigital.getSelectedItem()), "Datos incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String celularCompleto = PrefijoPaisUtil.formatearTelefonoCompleto(cmbPrefijoDigital.getSelectedItem(), celularLocal);

            long montoPagado;
            try {
                montoPagado = Long.parseLong(montoStr);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Ingresa un monto pagado válido.", "Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (montoPagado < totalVenta) {
                JOptionPane.showMessageDialog(this, "El monto pagado por " + metodo + " no puede ser menor al total (S/ " + totalVenta + ").", "Monto insuficiente", JOptionPane.WARNING_MESSAGE);
                return;
            }

            long vuelto = montoPagado - totalVenta;

            // Guardar datos para la Base de Datos
            this.metodoPagoBD = metodo;
            this.montoPagadoBD = montoPagado;
            this.montoEfectivoBD = 0;
            this.montoDigitalBD = montoPagado;
            this.vueltoBD = vuelto;
            this.dniClienteBD = dni;
            this.celularClienteBD = celularCompleto;
            this.detalleBilletesBD = "Transferencia " + metodo;

            String lineaCelDigital = chkIncluirTelDigital.isSelected()
                ? "Nro. Celular:   " + celularCompleto + "\n"
                : "";
            resumenPagoTicket =
                "Método de Pago: " + metodo + "\n" +
                "DNI Cliente:    " + dni + "\n" +
                lineaCelDigital +
                "Monto Pagado:   S/ " + montoPagado + "\n";
            pagoConfirmado = true;
            dispose();
        }
    }

    private ImageIcon cargarImagenBillete(String nombreArchivo, int ancho, int alto) {
        try {
            URL recurso = getClass().getResource("/images/" + nombreArchivo);
            if (recurso == null) recurso = getClass().getResource("/views/" + nombreArchivo);
            Image img = null;
            if (recurso != null) {
                img = new ImageIcon(recurso).getImage();
            } else {
                File f1 = new File("src/images/" + nombreArchivo);
                File f2 = new File("images/" + nombreArchivo);
                if (f1.exists()) img = new ImageIcon(f1.getAbsolutePath()).getImage();
                else if (f2.exists()) img = new ImageIcon(f2.getAbsolutePath()).getImage();
            }
            if (img != null) {
                return new ImageIcon(img.getScaledInstance(ancho, alto, Image.SCALE_SMOOTH));
            }
        } catch (Exception ignored) {}
        return null;
    }

    public boolean isPagoConfirmado() { return pagoConfirmado; }
    public String getResumenPagoTicket() { return resumenPagoTicket; }
    public String getMetodoPagoBD() { return metodoPagoBD; }
    public long getMontoPagadoBD() { return montoPagadoBD; }
    public long getMontoEfectivoBD() { return montoEfectivoBD; }
    public long getMontoDigitalBD() { return montoDigitalBD; }
    public long getVueltoBD() { return vueltoBD; }
    public String getDniClienteBD() { return dniClienteBD; }
    public String getCelularClienteBD() { return celularClienteBD; }
    public String getDetalleBilletesBD() { return detalleBilletesBD; }
}