package main.java.model;

public abstract class Produk {
    // variables - private
    private int id;
    private String nama;
    private float harga;
    private int jumlah;

    // constructor #1
    public Produk(int i, String n, float h, int j) {
        id = i;
        nama = n;
        harga = h;
        jumlah = j;
    }

    // constructor #2
    public Produk() {
        id = 0;
        nama = "";
        harga = 0;
        jumlah = 0;
    }

    public void setId(int id) { this.id = id; }
    public int getId() { return id; }

    public void setNama(String nama) { this.nama = nama; }
    public String getNama() { return nama; }

    public void setHarga(float harga) { this.harga = harga; }
    public float getHarga() { return harga; }

    public void setJumlah(int jumlah) { this.jumlah = jumlah; }
    public int getJumlah() { return jumlah; }

    // menghitung total harga produk
    public float hitungTotal() {
        return harga * jumlah;
    }

    // diskon dasar Produk (abstract method)
    public abstract float hitungDiskon();

    // dipakai ComboBox
    @Override
    public String toString() {
        return nama;
    }
}
