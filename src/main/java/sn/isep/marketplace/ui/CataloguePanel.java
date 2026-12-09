package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.service.CatalogueService;
import sn.isep.marketplace.service.LivraisonService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.util.FormatUtil;
import sn.isep.marketplace.util.SessionContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CataloguePanel extends JPanel {
    private final CatalogueService catalogueService;
    private final PanierService panierService;
    private final LivraisonService livraisonService;
    private final Runnable onPanierModifie;

    private final JTextField txtMotCle = new JTextField(18);
    private final JComboBox<Categorie> cbCategorie = new JComboBox<>();
    private final JTextField txtPrixMin = new JTextField(7);
    private final JTextField txtPrixMax = new JTextField(7);
    private final JTextField txtMarque = new JTextField(12);
    private final JTextField txtCouleur = new JTextField(12);
    private final JCheckBox chkDispo = new JCheckBox("En stock uniquement", true);
    private final JComboBox<CritereRecherche.Tri> cbTri = new JComboBox<>(CritereRecherche.Tri.values());

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextArea txtFacettes = new JTextArea(12, 20);
    private final JLabel lblPagination = new JLabel("Page 1");

    private int pageCourante = 0;
    private final int taillePage = 20;
    private long totalResultats = 0;
    private List<CatalogueOffreVue> offresCourantes = new ArrayList<>();

    public CataloguePanel(CatalogueService catalogueService, PanierService panierService,
                          LivraisonService livraisonService, Runnable onPanierModifie) {
        this.catalogueService = catalogueService;
        this.panierService = panierService;
        this.livraisonService = livraisonService;
        this.onPanierModifie = onPanierModifie;

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(ThemeUi.COULEUR_FOND);

        // Barre de recherche haut
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        topBar.setBackground(ThemeUi.COULEUR_CARTE);
        topBar.add(ThemeUi.titreSection("Catalogue & Recherche"));
        topBar.add(Box.createHorizontalStrut(12));
        topBar.add(new JLabel("Mot-cle :"));
        topBar.add(txtMotCle);
        topBar.add(new JLabel("Tri :"));
        topBar.add(cbTri);
        JButton btnRechercher = ThemeUi.boutonPrimaire("Rechercher");
        btnRechercher.addActionListener(e -> {
            pageCourante = 0;
            chargerResultats();
        });
        topBar.add(btnRechercher);
        add(topBar, BorderLayout.NORTH);

        // Panneau filtres a gauche (EF-30)
        JPanel filtresPanel = new JPanel();
        filtresPanel.setLayout(new BoxLayout(filtresPanel, BoxLayout.Y_AXIS));
        filtresPanel.setPreferredSize(new Dimension(245, 0));
        filtresPanel.setBackground(ThemeUi.COULEUR_CARTE);
        filtresPanel.setBorder(new TitledBorder("Filtres & Facettes"));

        filtresPanel.add(new JLabel("Categorie :"));
        cbCategorie.setMaximumSize(new Dimension(225, 28));
        filtresPanel.add(cbCategorie);
        filtresPanel.add(Box.createVerticalStrut(6));

        JPanel prixPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        prixPanel.setOpaque(false);
        prixPanel.add(new JLabel("Prix min:"));
        prixPanel.add(txtPrixMin);
        prixPanel.add(new JLabel("max:"));
        prixPanel.add(txtPrixMax);
        prixPanel.setMaximumSize(new Dimension(230, 32));
        filtresPanel.add(prixPanel);

        filtresPanel.add(new JLabel("Marque :"));
        txtMarque.setMaximumSize(new Dimension(225, 26));
        filtresPanel.add(txtMarque);
        filtresPanel.add(new JLabel("Couleur :"));
        txtCouleur.setMaximumSize(new Dimension(225, 26));
        filtresPanel.add(txtCouleur);
        chkDispo.setOpaque(false);
        filtresPanel.add(chkDispo);

        JButton btnReset = new JButton("Reinitialiser");
        btnReset.addActionListener(e -> reinitialiserFiltres());
        filtresPanel.add(Box.createVerticalStrut(6));
        filtresPanel.add(btnReset);

        filtresPanel.add(Box.createVerticalStrut(10));
        filtresPanel.add(new JLabel("Comptages par facette :"));
        txtFacettes.setEditable(false);
        txtFacettes.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        filtresPanel.add(new JScrollPane(txtFacettes));
        add(filtresPanel, BorderLayout.WEST);

        // Tableau resultats au centre
        String[] cols = {"ID Offre", "Produit", "Categorie", "Marque", "Boutique", "Etat", "Prix", "Stock", "Note"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Barre actions bas
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(ThemeUi.COULEUR_CARTE);
        JPanel pagPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pagPanel.setOpaque(false);
        JButton btnPrec = new JButton("< Precedent");
        JButton btnSuiv = new JButton("Suivant >");
        btnPrec.addActionListener(e -> {
            if (pageCourante > 0) {
                pageCourante--;
                chargerResultats();
            }
        });
        btnSuiv.addActionListener(e -> {
            if ((long) (pageCourante + 1) * taillePage < totalResultats) {
                pageCourante++;
                chargerResultats();
            }
        });
        pagPanel.add(btnPrec);
        pagPanel.add(lblPagination);
        pagPanel.add(btnSuiv);

        JPanel actPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actPanel.setOpaque(false);
        JButton btnFiche = new JButton("Voir fiche & avis");
        btnFiche.addActionListener(e -> afficherFiche());
        JButton btnAjouterPanier = ThemeUi.boutonPrimaire("Ajouter au panier");
        btnAjouterPanier.addActionListener(e -> ajouterAuPanier());
        actPanel.add(btnFiche);
        actPanel.add(btnAjouterPanier);

        bottom.add(pagPanel, BorderLayout.WEST);
        bottom.add(actPanel, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        chargerCategories();
        chargerResultats();
    }

    public void chargerCategories() {
        new SwingWorker<List<Categorie>, Void>() {
            @Override
            protected List<Categorie> doInBackground() {
                return catalogueService.listerCategories();
            }

            @Override
            protected void done() {
                try {
                    cbCategorie.removeAllItems();
                    cbCategorie.addItem(new Categorie(null, "-- Toutes categories --", null, null));
                    for (Categorie c : get()) {
                        cbCategorie.addItem(c);
                    }
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    public void chargerResultats() {
        CritereRecherche crit = new CritereRecherche();
        crit.setMotCle(txtMotCle.getText().trim());
        Categorie cat = (Categorie) cbCategorie.getSelectedItem();
        if (cat != null && cat.getId() != null) {
            crit.setCategorieId(cat.getId());
        }
        try {
            if (!txtPrixMin.getText().isBlank()) crit.setPrixMin(new BigDecimal(txtPrixMin.getText().trim()));
            if (!txtPrixMax.getText().isBlank()) crit.setPrixMax(new BigDecimal(txtPrixMax.getText().trim()));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Bornes de prix invalides.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        crit.setMarque(txtMarque.getText().trim());
        crit.setCouleur(txtCouleur.getText().trim());
        crit.setDisponibleUniquement(chkDispo.isSelected());
        crit.setTri((CritereRecherche.Tri) cbTri.getSelectedItem());
        crit.setPage(pageCourante);
        crit.setTaillePage(taillePage);

        new SwingWorker<ResultatRecherche, Void>() {
            @Override
            protected ResultatRecherche doInBackground() {
                return catalogueService.rechercher(crit);
            }

            @Override
            protected void done() {
                try {
                    ResultatRecherche res = get();
                    totalResultats = res.getTotal();
                    offresCourantes = res.getOffres();
                    tableModel.setRowCount(0);
                    for (CatalogueOffreVue v : offresCourantes) {
                        tableModel.addRow(new Object[]{
                                v.getOffreId(),
                                v.getNomProduit(),
                                v.getNomCategorie(),
                                v.getMarque(),
                                v.getNomBoutique(),
                                v.getEtat(),
                                FormatUtil.formaterMontant(v.getPrix()),
                                v.getStockDisponible(),
                                v.getNoteMoyenne() > 0 ? String.format("%.1f / 5", v.getNoteMoyenne()) : "-"
                        });
                    }
                    long maxPages = Math.max(1, (totalResultats + taillePage - 1) / taillePage);
                    lblPagination.setText("Page " + (pageCourante + 1) + " / " + maxPages + " (" + totalResultats + " offres)");

                    StringBuilder sb = new StringBuilder();
                    for (Map.Entry<String, List<FacetteValeur>> entry : res.getFacettes().entrySet()) {
                        sb.append("[").append(entry.getKey()).append("]\n");
                        for (FacetteValeur fv : entry.getValue()) {
                            sb.append(" - ").append(fv).append("\n");
                        }
                        sb.append("\n");
                    }
                    txtFacettes.setText(sb.toString());
                    txtFacettes.setCaretPosition(0);
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(CataloguePanel.this, ex);
                }
            }
        }.execute();
    }

    private void reinitialiserFiltres() {
        txtMotCle.setText("");
        cbCategorie.setSelectedIndex(0);
        txtPrixMin.setText("");
        txtPrixMax.setText("");
        txtMarque.setText("");
        txtCouleur.setText("");
        chkDispo.setSelected(true);
        pageCourante = 0;
        chargerResultats();
    }

    private CatalogueOffreVue getOffreSelectionnee() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Veuillez selectionner une offre dans le tableau.", "Information", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int modelRow = table.convertRowIndexToModel(row);
        return offresCourantes.get(modelRow);
    }

    private void afficherFiche() {
        CatalogueOffreVue v = getOffreSelectionnee();
        if (v == null) return;
        new SwingWorker<List<Avis>, Void>() {
            @Override
            protected List<Avis> doInBackground() {
                return livraisonService.listerAvisOffre(v.getOffreId());
            }

            @Override
            protected void done() {
                try {
                    List<Avis> avis = get();
                    StringBuilder sb = new StringBuilder();
                    sb.append("Produit : ").append(v.getNomProduit()).append("\n");
                    sb.append("Categorie : ").append(v.getNomCategorie()).append(" | Marque : ").append(v.getMarque()).append("\n");
                    sb.append("Attributs : Couleur=").append(v.getCouleur()).append(", Taille=").append(v.getTaille()).append(", Matiere=").append(v.getMatiere()).append("\n");
                    sb.append("Boutique : ").append(v.getNomBoutique()).append(" | Etat : ").append(v.getEtat()).append("\n");
                    sb.append("Prix : ").append(FormatUtil.formaterMontant(v.getPrix())).append(" | Stock disponible : ").append(v.getStockDisponible()).append("\n\n");
                    sb.append("Description :\n").append(v.getDescription()).append("\n\n");
                    sb.append("--- Avis clients (").append(avis.size()).append(") ---\n");
                    for (Avis a : avis) {
                        sb.append("* ").append(a.getNote()).append("/5 - ").append(a.getCommentaire()).append("\n");
                    }
                    JTextArea area = new JTextArea(sb.toString(), 16, 42);
                    area.setEditable(false);
                    area.setLineWrap(true);
                    area.setWrapStyleWord(true);
                    JOptionPane.showMessageDialog(CataloguePanel.this, new JScrollPane(area), "Fiche produit", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(CataloguePanel.this, ex);
                }
            }
        }.execute();
    }

    private void ajouterAuPanier() {
        if (!SessionContext.estConnecte()) {
            JOptionPane.showMessageDialog(this, "Veuillez vous connecter pour ajouter au panier.", "Connexion requise", JOptionPane.WARNING_MESSAGE);
            return;
        }
        CatalogueOffreVue v = getOffreSelectionnee();
        if (v == null) return;
        String qteStr = JOptionPane.showInputDialog(this, "Quantite a ajouter pour " + v.getNomProduit() + " :", "1");
        if (qteStr == null) return;
        int qte;
        try {
            qte = Integer.parseInt(qteStr.trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantite invalide.", "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                panierService.ajouterOuModifier(SessionContext.getUtilisateurConnecte().getId(), v.getOffreId(), qte);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(CataloguePanel.this, "Article ajoute au panier !", "Panier", JOptionPane.INFORMATION_MESSAGE);
                    if (onPanierModifie != null) onPanierModifie.run();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(CataloguePanel.this, ex);
                }
            }
        }.execute();
    }
}
