package main.java.model;

public class PaymentMethod {
    private int idMetode;
    private String namaMetode;

    // constructor #1
    public PaymentMethod(int id, String nm) {
        idMetode = id;
        namaMetode = nm;
    }

    // constructor #2
    public PaymentMethod() {
        idMetode = 0;
        namaMetode = "";
    }

    public void setIdMetode(int idMetode) { this.idMetode = idMetode; }
    public int getIdMetode() { return idMetode; }

    public void setNamaMetode(String namaMetode) { this.namaMetode = namaMetode; }
    public String getNamaMetode() { return namaMetode; }

    // dipakai ComboBox
    @Override
    public String toString() {
        return namaMetode;
    }
}
