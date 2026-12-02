package main.java.model;

public class Plushie extends Produk {
    private String tekstur;

    // constructor #1
    public Plushie(int id, String n, float h, int j, String t) {
        super(id, n, h, j);
        tekstur = t;
    }

    // constructor #2
    public Plushie() {
        super();
        tekstur = "";
    }

    public void setTekstur(String tekstur) { this.tekstur = tekstur; }
    public String getTekstur() { return tekstur; }

    @Override
    public float hitungDiskon() {
        return 0;
    }
}
