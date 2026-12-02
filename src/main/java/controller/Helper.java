package main.java.controller;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.sql.SQLException;
import java.util.Locale;

/** Fungsi bantu yang dipakai semua controller. */
public class Helper {

    public static void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void info(String title, String message) {
        showAlert(Alert.AlertType.INFORMATION, title, message);
    }

    public static void warning(String title, String message) {
        showAlert(Alert.AlertType.WARNING, title, message);
    }

    public static void error(String title, String message) {
        showAlert(Alert.AlertType.ERROR, title, message);
    }

    /** Dialog konfirmasi Yes/No. */
    public static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        alert.showAndWait();
        return alert.getResult() == ButtonType.YES;
    }

    /** Format angka ke Rupiah, contoh: Rp1.250.000 */
    public static String rupiah(float amount) {
        return String.format(Locale.US, "Rp%,.0f", amount).replace(',', '.');
    }

    /** Pesan error */
    public static String pesanSQL(SQLException e, String pesanForeignKey, String pesanDuplikat) {
        String state = e.getSQLState();
        if ("23503".equals(state)) {        // foreign_key_violation
            return pesanForeignKey;
        }
        if ("23505".equals(state)) {        // unique_violation
            return pesanDuplikat;
        }
        return e.getMessage();
    }
}
