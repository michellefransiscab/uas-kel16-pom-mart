package main.java.controller;

import main.java.database.MemberDAO;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.model.Member;

import java.sql.SQLException;

public class MemberTableController {

    @FXML private TextField idField;
    @FXML private TextField poinField;
    @FXML private Label lblStatus;

    @FXML private TableView<Member> memberTable;
    @FXML private TableColumn<Member, String> colId;
    @FXML private TableColumn<Member, Integer> colPoin;

    private final ObservableList<Member> data = FXCollections.observableArrayList();
    private final MemberDAO dao = new MemberDAO();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIdMember()));
        colPoin.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPoin()));
        memberTable.setItems(data);

        memberTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                idField.setText(newV.getIdMember());
                poinField.setText(String.valueOf(newV.getPoin()));
                idField.setDisable(true);   // primary key tidak boleh diubah
            }
        });

        loadData();
    }

    // READ
    private void loadData() {
        try {
            data.setAll(dao.getAll());
            lblStatus.setText("Status: Terhubung ke PostgreSQL. " + data.size() + " member dimuat.");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Koneksi gagal! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private Integer bacaPoin() {
        String teks = poinField.getText().trim();
        if (teks.isEmpty()) {
            return 0;
        }
        try {
            int poin = Integer.parseInt(teks);
            if (poin < 0) {
                Helper.warning("Input salah", "Poin tidak boleh negatif!");
                return null;
            }
            return poin;
        } catch (NumberFormatException e) {
            Helper.warning("Input salah", "Poin harus berupa angka bulat!");
            return null;
        }
    }

    // CREATE
    @FXML
    private void handleSubmit() {
        String id = idField.getText().trim();
        if (id.isEmpty() || idField.isDisable()) {
            Helper.warning("Input tidak valid",
                    "ID member tidak boleh kosong. Jika baris sedang dipilih, klik Bersihkan dulu.");
            return;
        }
        Integer poin = bacaPoin();
        if (poin == null) return;

        try {
            dao.insert(new Member(id, poin));
            data.add(new Member(id, poin));
            Helper.info("Berhasil", "Member berhasil ditambahkan.");
            clearForm();
        } catch (SQLException ex) {
            Helper.error("Error", Helper.pesanSQL(ex, ex.getMessage(),
                    "ID member \"" + id + "\" sudah terdaftar."));
            ex.printStackTrace();
        }
    }

    // UPDATE
    @FXML
    private void handleUpdate() {
        Member selected = memberTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih satu baris di tabel untuk diubah.");
            return;
        }
        Integer poin = bacaPoin();
        if (poin == null) return;
        if (!Helper.confirm("Yakin ingin mengubah data ini?")) return;

        try {
            if (dao.update(new Member(selected.getIdMember(), poin))) {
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
        Member selected = memberTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih satu baris di tabel untuk dihapus.");
            return;
        }
        if (!Helper.confirm("Yakin ingin menghapus member \"" + selected.getIdMember() + "\"?")) return;

        try {
            if (dao.delete(selected.getIdMember())) {
                data.remove(selected);
                Helper.info("Berhasil", "Data berhasil dihapus.");
                clearForm();
            } else {
                Helper.error("Error", "Data gagal dihapus dari database.");
            }
        } catch (SQLException ex) {
            Helper.error("Error", Helper.pesanSQL(ex,
                    "Member ini sudah punya transaksi penjualan, jadi tidak bisa dihapus.",
                    ex.getMessage()));
            ex.printStackTrace();
        }
    }

    @FXML
    private void handleClear() {
        clearForm();
    }

    private void clearForm() {
        memberTable.getSelectionModel().clearSelection();
        idField.clear();
        idField.setDisable(false);
        poinField.clear();
    }
}
