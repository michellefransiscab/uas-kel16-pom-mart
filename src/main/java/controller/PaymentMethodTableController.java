package main.java.controller;

import main.java.database.PaymentMethodDAO;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.model.PaymentMethod;

import java.sql.SQLException;

public class PaymentMethodTableController {

    @FXML private TextField namaField;
    @FXML private Label lblStatus;

    @FXML private TableView<PaymentMethod> paymentTable;
    @FXML private TableColumn<PaymentMethod, Integer> colId;
    @FXML private TableColumn<PaymentMethod, String> colNama;

    private final ObservableList<PaymentMethod> data = FXCollections.observableArrayList();
    private final PaymentMethodDAO dao = new PaymentMethodDAO();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getIdMetode()));
        colNama.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNamaMetode()));
        paymentTable.setItems(data);

        paymentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                namaField.setText(newV.getNamaMetode());
            }
        });

        loadData();
    }

    // READ
    private void loadData() {
        try {
            data.setAll(dao.getAll());
            lblStatus.setText("Status: Terhubung ke PostgreSQL. " + data.size() + " metode dimuat.");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Koneksi gagal! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // CREATE
    @FXML
    private void handleSubmit() {
        String nama = namaField.getText().trim();
        if (nama.isEmpty()) {
            Helper.warning("Input tidak lengkap", "Nama metode tidak boleh kosong!");
            return;
        }
        try {
            int id = dao.insert(new PaymentMethod(0, nama));
            data.add(new PaymentMethod(id, nama));
            Helper.info("Berhasil", "Metode pembayaran berhasil ditambahkan.");
            clearForm();
        } catch (SQLException ex) {
            Helper.error("Error", Helper.pesanSQL(ex, ex.getMessage(),
                    "Metode \"" + nama + "\" sudah ada."));
            ex.printStackTrace();
        }
    }

    // UPDATE
    @FXML
    private void handleUpdate() {
        PaymentMethod selected = paymentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih satu baris di tabel untuk diubah.");
            return;
        }
        String nama = namaField.getText().trim();
        if (nama.isEmpty()) {
            Helper.warning("Input tidak lengkap", "Nama metode tidak boleh kosong!");
            return;
        }
        if (!Helper.confirm("Yakin ingin mengubah data ini?")) return;

        try {
            if (dao.update(new PaymentMethod(selected.getIdMetode(), nama))) {
                Helper.info("Berhasil", "Data berhasil diubah.");
                loadData();
                clearForm();
            } else {
                Helper.error("Error", "Data gagal diubah di database.");
            }
        } catch (SQLException ex) {
            Helper.error("Error", Helper.pesanSQL(ex, ex.getMessage(),
                    "Metode \"" + nama + "\" sudah ada."));
            ex.printStackTrace();
        }
    }

    // DELETE
    @FXML
    private void handleDelete() {
        PaymentMethod selected = paymentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih satu baris di tabel untuk dihapus.");
            return;
        }
        if (!Helper.confirm("Yakin ingin menghapus \"" + selected.getNamaMetode() + "\"?")) return;

        try {
            if (dao.delete(selected.getIdMetode())) {
                data.remove(selected);
                Helper.info("Berhasil", "Data berhasil dihapus.");
                clearForm();
            } else {
                Helper.error("Error", "Data gagal dihapus dari database.");
            }
        } catch (SQLException ex) {
            Helper.error("Error", Helper.pesanSQL(ex,
                    "Metode ini sudah dipakai di transaksi penjualan, jadi tidak bisa dihapus.",
                    ex.getMessage()));
            ex.printStackTrace();
        }
    }

    @FXML
    private void handleClear() {
        clearForm();
    }

    private void clearForm() {
        paymentTable.getSelectionModel().clearSelection();
        namaField.clear();
    }
}
