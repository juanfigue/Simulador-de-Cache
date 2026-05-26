package controller;

import gui.MainWindow;
import mapping.Mapping;
import model.CacheLine;
import policy.Policy;
import simulator.CacheSimulador;

import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import java.util.List;

/**
 * Controlador MVC: recibe las acciones del usuario desde MainWindow,
 * valida los datos, crea el simulador y actualiza la vista con los resultados.
 */
public class Controller {

    private final MainWindow vista;

    public Controller(MainWindow vista) {
        this.vista = vista;
    }

    // ── Acción principal ──────────────────────────────────────────────────

    /** Llamado cuando el usuario presiona "Simular". */
    public void simular() {
        try {
            // ── Limpiar UI antes de mostrar nuevos resultados ────────────────
            vista.getAreaHit().setText("");
            vista.getAreaMiss().setText("");
            vista.getAreaResultados().setText("Simulando...");

            // ── Leer y validar entradas ──────────────────────────────────────
            int     tamañoCache  = parsearEntero(vista.getTextoCacheSize(),  "Tamaño Caché");
            int     tamañoBloque = parsearEntero(vista.getTextoBlockSize(),   "Tamaño Bloque");
            int     numLineas    = parsearEntero(vista.getTextoNumLines(),    "Número de Líneas");
            int[]   referencias  = parsearReferencias(vista.getTextoReferencias());
            Mapping mapeo        = resolverMapeo(vista.getSelectedMapping());
            Policy  politica     = resolverPolitica(vista.getSelectedPolicy());

            validar(tamañoCache, tamañoBloque, numLineas, referencias, mapeo);

            // ── Ejecutar simulación ──────────────────────────────────────────
            CacheSimulador sim = new CacheSimulador(numLineas, tamañoBloque, mapeo, politica);
            sim.simular(referencias);

            // ── Actualizar interfaz ──────────────────────────────────────────
            actualizarTabla(sim);
            actualizarAreaTexto(vista.getAreaHit(),  sim.getHitLog());
            actualizarAreaTexto(vista.getAreaMiss(), sim.getMissLog());
            actualizarResultados(sim);

        } catch (IllegalArgumentException e) {
            vista.getAreaResultados().setText("");   // limpiar "Simulando..."
            JOptionPane.showMessageDialog(vista, e.getMessage(),
                "Error de validación", JOptionPane.ERROR_MESSAGE);
        } catch (Exception e) {
            vista.getAreaResultados().setText("");
            JOptionPane.showMessageDialog(vista,
                "Error inesperado: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Validaciones ──────────────────────────────────────────────────────

    private int parsearEntero(String texto, String campo) {
        try {
            int valor = Integer.parseInt(texto.trim());
            if (valor <= 0)
                throw new IllegalArgumentException(campo + " debe ser mayor que 0.");
            return valor;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + campo + "' no es un número válido.");
        }
    }

    private int[] parsearReferencias(String texto) {
        if (texto == null || texto.trim().isEmpty())
            throw new IllegalArgumentException("Ingresá al menos una dirección en 'Referencias'.");

        String[] partes = texto.trim().split("[,\\s]+");
        int[] refs = new int[partes.length];
        for (int i = 0; i < partes.length; i++) {
            try {
                refs[i] = Integer.parseInt(partes[i].trim());
                if (refs[i] < 0)
                    throw new IllegalArgumentException("Las referencias deben ser ≥ 0.");
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Referencia inválida: '" + partes[i] + "'.");
            }
        }
        return refs;
    }

    private void validar(int cache, int bloque, int lineas, int[] refs, Mapping mapeo) {
        if (bloque > cache)
            throw new IllegalArgumentException("El tamaño de bloque no puede ser mayor que el tamaño de caché.");
        if (mapeo == Mapping.SET && lineas < 2)
            throw new IllegalArgumentException("Mapeo Por Conjuntos requiere al menos 2 líneas.");
        if (mapeo == Mapping.SET && lineas % 2 != 0)
            throw new IllegalArgumentException("Para Mapeo Por Conjuntos, el número de líneas debe ser par.");
    }

    // ── Resolución de enums ───────────────────────────────────────────────

    private Mapping resolverMapeo(String seleccion) {
        switch (seleccion) {
            case "Directo":       return Mapping.DIRECT;
            case "Asociativo":    return Mapping.ASSOCIATIVE;
            case "Por Conjuntos": return Mapping.SET;
            default: throw new IllegalArgumentException("Tipo de mapeo desconocido.");
        }
    }

    private Policy resolverPolitica(String seleccion) {
        switch (seleccion) {
            case "FIFO":   return Policy.FIFO;
            case "LRU":    return Policy.LRU;
            case "Random": return Policy.RANDOM;
            default: throw new IllegalArgumentException("Política desconocida.");
        }
    }

    // ── Actualización de UI ───────────────────────────────────────────────

    /**
     * Construye el modelo de la tabla según el tipo de mapeo y lo asigna.
     * Columnas para DIRECT/ASSOCIATIVE : Línea | Válido | Tag | Bloque
     * Columnas para SET                : Conj. | Vía | Válido | Tag | Bloque
     */
    /**
 * Construye el modelo de la tabla según el tipo de mapeo y lo asigna.
 * Aplica un renderer de colores: verde para líneas válidas, gris para vacías.
 */
    private void actualizarTabla(CacheSimulador sim) {
        DefaultTableModel modelo;

        if (sim.getMappingType() == Mapping.SET) {
            modelo = new DefaultTableModel(
                new String[]{"Conjunto", "Vía", "Válido", "Tag", "Bloque"}, 0
            );
            CacheLine[][] sc = sim.getSetCache();
            for (int s = 0; s < sim.getNumSets(); s++) {
                for (int w = 0; w < sim.getWays(); w++) {
                    CacheLine linea = sc[s][w];
                    modelo.addRow(new Object[]{
                        s, w,
                        linea.isValid() ? "Sí" : "No",
                        linea.isValid() ? linea.getTag()         : "—",
                        linea.isValid() ? linea.getBlockNumber() : "—"
                    });
                }
            }
        } else {
            modelo = new DefaultTableModel(
                new String[]{"Línea", "Válido", "Tag", "Bloque"}, 0
            );
            CacheLine[] c = sim.getCache();
            for (int i = 0; i < sim.getNumLines(); i++) {
                CacheLine linea = c[i];
                modelo.addRow(new Object[]{
                    i,
                    linea.isValid() ? "Sí" : "No",
                    linea.isValid() ? linea.getTag()         : "—",
                    linea.isValid() ? linea.getBlockNumber() : "—"
                });
            }
        }

        javax.swing.JTable tabla = vista.getTablaCache();
        tabla.setModel(modelo);

        // ── Renderer: verde para líneas válidas, gris para vacías ────────────
        tabla.setDefaultRenderer(Object.class,
            new javax.swing.table.DefaultTableCellRenderer() {
                @Override
                public java.awt.Component getTableCellRendererComponent(
                        javax.swing.JTable tbl, Object value, boolean isSelected,
                        boolean hasFocus, int row, int col) {

                    super.getTableCellRendererComponent(
                            tbl, value, isSelected, hasFocus, row, col);

                    if (!isSelected) {
                        // Buscar dinámicamente la columna "Válido"
                        int colValido = -1;
                        for (int c = 0; c < tbl.getColumnCount(); c++) {
                            if ("Válido".equals(tbl.getColumnName(c))) {
                                colValido = c;
                                break;
                            }
                        }
                        boolean esValida = colValido >= 0
                                && "Sí".equals(tbl.getValueAt(row, colValido));

                        if (esValida) {
                            setBackground(new java.awt.Color(220, 248, 220)); // verde claro
                            setForeground(new java.awt.Color(20, 90, 20));    // texto verde oscuro
                        } else {
                            setBackground(new java.awt.Color(248, 248, 248)); // gris claro
                            setForeground(new java.awt.Color(150, 150, 150)); // texto gris
                        }
                    }

                    setBorder(javax.swing.BorderFactory.createMatteBorder(
                            0, 0, 1, 0, new java.awt.Color(215, 225, 235)));
                    setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
                    return this;
                }
            });

        // ── Header: azul oscuro con texto blanco ─────────────────────────────
        tabla.getTableHeader().setBackground(new java.awt.Color(35, 75, 125));
        tabla.getTableHeader().setForeground(java.awt.Color.WHITE);
        tabla.getTableHeader().setFont(
                tabla.getTableHeader().getFont().deriveFont(java.awt.Font.BOLD, 13f));
        tabla.getTableHeader().setPreferredSize(
                new java.awt.Dimension(0, 32));

        tabla.revalidate();
        tabla.repaint();
    }

    private void actualizarAreaTexto(javax.swing.JTextArea area, List<String> log) {
        StringBuilder sb = new StringBuilder();
        for (String linea : log) sb.append(linea).append("\n");
        area.setText(sb.toString());
        area.setCaretPosition(0);
    }

    private void actualizarResultados(CacheSimulador sim) {
        String resultado = String.format(
            "══════════════════════════════\n"   +
            "   RESULTADOS DE SIMULACIÓN\n"      +
            "══════════════════════════════\n"   +
            " Total referencias : %d\n"          +
            " HITs              : %d\n"          +
            " MISSes            : %d\n"          +
            "──────────────────────────────\n"   +
            " Hit Rate          : %.2f%%\n"      +
            " Miss Rate         : %.2f%%\n"      +
            "══════════════════════════════",
            sim.getTotal(), sim.getHits(), sim.getMisses(),
            sim.getHitRate(), sim.getMissRate()
        );
        vista.getAreaResultados().setText(resultado);
    }
}