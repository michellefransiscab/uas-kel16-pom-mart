package main.java.controller;

import main.java.database.FigureDAO;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.model.Figure;

import java.sql.SQLException;

public class FigureTableController {

    @FXML private TextField namaField;
    @FXML private TextField hargaField;
    @FXML private TextField jumlahField;
    @FXML private TextField bahanField;
    @FXML private Label lblStatus;

    @FXML private TableView<Figure> figureTable;
    @FXML private TableColumn<Figure, Integer> colId;
    @FXML private TableColumn<Figure, String> colNama;
    @FXML private TableColumn<Figure, String> colHarga;
    @FXML private TableColumn<Figure, Integer> colJumlah;
    @FXML private TableColumn<Figure, String> colBahan;

    private final ObservableList<Figure> data = FXCollections.observableArrayList();
    private final FigureDAO dao = new FigureDAO();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colNama.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNama()));
        colHarga.setCellValueFactory(c -> new SimpleStringProperty(Helper.rupiah(c.getValue().getHarga())));
        colJumlah.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getJumlah()));
        colBahan.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBahan()));

        figureTable.setItems(data);

        // Saat baris dipilih, isi form
        figureTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                namaField.setText(newV.getNama());
                hargaField.setText(String.valueOf((long) newV.getHarga()));
                jumlahField.setText(String.valueOf(newV.getJumlah()));
                bahanField.setText(newV.getBahan());
            }
        });

        loadData();
    }

    // READ
    private void loadData() {
        try {
            data.setAll(dao.getAll());
            lblStatus.setText("Status: Terhubung ke PostgreSQL. " + data.size() + " figure dimuat.");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Koneksi gagal! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // Membaca & memvalidasi form; return null jika tidak valid
    private Figure bacaForm() {
        String nama = namaField.getText().trim();
        String bahan = bahanField.getText().trim();
        if (nama.isEmpty() || bahan.isEmpty()) {
            Helper.warning("Input tidak lengkap", "Nama dan bahan tidak boleh kosong!");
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
        return new Figure(0, nama, harga, jumlah, bahan);
    }

    // CREATE
    @FXML
    private void handleSubmit() {
        Figure f = bacaForm();
        if (f == null) return;
        try {
            int id = dao.insert(f);
            f.setId(id);
            data.add(f);
            Helper.info("Berhasil", "Figure berhasil ditambahkan.");
            clearForm();
        } catch (SQLException ex) {
            Helper.error("Error", "Gagal menambah data: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // UPDATE
    @FXML
    private void handleUpdate() {
        Figure selected = figureTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih satu baris di tabel untuk diubah.");
            return;
        }
        Figure f = bacaForm();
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
        Figure selected = figureTable.getSelectionModel().getSelectedItem();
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
        figureTable.getSelectionModel().clearSelection();
        namaField.clear();
        hargaField.clear();
        jumlahField.clear();
        bahanField.clear();
    }
}
