package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.service.BoutiqueService;
import sn.isep.marketplace.service.CatalogueService;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.LivraisonService;
import sn.isep.marketplace.ui.impression.ApercuImpressionDialog;
import sn.isep.marketplace.ui.impression.DocumentPrintable;
import sn.isep.marketplace.util.FormatUtil;
import sn.isep.marketplace.util.SessionContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VendeurPanel extends JPanel {
    private final BoutiqueService boutiqueService;
    private final CatalogueService catalogueService;
    private final CommandeService commandeService;
    private final LivraisonService livraisonService;

    private final JLabel lblBoutiqueInfo = new JLabel("Aucune boutique");
    private final JLabel lblKpis = new JLabel(" ");
    private final JButton btnOuvrirBoutique = ThemeUi.boutonPrimaire("Ouvrir ma boutique");

    private final DefaultTableModel modelOffres;
    private final JTable tableOffres;
    private List<Offre> offres = new ArrayList<>();

    private final DefaultTableModel modelSc;
    private final JTable tableSc;
    private List<SousCommande> sousCommandes = new ArrayList<>();

    private final JTextField txtDebut = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 10);
    private final JTextField txtFin = new JTextField(LocalDate.now().toString(), 10);
    private final JLabel lblReleveResume = new JLabel("Cliquez sur Calculer pour afficher le releve.");
    private ReleveVendeur dernierReleve;

    public VendeurPanel(BoutiqueService boutiqueService, CatalogueService catalogueService,
                        CommandeService commandeService, LivraisonService livraisonService) {
        this.boutiqueService = boutiqueService;
        this.catalogueService = catalogueService;
        this.commandeService = commandeService;
        this.livraisonService = livraisonService;

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(ThemeUi.COULEUR_FOND);

        JPanel top = new JPanel(new BorderLayout(8, 4));
        top.setBackground(ThemeUi.COULEUR_CARTE);
        top.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel topLeft = new JPanel(new GridLayout(2, 1));
        topLeft.setOpaque(false);
        topLeft.add(ThemeUi.titreSection("Espace Vendeur"));
        topLeft.add(lblKpis);
        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topRight.setOpaque(false);
        topRight.add(lblBoutiqueInfo);
        btnOuvrirBoutique.addActionListener(e -> ouvrirBoutique());
        topRight.add(btnOuvrirBoutique);
        JButton btnRef = new JButton("Actualiser");
        btnRef.addActionListener(e -> rafraichir());
        topRight.add(btnRef);
        top.add(topLeft, BorderLayout.WEST);
        top.add(topRight, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        // Onglet 1 : Offres & Stocks
        JPanel pOffres = new JPanel(new BorderLayout(8, 8));
        modelOffres = new DefaultTableModel(new String[]{"ID", "Produit ID", "Etat", "Prix", "Physique", "Reserve", "Dispo", "Seuil", "Active"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableOffres = new JTable(modelOffres);
        tableOffres.setAutoCreateRowSorter(true);
        tableOffres.setRowHeight(24);
        pOffres.add(new JScrollPane(tableOffres), BorderLayout.CENTER);

        JPanel actOffres = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnNouveauProduit = new JButton("+ Creer fiche produit");
        btnNouveauProduit.addActionListener(e -> creerProduit());
        JButton btnPublierOffre = ThemeUi.boutonPrimaire("+ Publier une offre");
        btnPublierOffre.addActionListener(e -> publierOffre());
        JButton btnStock = new JButton("Ajuster stock");
        btnStock.addActionListener(e -> ajusterStock());
        JButton btnToggle = new JButton("Activer / Desactiver");
        btnToggle.addActionListener(e -> toggleOffre());
        JButton btnMvts = new JButton("Historique stock");
        btnMvts.addActionListener(e -> voirMouvements());
        actOffres.add(btnNouveauProduit);
        actOffres.add(btnPublierOffre);
        actOffres.add(btnStock);
        actOffres.add(btnToggle);
        actOffres.add(btnMvts);
        pOffres.add(actOffres, BorderLayout.SOUTH);
        tabs.addTab("Mes Offres & Stocks", pOffres);

        // Onglet 2 : Sous-commandes & Expeditions
        JPanel pSc = new JPanel(new BorderLayout(8, 8));
        modelSc = new DefaultTableModel(new String[]{"ID SC", "Cmd ID", "Date", "Statut", "Sous-total", "Commission", "Net vendeur"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableSc = new JTable(modelSc);
        tableSc.setAutoCreateRowSorter(true);
        tableSc.setRowHeight(24);
        pSc.add(new JScrollPane(tableSc), BorderLayout.CENTER);

        JPanel actSc = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnPrep = new JButton("Passer EN_PREPARATION");
        btnPrep.addActionListener(e -> passerEnPreparation());
        JButton btnExp = ThemeUi.boutonPrimaire("Creer expedition");
        btnExp.addActionListener(e -> creerExpedition());
        JButton btnSimul = new JButton("Simuler suivi transporteur");
        btnSimul.addActionListener(e -> simulerSuivi());
        JButton btnBon = new JButton("Bon de preparation");
        btnBon.addActionListener(e -> imprimerBonPreparation());
        JButton btnEtiq = new JButton("Etiquette expedition");
        btnEtiq.addActionListener(e -> imprimerEtiquette());
        actSc.add(btnPrep);
        actSc.add(btnExp);
        actSc.add(btnSimul);
        actSc.add(btnBon);
        actSc.add(btnEtiq);
        pSc.add(actSc, BorderLayout.SOUTH);
        tabs.addTab("Sous-commandes & Expeditions", pSc);

        // Onglet 3 : Releve & Commissions
        JPanel pRel = new JPanel(new BorderLayout(10, 10));
        pRel.setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel fRel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        fRel.add(new JLabel("Debut (AAAA-MM-JJ) :"));
        fRel.add(txtDebut);
        fRel.add(new JLabel("Fin (AAAA-MM-JJ) :"));
        fRel.add(txtFin);
        JButton btnCalc = ThemeUi.boutonPrimaire("Calculer releve");
        btnCalc.addActionListener(e -> calculerReleve());
        JButton btnImpRel = new JButton("Apercu / Imprimer Releve");
        btnImpRel.addActionListener(e -> imprimerReleve());
        fRel.add(btnCalc);
        fRel.add(btnImpRel);
        pRel.add(fRel, BorderLayout.NORTH);
        lblReleveResume.setFont(ThemeUi.POLICE_SOUS_TITRE);
        pRel.add(lblReleveResume, BorderLayout.CENTER);
        tabs.addTab("Releve & Commissions", pRel);

        add(tabs, BorderLayout.CENTER);
    }

    public void rafraichir() {
        if (!SessionContext.estConnecte()) return;
        Utilisateur u = SessionContext.getUtilisateurConnecte();
        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() {
                Optional<Boutique> bOpt = boutiqueService.trouverBoutiqueVendeur(u.getId());
                if (bOpt.isEmpty()) {
                    return new Object[]{null, List.of(), List.of(), List.of(), null};
                }
                Boutique b = bOpt.get();
                List<Offre> ofs = catalogueService.listerOffresBoutique(u, 50, 0);
                List<SousCommande> scs = commandeService.listerSousCommandesVendeur(u, 50, 0);
                List<Offre> alertes = catalogueService.listerOffresSousSeuil(b.getId());
                ReleveVendeur relMois = commandeService.genererReleveVendeur(u, LocalDate.now().withDayOfMonth(1), LocalDate.now());
                return new Object[]{b, ofs, scs, alertes, relMois};
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void done() {
                try {
                    Object[] res = get();
                    Boutique b = (Boutique) res[0];
                    if (b == null) {
                        lblBoutiqueInfo.setText("Pas encore de boutique");
                        lblKpis.setText("Ouvrez votre boutique pour commencer a vendre.");
                        btnOuvrirBoutique.setVisible(true);
                        modelOffres.setRowCount(0);
                        modelSc.setRowCount(0);
                        return;
                    }
                    btnOuvrirBoutique.setVisible(false);
                    lblBoutiqueInfo.setText(b.getNom() + " [" + b.getStatut() + "]");

                    offres = (List<Offre>) res[1];
                    sousCommandes = (List<SousCommande>) res[2];
                    List<Offre> alertes = (List<Offre>) res[3];
                    ReleveVendeur relMois = (ReleveVendeur) res[4];

                    long aTraiter = sousCommandes.stream()
                            .filter(s -> s.getStatut() == StatutCommande.PAYEE || s.getStatut() == StatutCommande.EN_PREPARATION)
                            .count();
                    lblKpis.setText("A traiter : " + aTraiter + " | Alertes stock : " + alertes.size()
                            + " | CA du mois : " + FormatUtil.formaterMontant(relMois.getChiffreAffairesBrut()));

                    modelOffres.setRowCount(0);
                    for (Offre o : offres) {
                        modelOffres.addRow(new Object[]{
                                o.getId(), o.getProduitId(), o.getEtat(), FormatUtil.formaterMontant(o.getPrix()),
                                o.getStockPhysique(), o.getStockReserve(), o.getStockDisponible(), o.getSeuilAlerte(), o.isActive() ? "Oui" : "Non"
                        });
                    }
                    modelSc.setRowCount(0);
                    for (SousCommande sc : sousCommandes) {
                        modelSc.addRow(new Object[]{
                                sc.getId(), sc.getCommandeId(), FormatUtil.formaterDateHeure(sc.getDateCreation()),
                                sc.getStatut(), FormatUtil.formaterMontant(sc.getSousTotal()),
                                FormatUtil.formaterMontant(sc.getCommissionTotale()), FormatUtil.formaterMontant(sc.getNetVendeur())
                        });
                    }
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void ouvrirBoutique() {
        JTextField txtNom = new JTextField();
        JTextField txtDesc = new JTextField();
        JTextField txtRib = new JTextField();
        Object[] form = {"Nom boutique *:", txtNom, "Description :", txtDesc, "Coordonnees reversement (Wave/OM/IBAN) *:", txtRib};
        if (JOptionPane.showConfirmDialog(this, form, "Demande d'ouverture de boutique", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                boutiqueService.demanderOuverture(SessionContext.getUtilisateurConnecte(), txtNom.getText(), txtDesc.getText(), txtRib.getText());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(VendeurPanel.this, "Demande envoyee ! En attente de validation par l'administrateur.", "Boutique", JOptionPane.INFORMATION_MESSAGE);
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void creerProduit() {
        List<Categorie> cats = catalogueService.listerCategories();
        JComboBox<Categorie> cbCat = new JComboBox<>(cats.toArray(new Categorie[0]));
        JTextField txtNom = new JTextField();
        JTextField txtDesc = new JTextField();
        JTextField txtMarque = new JTextField();
        JTextField txtCouleur = new JTextField();
        JTextField txtTaille = new JTextField();
        JTextField txtMatiere = new JTextField();
        Object[] form = {"Nom *:", txtNom, "Categorie *:", cbCat, "Description:", txtDesc, "Marque:", txtMarque,
                "Couleur:", txtCouleur, "Taille:", txtTaille, "Matiere:", txtMatiere};
        if (JOptionPane.showConfirmDialog(this, form, "Nouvelle fiche produit", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        Categorie cat = (Categorie) cbCat.getSelectedItem();
        if (cat == null) return;
        new SwingWorker<Produit, Void>() {
            @Override
            protected Produit doInBackground() {
                return catalogueService.creerProduit(txtNom.getText(), txtDesc.getText(), txtMarque.getText(),
                        cat.getId(), txtCouleur.getText(), txtTaille.getText(), txtMatiere.getText());
            }

            @Override
            protected void done() {
                try {
                    Produit p = get();
                    JOptionPane.showMessageDialog(VendeurPanel.this, "Produit cree avec ID #" + p.getId(), "Produit", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void publierOffre() {
        List<Produit> prods = catalogueService.listerProduits(50, 0);
        JComboBox<Produit> cbProd = new JComboBox<>(prods.toArray(new Produit[0]));
        JTextField txtPrix = new JTextField("15000");
        JTextField txtStock = new JTextField("10");
        JTextField txtSeuil = new JTextField("3");
        JComboBox<EtatProduit> cbEtat = new JComboBox<>(EtatProduit.values());
        Object[] form = {"Produit *:", cbProd, "Prix (FCFA) *:", txtPrix, "Stock initial *:", txtStock,
                "Seuil alerte :", txtSeuil, "Etat :", cbEtat};
        if (JOptionPane.showConfirmDialog(this, form, "Publier une offre", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        Produit p = (Produit) cbProd.getSelectedItem();
        if (p == null) return;
        BigDecimal prix;
        int stockInit;
        int seuil;
        try {
            prix = new BigDecimal(txtPrix.getText().trim());
            stockInit = Integer.parseInt(txtStock.getText().trim());
            seuil = Integer.parseInt(txtSeuil.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Prix, stock et seuil doivent etre des nombres valides.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                catalogueService.publierOffre(SessionContext.getUtilisateurConnecte(), p.getId(),
                        prix, stockInit, seuil, (EtatProduit) cbEtat.getSelectedItem());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private Offre getOffreSel() {
        int r = tableOffres.getSelectedRow();
        if (r < 0) return null;
        return offres.get(tableOffres.convertRowIndexToModel(r));
    }

    private void ajusterStock() {
        Offre o = getOffreSel();
        if (o == null) return;
        String val = JOptionPane.showInputDialog(this, "Delta stock (+10 pour entree, -2 pour sortie) :", "5");
        if (val == null) return;
        int delta;
        try {
            delta = Integer.parseInt(val.trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Veuillez saisir un entier valide.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                catalogueService.ajusterStock(SessionContext.getUtilisateurConnecte(), o.getId(), delta,
                        delta >= 0 ? TypeMouvement.ENTREE : TypeMouvement.SORTIE, "Ajustement manuel vendeur");
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void toggleOffre() {
        Offre o = getOffreSel();
        if (o == null) return;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                catalogueService.changerActivationOffre(SessionContext.getUtilisateurConnecte(), o.getId(), !o.isActive());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void voirMouvements() {
        Offre o = getOffreSel();
        if (o == null) return;
        new SwingWorker<List<MouvementStock>, Void>() {
            @Override
            protected List<MouvementStock> doInBackground() {
                return catalogueService.listerMouvementsOffre(SessionContext.getUtilisateurConnecte(), o.getId());
            }

            @Override
            protected void done() {
                try {
                    StringBuilder sb = new StringBuilder("Historique offre #" + o.getId() + " :\n");
                    for (MouvementStock m : get()) {
                        sb.append("- ").append(FormatUtil.formaterDateHeure(m.getDateMouvement()))
                                .append(" | ").append(m.getTypeMouvement()).append(" | qte=").append(m.getQuantite())
                                .append(" | ").append(m.getCommentaire()).append("\n");
                    }
                    JOptionPane.showMessageDialog(VendeurPanel.this, sb.toString(), "Mouvements de stock", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private SousCommande getScSel() {
        int r = tableSc.getSelectedRow();
        if (r < 0) return null;
        return sousCommandes.get(tableSc.convertRowIndexToModel(r));
    }

    private void passerEnPreparation() {
        SousCommande sc = getScSel();
        if (sc == null) return;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                commandeService.transitionnerSousCommande(SessionContext.getUtilisateurConnecte(), sc.getId(), StatutCommande.EN_PREPARATION);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void creerExpedition() {
        SousCommande sc = getScSel();
        if (sc == null) return;
        String transporteur = JOptionPane.showInputDialog(this, "Nom du transporteur (ex: DakarExpress, DHL) :", "DakarExpress");
        if (transporteur == null || transporteur.isBlank()) return;
        new SwingWorker<Expedition, Void>() {
            @Override
            protected Expedition doInBackground() {
                return livraisonService.creerExpedition(SessionContext.getUtilisateurConnecte(), sc.getId(), transporteur);
            }

            @Override
            protected void done() {
                try {
                    Expedition exp = get();
                    JOptionPane.showMessageDialog(VendeurPanel.this,
                            "Expedition creee ! N° de suivi : " + exp.getNumeroSuivi(), "Expedition", JOptionPane.INFORMATION_MESSAGE);
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void simulerSuivi() {
        SousCommande sc = getScSel();
        if (sc == null) return;
        Optional<Expedition> expOpt = livraisonService.suivreParSousCommande(sc.getId());
        if (expOpt.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Creez d'abord une expedition pour cette sous-commande.", "Suivi", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String[] choix = {"3 - EN_TRANSIT", "4 - LIVREE", "5 - ECHEC"};
        String sel = (String) JOptionPane.showInputDialog(this, "Etape transporteur a simuler :", "Simulateur transporteur",
                JOptionPane.QUESTION_MESSAGE, null, choix, choix[1]);
        if (sel == null) return;
        int etape = Integer.parseInt(sel.substring(0, 1));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                livraisonService.simulerEtapeSuivi(SessionContext.getUtilisateurConnecte(), expOpt.get().getId(), sc.getId(), etape);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichir();
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void imprimerBonPreparation() {
        SousCommande sc = getScSel();
        if (sc == null) return;
        List<String> infos = List.of("Boutique : " + sc.getNomBoutique(), "Sous-commande #" + sc.getId(), "Statut : " + sc.getStatut());
        String[] cols = {"Produit", "Quantite", "Prix unitaire", "Sous-total"};
        List<String[]> lignes = new ArrayList<>();
        for (LigneCommande lc : sc.getLignes()) {
            lignes.add(new String[]{lc.getNomProduitSnapshot(), String.valueOf(lc.getQuantite()),
                    FormatUtil.formaterMontant(lc.getPrixUnitaire()), FormatUtil.formaterMontant(lc.getSousTotal())});
        }
        DocumentPrintable doc = new DocumentPrintable("BON DE PREPARATION", "SC-" + sc.getId(),
                FormatUtil.formaterDate(sc.getDateCreation()), infos, cols, lignes,
                List.of("Total sous-commande : " + FormatUtil.formaterMontant(sc.getSousTotal())));
        new ApercuImpressionDialog(SwingUtilities.getWindowAncestor(this), "Bon de preparation", doc).setVisible(true);
    }

    private void imprimerEtiquette() {
        SousCommande sc = getScSel();
        if (sc == null) return;
        Optional<Expedition> expOpt = livraisonService.suivreParSousCommande(sc.getId());
        String suivi = expOpt.map(Expedition::getNumeroSuivi).orElse("NON-EXPEDIE");
        String transp = expOpt.map(Expedition::getTransporteur).orElse("-");
        List<String> infos = List.of(
                "Expediteur : " + sc.getNomBoutique(),
                "Transporteur : " + transp,
                "Numero de suivi : " + suivi,
                "Sous-commande : #" + sc.getId() + " (Commande #" + sc.getCommandeId() + ")"
        );
        DocumentPrintable doc = new DocumentPrintable("ETIQUETTE D'EXPEDITION", suivi,
                FormatUtil.formaterDate(LocalDate.now()), infos, new String[]{"Article", "Qte"},
                sc.getLignes().stream().map(l -> new String[]{l.getNomProduitSnapshot(), String.valueOf(l.getQuantite())}).toList(),
                List.of("Colis suivi ISEP Market"));
        new ApercuImpressionDialog(SwingUtilities.getWindowAncestor(this), "Etiquette expedition", doc).setVisible(true);
    }

    private void calculerReleve() {
        if (!SessionContext.estConnecte()) return;
        LocalDate d;
        LocalDate f;
        try {
            d = LocalDate.parse(txtDebut.getText().trim());
            f = LocalDate.parse(txtFin.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Format de date invalide (attendu : AAAA-MM-JJ).", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<ReleveVendeur, Void>() {
            @Override
            protected ReleveVendeur doInBackground() {
                return commandeService.genererReleveVendeur(SessionContext.getUtilisateurConnecte(), d, f);
            }

            @Override
            protected void done() {
                try {
                    dernierReleve = get();
                    lblReleveResume.setText("<html>Boutique : <b>" + dernierReleve.getBoutique().getNom() + "</b><br>"
                            + "Nombre de sous-commandes : " + dernierReleve.getSousCommandes().size() + "<br>"
                            + "Chiffre d'affaires brut : <b>" + FormatUtil.formaterMontant(dernierReleve.getChiffreAffairesBrut()) + "</b><br>"
                            + "Commissions plateforme : <b>" + FormatUtil.formaterMontant(dernierReleve.getCommissions()) + "</b><br>"
                            + "Montant net a reverser : <b>" + FormatUtil.formaterMontant(dernierReleve.getMontantNetAReverser()) + "</b></html>");
                } catch (Exception ex) {
                    ThemeUi.afficherErreur(VendeurPanel.this, ex);
                }
            }
        }.execute();
    }

    private void imprimerReleve() {
        if (dernierReleve == null) {
            JOptionPane.showMessageDialog(this, "Veuillez d'abord cliquer sur 'Calculer releve'.", "Information", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<String> infos = List.of(
                "Boutique : " + dernierReleve.getBoutique().getNom(),
                "Periode : du " + FormatUtil.formaterDate(dernierReleve.getDebut()) + " au " + FormatUtil.formaterDate(dernierReleve.getFin()),
                "Reversement : " + dernierReleve.getBoutique().getCoordonneesReversement()
        );
        String[] cols = {"ID SC", "Date", "Statut", "Brut", "Commission", "Net"};
        List<String[]> lignes = new ArrayList<>();
        for (SousCommande sc : dernierReleve.getSousCommandes()) {
            lignes.add(new String[]{
                    "#" + sc.getId(), FormatUtil.formaterDate(sc.getDateCreation()), sc.getStatut().name(),
                    FormatUtil.formaterMontant(sc.getSousTotal()), FormatUtil.formaterMontant(sc.getCommissionTotale()),
                    FormatUtil.formaterMontant(sc.getNetVendeur())
            });
        }
        List<String> totaux = List.of(
                "CA Brut : " + FormatUtil.formaterMontant(dernierReleve.getChiffreAffairesBrut()),
                "Commissions : " + FormatUtil.formaterMontant(dernierReleve.getCommissions()),
                "Net a reverser : " + FormatUtil.formaterMontant(dernierReleve.getMontantNetAReverser())
        );
        DocumentPrintable doc = new DocumentPrintable("RELEVE VENDEUR", "REL-" + dernierReleve.getBoutique().getId(),
                FormatUtil.formaterDate(LocalDate.now()), infos, cols, lignes, totaux);
        new ApercuImpressionDialog(SwingUtilities.getWindowAncestor(this), "Releve vendeur", doc).setVisible(true);
    }
}
