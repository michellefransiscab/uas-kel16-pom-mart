package main.java.model;

public class Figure extends Produk {
    private String bahan;

    // constructor #1
    public Figure(int id, String n, float h, int j, String b) {
        super(id, n, h, j);
        bahan = b;
    }

    // constructor #2
    public Figure() {
        super();
        bahan = "";
    }

    public void setBahan(String bahan) { this.bahan = bahan; }
    public String getBahan() { return bahan; }

    @Override
    public float hitungDiskon() {
        return 0;
    }
}
