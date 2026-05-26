/**
 * Punto de entrada de la aplicación.
 * Lanza la ventana principal en el Event Dispatch Thread de Swing.
 */
public class Main {
    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> new gui.MainWindow().setVisible(true));
    }
}