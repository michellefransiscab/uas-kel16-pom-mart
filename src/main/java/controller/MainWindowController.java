package main.java.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class MainWindowController {

    @FXML private StackPane contentPane;
    @FXML private Button btnPenjualan;
    @FXML private Button btnFigure;
    @FXML private Button btnPlushie;
    @FXML private Button btnMember;
    @FXML private Button btnPayment;

    @FXML
    public void initialize() {
        handleOpenPenjualan();
    }

    @FXML private void handleOpenPenjualan() { openView("penjualan_table.fxml", btnPenjualan); }
    @FXML private void handleOpenFigure()    { openView("figure_table.fxml", btnFigure); }
    @FXML private void handleOpenPlushie()   { openView("plushie_table.fxml", btnPlushie); }
    @FXML private void handleOpenMember()    { openView("member_table.fxml", btnMember); }
    @FXML private void handleOpenPayment()   { openView("payment_method_table.fxml", btnPayment); }

    @FXML
    private void handleExit() {
        Platform.exit();
    }

    // Mengganti isi panel tengah (swap pane dalam satu scene)
    private void openView(String fxmlFile, Button activeButton) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/main/resources/" + fxmlFile));
            Node view = loader.load();
            contentPane.getChildren().setAll(view);
            highlight(activeButton);
        } catch (IOException e) {
            e.printStackTrace();
            Helper.error("Error", "Gagal membuka " + fxmlFile + ": " + e.getMessage());
        }
    }

    private void highlight(Button active) {
        for (Button b : new Button[]{btnPenjualan, btnFigure, btnPlushie, btnMember, btnPayment}) {
            b.getStyleClass().remove("nav-active");
        }
        active.getStyleClass().add("nav-active");
    }
}
