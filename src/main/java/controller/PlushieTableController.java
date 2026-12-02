package main.java.controller;

import main.java.database.PlushieDAO;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.model.Plushie;

import java.sql.SQLException;

public class PlushieTableController {

    @FXML private TextField namaField;
    @FXML private TextField hargaField;
    @FXML private TextField jumlahField;
    @FXML private TextField teksturField;
    @FXML private Label lblStatus;

    @FXML private TableView<Plushie> plushieTable;
    @FXML private TableColumn<Plushie, Integer> colId;
    @FXML private TableColumn<Plushie, String> colNama;
    @FXML private TableColumn<Plushie, String> colHarga;
    @FXML private TableColumn<Plushie, Integer> colJumlah;
    @FXML private TableColumn<Plushie, String> colTekstur;

    private final ObservableList<Plushie> data = FXCollections.observableArrayList();
    private final PlushieDAO dao = new PlushieDAO();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colNama.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNama()));
        colHarga.setCellValueFactory(c -> new SimpleStringProperty(Helper.rupiah(c.getValue().getHarga())));
        colJumlah.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getJumlah()));
        colTekstur.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTekstur()));

        plushieTable.setItems(data);

        // Saat baris dipilih, isi form
        plushieTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                namaField.setText(newV.getNama());
                hargaField.setText(String.valueOf((long) newV.getHarga()));
                jumlahField.setText(String.valueOf(newV.getJumlah()));
                teksturField.setText(newV.getTekstur());
            }
        });

        loadData();
    }

    // READ
    private void loadData() {
        try {
            data.setAll(dao.getAll());
            lblStatus.setText("Status: Terhubung ke PostgreSQL. " + data.size() + " plushie dimuat.");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Koneksi gagal! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // Membaca & memvalidasi form; return null jika tidak valid
    private Plushie bacaForm() {
        String nama = namaField.getText().trim();
        String tekstur = teksturField.getText().trim();
        if (nama.isEmpty() || tekstur.isEmpty()) {
            Helper.warning("Input tidak lengkap", "Nama dan tekstur tidak boleh kosong!");
            return null;
        }
        float harga;
        int jumlah;
        try {
            harga = Float.parseFloat(hargaField.getText().trim());
            jumlah = Integer.parseInt(jumlahField.getText().trim());
        } catch (NumberFormatException e) {
            Helper.warning("Input salah", "Harga dan stok harus berupa angka!");
            return null;
        }
        if (harga < 0 || jumlah < 0) {
            Helper.warning("Input salah", "Harga dan stok tidak boleh negatif!");
            return null;
        }
        return new Plushie(0, nama, harga, jumlah, tekstur);
    }

    // CREATE
    @FXML
    private void handleSubmit() {
        Plushie f = bacaForm();
        if (f == null) return;
        try {
            int id = dao.insert(f);
            f.setId(id);
            data.add(f);
            Helper.info("Berhasil", "Plushie berhasil ditambahkan.");
            clearForm();
        } catch (SQLException ex) {
            Helper.error("Error", "Gagal menambah data: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // UPDATE
    @FXML
    private void handleUpdate() {
        Plushie selected = plushieTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih satu baris di tabel untuk diubah.");
            return;
        }
        Plushie f = bacaForm();
        if (f == null) return;
        if (!Helper.confirm("Yakin ingin mengubah data ini?")) return;

        f.setId(selected.getId());
        try {
            if (dao.update(f)) {
                Helper.info("Berhasil", "Data berhasil diubah.");
                loadData();
                clearForm();
            } else {
                Helper.error("Error", "Data gagal diubah di database.");
            }
        } catch (SQLException ex) {
            Helper.error("Error", "Gagal mengubah data: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // DELETE
    @FXML
    private void handleDelete() {
        Plushie selected = plushieTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih satu baris di tabel untuk dihapus.");
            return;
        }
        if (!Helper.confirm("Yakin ingin menghapus \"" + selected.getNama() + "\"?")) return;

        try {
            if (dao.delete(selected.getId())) {
                data.remove(selected);
                Helper.info("Berhasil", "Data berhasil dihapus.");
                clearForm();
            } else {
                Helper.error("Error", "Data gagal dihapus dari database.");
            }
        } catch (SQLException ex) {
            Helper.error("Error", Helper.pesanSQL(ex,
                    "Produk ini sudah pernah dijual (ada di transaksi), jadi tidak bisa dihapus.",
                    ex.getMessage()));
            ex.printStackTrace();
        }
    }

    @FXML
    private void handleClear() {
        clearForm();
    }

    private void clearForm() {
        plushieTable.getSelectionModel().clearSelection();
        namaField.clear();
        hargaField.clear();
        jumlahField.clear();
        teksturField.clear();
    }
}
