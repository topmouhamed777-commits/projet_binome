package sn.isep.marketplace.modele;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ResultatRecherche {
    private List<CatalogueOffreVue> offres = new ArrayList<>();
    private long total;
    private Map<String, List<FacetteValeur>> facettes = new LinkedHashMap<>();

    public List<CatalogueOffreVue> getOffres() { return offres; }
    public void setOffres(List<CatalogueOffreVue> offres) { this.offres = offres; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public Map<String, List<FacetteValeur>> getFacettes() { return facettes; }
    public void setFacettes(Map<String, List<FacetteValeur>> facettes) { this.facettes = facettes; }
}
