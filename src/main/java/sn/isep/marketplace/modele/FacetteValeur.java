package sn.isep.marketplace.modele;

public class FacetteValeur {
    private final String valeur;
    private final long nombre;

    public FacetteValeur(String valeur, long nombre) {
        this.valeur = valeur;
        this.nombre = nombre;
    }

    public String getValeur() { return valeur; }
    public long getNombre() { return nombre; }

    @Override
    public String toString() {
        return valeur + " (" + nombre + ")";
    }
}
