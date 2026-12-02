package main.java.controller;

import main.java.database.FigureDAO;
import main.java.database.MemberDAO;
import main.java.database.PaymentMethodDAO;
import main.java.database.PenjualanDAO;
import main.java.database.PlushieDAO;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import main.java.model.Figure;
import main.java.model.Member;
import main.java.model.PaymentMethod;
import main.java.model.Penjualan;
import main.java.model.Plushie;
import main.java.model.Produk;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class PenjualanTableController {

    // Data toko
    private static final String NAMA_TOKO   = "PT POM MART Indonesia";
    private static final String ALAMAT_TOKO = "Jl. Letjen S. Parman No. Kav. 28, Tj. Duren, Jakbar";
    private static final String NPWP        = "0997455399012000";

    private static final float BIAYA_SHOPPING_BAG = 2000f;   // non-member bayar, member gratis
    private static final float TARIF_PPN          = 0.12f;   // PPN 12% sudah termasuk subtotal
    private static final float KELIPATAN_POIN     = 10000f;  // 1 poin tiap Rp10.000

    // ---- Keranjang ----
    @FXML private ComboBox<String> jenisCombo;
    @FXML private ComboBox<Produk> produkCombo;
    @FXML private Spinner<Integer> jumlahSpinner;
    @FXML private TableView<Produk> cartTable;
    @FXML private TableColumn<Produk, String> colCartNama;
    @FXML private TableColumn<Produk, Integer> colCartQty;
    @FXML private TableColumn<Produk, String> colCartHarga;
    @FXML private TableColumn<Produk, String> colCartTotal;

    // ---- Pembayaran ----
    @FXML private CheckBox memberCheck;
    @FXML private ComboBox<Member> memberCombo;
    @FXML private ComboBox<PaymentMethod> paymentCombo;
    @FXML private Label lblSubtotal;
    @FXML private Label lblBag;
    @FXML private Label lblPpn;
    @FXML private Label lblPoin;
    @FXML private Label lblTotal;

    // ---- Riwayat ----
    @FXML private TableView<Penjualan> historyTable;
    @FXML private TableColumn<Penjualan, String> colNoStruk;
    @FXML private TableColumn<Penjualan, String> colWaktu;
    @FXML private TableColumn<Penjualan, String> colMemberH;
    @FXML private TableColumn<Penjualan, String> colMetodeH;
    @FXML private TableColumn<Penjualan, String> colTotalH;
    @FXML private TableColumn<Penjualan, String> colPoinH;
    @FXML private Label lblStatus;

    private final ObservableList<Produk> cart = FXCollections.observableArrayList();
    private final ObservableList<Penjualan> riwayat = FXCollections.observableArrayList();

    private final FigureDAO figureDAO = new FigureDAO();
    private final PlushieDAO plushieDAO = new PlushieDAO();
    private final MemberDAO memberDAO = new MemberDAO();
    private final PaymentMethodDAO paymentDAO = new PaymentMethodDAO();
    private final PenjualanDAO penjualanDAO = new PenjualanDAO();

    @FXML
    public void initialize() {
        // Tabel keranjang
        colCartNama.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNama()));
        colCartQty.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getJumlah()));
        colCartHarga.setCellValueFactory(c -> new SimpleStringProperty(Helper.rupiah(c.getValue().getHarga())));
        colCartTotal.setCellValueFactory(c -> new SimpleStringProperty(Helper.rupiah(c.getValue().hitungTotal())));
        cartTable.setItems(cart);

        // Tabel riwayat
        colNoStruk.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNomorStruk()));
        colWaktu.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimestamp()));
        colMemberH.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getMember() == null ? "-" : c.getValue().getMember().getIdMember()));
        colMetodeH.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPaymentMethod().getNamaMetode()));
        colTotalH.setCellValueFactory(c -> new SimpleStringProperty(Helper.rupiah(c.getValue().getTotal())));
        colPoinH.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getPointsEarned())));
        historyTable.setItems(riwayat);

        // Input keranjang
        jumlahSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 999, 1));
        produkCombo.setCellFactory(lv -> buatCellProduk());
        produkCombo.setButtonCell(buatCellProduk());
        jenisCombo.setItems(FXCollections.observableArrayList("Figure", "Plushie"));
        jenisCombo.valueProperty().addListener((obs, oldV, newV) -> loadProduk());
        jenisCombo.setValue("Figure");

        // Member hanya aktif jika checkbox dicentang
        memberCombo.disableProperty().bind(memberCheck.selectedProperty().not());
        memberCombo.valueProperty().addListener((obs, oldV, newV) -> hitungRingkasan());

        loadMember();
        loadPayment();
        loadRiwayat();
        hitungRingkasan();
    }

    //  Load data dari database
    private void loadProduk() {
        try {
            List<? extends Produk> list;
            if ("Plushie".equals(jenisCombo.getValue())) {
                list = plushieDAO.getAll();
            } else {
                list = figureDAO.getAll();
            }
            produkCombo.setItems(FXCollections.<Produk>observableArrayList(list));
            produkCombo.setValue(null);
        } catch (SQLException ex) {
            lblStatus.setText("Status: Gagal memuat produk! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void loadMember() {
        try {
            memberCombo.setItems(FXCollections.observableArrayList(memberDAO.getAll()));
            memberCombo.setValue(null);
        } catch (SQLException ex) {
            lblStatus.setText("Status: Gagal memuat member! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void loadPayment() {
        try {
            paymentCombo.setItems(FXCollections.observableArrayList(paymentDAO.getAll()));
            if (!paymentCombo.getItems().isEmpty()) {
                paymentCombo.getSelectionModel().selectFirst();
            }
        } catch (SQLException ex) {
            lblStatus.setText("Status: Gagal memuat metode pembayaran! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void loadRiwayat() {
        try {
            riwayat.setAll(penjualanDAO.getAll());
            lblStatus.setText("Status: Terhubung ke PostgreSQL. " + riwayat.size() + " transaksi dimuat.");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Koneksi gagal! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // Tampilan item di ComboBox produk: nama - harga - stok
    private ListCell<Produk> buatCellProduk() {
        return new ListCell<Produk>() {
            @Override
            protected void updateItem(Produk item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getNama() + " - " + Helper.rupiah(item.getHarga())
                            + " - Stok: " + item.getJumlah());
                }
            }
        };
    }

    //  Keranjang
    @FXML
    private void handleTambahItem() {
        Produk dipilih = produkCombo.getValue();
        if (dipilih == null) {
            Helper.warning("Belum memilih", "Pilih produk terlebih dahulu.");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(jumlahSpinner.getEditor().getText().trim());
        } catch (NumberFormatException e) {
            Helper.warning("Input salah", "Jumlah beli harus berupa angka!");
            return;
        }
        if (qty <= 0) {
            Helper.warning("Input salah", "Jumlah beli harus lebih dari 0.");
            return;
        }

        Produk sudahAda = cariDiKeranjang(dipilih.getId());
        int qtyDiKeranjang = (sudahAda != null) ? sudahAda.getJumlah() : 0;
        if (qty + qtyDiKeranjang > dipilih.getJumlah()) {
            Helper.warning("Stok tidak mencukupi",
                    "Stok \"" + dipilih.getNama() + "\" tersisa " + (dipilih.getJumlah() - qtyDiKeranjang)
                            + " (di luar yang sudah ada di keranjang).");
            return;
        }

        if (sudahAda != null) {
            sudahAda.setJumlah(qtyDiKeranjang + qty);
            cartTable.refresh();
        } else {
            cart.add(salinProduk(dipilih, qty));
        }
        jumlahSpinner.getValueFactory().setValue(1);
        hitungRingkasan();
    }

    @FXML
    private void handleHapusItem() {
        Produk selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih item di keranjang yang ingin dihapus.");
            return;
        }
        cart.remove(selected);
        hitungRingkasan();
    }

    private Produk cariDiKeranjang(int idProduk) {
        for (Produk p : cart) {
            if (p.getId() == idProduk) {
                return p;
            }
        }
        return null;
    }

    // Membuat salinan produk untuk transaksi (jumlah = qty beli), seperti di proyek CLI
    private Produk salinProduk(Produk asli, int qty) {
        if (asli instanceof Figure) {
            Figure f = (Figure) asli;
            return new Figure(f.getId(), f.getNama(), f.getHarga(), qty, f.getBahan());
        } else {
            Plushie pl = (Plushie) asli;
            return new Plushie(pl.getId(), pl.getNama(), pl.getHarga(), qty, pl.getTekstur());
        }
    }

    //  Perhitungan
    @FXML
    private void handleMemberToggle() {
        if (!memberCheck.isSelected()) {
            memberCombo.setValue(null);
        }
        hitungRingkasan();
    }

    // Menyusun object Penjualan (belum punya nomor struk) dari isi keranjang
    private Penjualan susunPenjualan() {
        Penjualan pj = new Penjualan();
        for (Produk p : cart) {
            pj.addProduk(p);
        }

        Member member = memberCheck.isSelected() ? memberCombo.getValue() : null;
        pj.setMember(member);
        pj.setShoppingBag(true);
        pj.setDiskon(0);

        float subtotalProduk = pj.hitungSubtotal();
        // Non-member membeli shopping bag Rp2.000, member gratis
        if (member == null) {
            pj.setSubtotal(subtotalProduk + BIAYA_SHOPPING_BAG);
        } else {
            pj.setSubtotal(subtotalProduk);
        }

        // PPN 12% sudah termasuk dalam subtotal (tidak ditambahkan lagi ke total)
        pj.setPpn(pj.getSubtotal() * TARIF_PPN);
        pj.setTotal(pj.getSubtotal() - pj.getDiskon());

        // Poin hanya untuk member: 1 poin tiap Rp10.000
        pj.setPointsEarned(member != null ? (int) (pj.getTotal() / KELIPATAN_POIN) : 0);
        return pj;
    }

    private void hitungRingkasan() {
        if (cart.isEmpty()) {
            lblSubtotal.setText(Helper.rupiah(0));
            lblBag.setText("-");
            lblPpn.setText(Helper.rupiah(0));
            lblPoin.setText("0");
            lblTotal.setText(Helper.rupiah(0));
            return;
        }
        Penjualan pj = susunPenjualan();
        lblSubtotal.setText(Helper.rupiah(pj.getSubtotal()));
        lblBag.setText(pj.getMember() == null ? Helper.rupiah(BIAYA_SHOPPING_BAG) : "GRATIS");
        lblPpn.setText(Helper.rupiah(pj.getPpn()));
        lblPoin.setText(String.valueOf(pj.getPointsEarned()));
        lblTotal.setText(Helper.rupiah(pj.getTotal()));
    }

    //  CREATE: Checkout
    @FXML
    private void handleCheckout() {
        if (cart.isEmpty()) {
            Helper.warning("Keranjang kosong", "Tambahkan produk ke keranjang terlebih dahulu.");
            return;
        }
        if (memberCheck.isSelected() && memberCombo.getValue() == null) {
            Helper.warning("Member belum dipilih", "Pilih member, atau hilangkan centang member.");
            return;
        }
        PaymentMethod pm = paymentCombo.getValue();
        if (pm == null) {
            Helper.warning("Pembayaran", "Pilih metode pembayaran.");
            return;
        }

        Penjualan pj = susunPenjualan();
        LocalDateTime now = LocalDateTime.now();
        pj.setNomorStruk("ID09D" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
        pj.setTimestamp(now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        pj.setNamaToko(NAMA_TOKO);
        pj.setAlamatToko(ALAMAT_TOKO);
        pj.setNpwp(NPWP);
        pj.setPaymentMethod(pm);

        try {
            penjualanDAO.insert(pj);   // simpan + kurangi stok + tambah poin (1 transaksi DB)
        } catch (SQLException ex) {
            Helper.error("Transaksi gagal", ex.getMessage());
            ex.printStackTrace();
            return;
        }

        showStruk(pj);

        // Reset form & muat ulang data (stok dan poin berubah)
        cart.clear();
        memberCheck.setSelected(false);
        memberCombo.setValue(null);
        loadProduk();
        loadMember();
        loadRiwayat();
        hitungRingkasan();
    }

    //  Riwayat: Cetak (READ), Ubah metode bayar (UPDATE), Hapus (DELETE)
    @FXML
    private void handleCetakStruk() {
        Penjualan selected = historyTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih transaksi di tabel riwayat.");
            return;
        }
        selected.cetakStruk();   // method dari interface CetakStruk (cetak ke console)
        showStruk(selected);     // tampilkan juga di jendela GUI
    }

    @FXML
    private void handleUbahMetode() {
        Penjualan selected = historyTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih transaksi di tabel riwayat.");
            return;
        }

        // cari pilihan awal berdasarkan id metode saat ini
        PaymentMethod awal = null;
        for (PaymentMethod pm : paymentCombo.getItems()) {
            if (pm.getIdMetode() == selected.getPaymentMethod().getIdMetode()) {
                awal = pm;
                break;
            }
        }

        ChoiceDialog<PaymentMethod> dialog = new ChoiceDialog<>(awal, paymentCombo.getItems());
        dialog.setTitle("Ubah Metode Pembayaran");
        dialog.setHeaderText("Transaksi " + selected.getNomorStruk());
        dialog.setContentText("Metode baru:");
        Optional<PaymentMethod> hasil = dialog.showAndWait();

        if (hasil.isPresent()) {
            try {
                if (penjualanDAO.updatePaymentMethod(selected.getNomorStruk(), hasil.get().getIdMetode())) {
                    Helper.info("Berhasil", "Metode pembayaran berhasil diubah.");
                    loadRiwayat();
                } else {
                    Helper.error("Error", "Data gagal diubah di database.");
                }
            } catch (SQLException ex) {
                Helper.error("Error", "Gagal mengubah data: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    @FXML
    private void handleHapusTransaksi() {
        Penjualan selected = historyTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Helper.warning("Belum memilih", "Pilih transaksi di tabel riwayat.");
            return;
        }
        if (!Helper.confirm("Batalkan transaksi " + selected.getNomorStruk() + "?\n"
                + "Stok produk akan dikembalikan dan poin member ditarik kembali.")) {
            return;
        }
        try {
            if (penjualanDAO.delete(selected)) {
                Helper.info("Berhasil", "Transaksi berhasil dihapus.");
                loadRiwayat();
                loadProduk();
                loadMember();
            } else {
                Helper.error("Error", "Transaksi gagal dihapus dari database.");
            }
        } catch (SQLException ex) {
            Helper.error("Error", "Gagal menghapus transaksi: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    @FXML
    private void handleRefresh() {
        loadProduk();
        loadMember();
        loadPayment();
        loadRiwayat();
    }

    // Menampilkan struk dalam jendela dialog (font monospaced agar rata)
    private void showStruk(Penjualan pj) {
        TextArea area = new TextArea(pj.buatTeksStruk());
        area.setEditable(false);
        area.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 12px;");
        area.setPrefColumnCount(62);
        area.setPrefRowCount(26);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Struk Penjualan");
        alert.setHeaderText(null);
        alert.getDialogPane().setContent(area);
        alert.setResizable(true);
        alert.showAndWait();
    }
}
