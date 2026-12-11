package sn.isep.marketplace;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.jdbc.CommandeDaoJdbc;
import sn.isep.marketplace.dao.jdbc.OffreDaoJdbc;
import sn.isep.marketplace.exception.*;
import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.service.*;
import sn.isep.marketplace.util.ConnectionPool;
import sn.isep.marketplace.util.MotDePasseUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ReglesGestionTest {
    private static AuthService authService;
    private static BoutiqueService boutiqueService;
    private static CatalogueService catalogueService;
    private static PanierService panierService;
    private static CommandeService commandeService;
    private static LivraisonService livraisonService;
    private static Utilisateur admin;

    @BeforeAll
    static void init() throws Exception {
        authService = new AuthService();
        boutiqueService = new BoutiqueService();
        catalogueService = new CatalogueService();
        panierService = new PanierService();
        commandeService = new CommandeService();
        livraisonService = new LivraisonService();

        String suffix = UUID.randomUUID().toString().substring(0, 6);
        // Creer un admin de test directement
        Connection c = ConnectionPool.getInstance().getConnection();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO utilisateur (nom, email, mot_de_passe_hash, telephone, role, date_creation) VALUES (?, ?, ?, ?, 'ADMIN', NOW())",
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "Admin Test");
            ps.setString(2, "admin_test_" + suffix + "@marche.sn");
            ps.setString(3, MotDePasseUtil.hacher("admin123"));
            ps.setString(4, "770000001");
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                rs.next();
                admin = new Utilisateur();
                admin.setId(rs.getLong(1));
                admin.setRole(Role.ADMIN);
                admin.setEmail("admin_test_" + suffix + "@marche.sn");
            }
        } finally {
            ConnectionPool.getInstance().releaseConnection(c);
        }
    }

    private Utilisateur creerClient() {
        String id = UUID.randomUUID().toString().substring(0, 8);
        return authService.inscrire("Client " + id, "cli_" + id + "@test.sn", "secret123", "771000000", Role.CLIENT);
    }

    private Utilisateur creerVendeurValide(String nomBoutique, BigDecimal tauxComm) {
        String id = UUID.randomUUID().toString().substring(0, 8);
        Utilisateur v = authService.inscrire("Vendeur " + id, "vnd_" + id + "@test.sn", "secret123", "772000000", Role.VENDEUR);
        Boutique b = boutiqueService.demanderOuverture(v, nomBoutique + "_" + id, "Desc", "WAVE-" + id);
        boutiqueService.changerStatutBoutique(admin, b.getId(), StatutBoutique.VALIDEE);
        if (tauxComm != null) {
            boutiqueService.definirTauxCommissionBoutique(admin, b.getId(), tauxComm);
        }
        return v;
    }

    private Produit creerProduitTest(BigDecimal tauxCat) {
        String id = UUID.randomUUID().toString().substring(0, 6);
        Categorie cat = catalogueService.creerCategorie(admin, "Cat_" + id, null, tauxCat);
        return catalogueService.creerProduit("Produit_" + id, "Description test", "MarqueX", cat.getId(), "Noir", "M", "Coton");
    }

    @Test
    void testRG01_BoutiqueValideeEtSuspensionDesactiveOffres() {
        String id = UUID.randomUUID().toString().substring(0, 8);
        Utilisateur v = authService.inscrire("Vnd " + id, "rg01_" + id + "@test.sn", "secret123", "77", Role.VENDEUR);
        Boutique b = boutiqueService.demanderOuverture(v, "BoutiqueRG01_" + id, "Desc", "RIB");
        Produit p = creerProduitTest(null);

        // Boutique EN_ATTENTE ne peut pas publier
        assertThrows(AccesRefuseException.class, () ->
                catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(5000), 10, 2, EtatProduit.NEUF));

        // Apres validation, publication OK
        boutiqueService.changerStatutBoutique(admin, b.getId(), StatutBoutique.VALIDEE);
        Offre o = catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(5000), 10, 2, EtatProduit.NEUF);
        assertTrue(o.isActive());

        // Suspension desactive toutes ses offres
        boutiqueService.changerStatutBoutique(admin, b.getId(), StatutBoutique.SUSPENDUE);
        Offre rechargee = new OffreDaoJdbc().trouverParId(o.getId()).orElseThrow();
        assertFalse(rechargee.isActive());
    }

    @Test
    void testRG02_UneSeuleOffreParProduitEtEtat() {
        Utilisateur v = creerVendeurValide("BoutiqueRG02", null);
        Produit p = creerProduitTest(null);
        catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(10000), 5, 1, EtatProduit.NEUF);
        assertThrows(ValidationException.class, () ->
                catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(12000), 3, 1, EtatProduit.NEUF));
        // Etat different autorise
        assertDoesNotThrow(() ->
                catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(7000), 2, 1, EtatProduit.OCCASION));
    }

    @Test
    void testRG03_StockDisponibleJamaisNegatif() {
        Utilisateur v = creerVendeurValide("BoutiqueRG03", null);
        Produit p = creerProduitTest(null);
        Offre o = catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(4000), 3, 1, EtatProduit.NEUF);
        assertEquals(3, o.getStockDisponible());
        assertThrows(StockInsuffisantException.class, () ->
                catalogueService.ajusterStock(v, o.getId(), -5, TypeMouvement.SORTIE, "Erreur"));
    }

    @Test
    void testRG04_QuantitePanierDepassePasStockDisponible() {
        Utilisateur v = creerVendeurValide("BoutiqueRG04", null);
        Produit p = creerProduitTest(null);
        Offre o = catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(6000), 2, 1, EtatProduit.NEUF);
        Utilisateur c = creerClient();
        assertThrows(StockInsuffisantException.class, () -> panierService.ajouterOuModifier(c.getId(), o.getId(), 3));
        assertDoesNotThrow(() -> panierService.ajouterOuModifier(c.getId(), o.getId(), 2));
    }

    @Test
    void testRG05_PrixFigeALaValidationDuPanier() {
        Utilisateur v = creerVendeurValide("BoutiqueRG05", null);
        Produit p = creerProduitTest(null);
        Offre o = catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(10000), 5, 1, EtatProduit.NEUF);
        Utilisateur c = creerClient();
        panierService.ajouterOuModifier(c.getId(), o.getId(), 1);
        Commande cmd = commandeService.validerPanier(c.getId(), "Dakar Plateau");

        // Modification ulterieure du prix de l'offre
        o.setPrix(BigDecimal.valueOf(25000));
        new OffreDaoJdbc().mettreAJour(o);

        Commande relue = commandeService.trouverCommandeParId(cmd.getId()).orElseThrow();
        assertEquals(0, BigDecimal.valueOf(10000).compareTo(relue.getMontantTotal()));
    }

    @Test
    void testRG06_ExpirationCommande15MinLibereStock() throws Exception {
        Utilisateur v = creerVendeurValide("BoutiqueRG06", null);
        Produit p = creerProduitTest(null);
        Offre o = catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(5000), 4, 1, EtatProduit.NEUF);
        Utilisateur c = creerClient();
        panierService.ajouterOuModifier(c.getId(), o.getId(), 2);
        Commande cmd = commandeService.validerPanier(c.getId(), "Dakar");

        assertEquals(2, new OffreDaoJdbc().trouverParId(o.getId()).orElseThrow().getStockDisponible());

        // Forcer date_expiration dans le passe
        Connection conn = ConnectionPool.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement("UPDATE commande SET date_expiration = ? WHERE id = ?")) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now().minusMinutes(1)));
            ps.setLong(2, cmd.getId());
            ps.executeUpdate();
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }

        int nb = commandeService.expirerCommandesNonPayees(LocalDateTime.now());
        assertTrue(nb >= 1);
        assertEquals(StatutCommande.EXPIREE, commandeService.trouverCommandeParId(cmd.getId()).orElseThrow().getStatut());
        assertEquals(4, new OffreDaoJdbc().trouverParId(o.getId()).orElseThrow().getStockDisponible());
    }

    @Test
    void testRG07_ConcurrenceMultiThreadDerniereUnite() throws Exception {
        Utilisateur v = creerVendeurValide("BoutiqueRG07", null);
        Produit p = creerProduitTest(null);
        Offre o = catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(15000), 1, 0, EtatProduit.NEUF);

        int nbThreads = 6;
        ExecutorService exec = Executors.newFixedThreadPool(nbThreads);
        CountDownLatch pret = new CountDownLatch(nbThreads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger(0);
        AtomicInteger echecs = new AtomicInteger(0);

        for (int i = 0; i < nbThreads; i++) {
            Utilisateur cli = creerClient();
            panierService.ajouterOuModifier(cli.getId(), o.getId(), 1);
            exec.submit(() -> {
                pret.countDown();
                try {
                    go.await();
                    commandeService.validerPanier(cli.getId(), "Dakar");
                    succes.incrementAndGet();
                } catch (Exception ex) {
                    echecs.incrementAndGet();
                }
            });
        }
        pret.await();
        go.countDown();
        exec.shutdown();
        assertTrue(exec.awaitTermination(15, TimeUnit.SECONDS));

        assertEquals(1, succes.get(), "Un seul client doit obtenir la derniere unite");
        assertEquals(nbThreads - 1, echecs.get());
        Offre finale = new OffreDaoJdbc().trouverParId(o.getId()).orElseThrow();
        assertTrue(finale.getStockDisponible() >= 0);
    }

    @Test
    void testRG08_RG09_PrioriteCommissionEtCalculBigDecimal() {
        Boutique bAvec = new Boutique();
        bAvec.setTauxCommission(BigDecimal.valueOf(5));
        Categorie catAvec = new Categorie(1L, "Cat", null, BigDecimal.valueOf(8));
        BigDecimal defaut = BigDecimal.valueOf(10);

        assertEquals(BigDecimal.valueOf(5), commandeService.determinerTauxCommission(bAvec, catAvec, defaut));
        Boutique bSans = new Boutique();
        assertEquals(BigDecimal.valueOf(8), commandeService.determinerTauxCommission(bSans, catAvec, defaut));
        assertEquals(BigDecimal.valueOf(10), commandeService.determinerTauxCommission(bSans, new Categorie(), defaut));

        LigneCommande lc = new LigneCommande();
        lc.setPrixUnitaire(new BigDecimal("12500.00"));
        lc.setQuantite(2);
        lc.calculerMontants(new BigDecimal("10.00"));
        assertEquals(0, new BigDecimal("2500.00").compareTo(lc.getMontantCommission()));
        assertEquals(0, new BigDecimal("22500.00").compareTo(lc.getMontantNetVendeur()));
    }

    @Test
    void testRG10_IdempotenceConfirmationPaiement() {
        Utilisateur v = creerVendeurValide("BoutiqueRG10", null);
        Produit p = creerProduitTest(null);
        Offre o = catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(8000), 5, 1, EtatProduit.NEUF);
        Utilisateur c = creerClient();
        panierService.ajouterOuModifier(c.getId(), o.getId(), 2);
        Commande cmd = commandeService.validerPanier(c.getId(), "Dakar");

        String txId = "TX-IDEMP-" + UUID.randomUUID();
        Paiement p1 = commandeService.confirmerPaiement(cmd.getId(), txId, "Test");
        Paiement p2 = commandeService.confirmerPaiement(cmd.getId(), txId, "Test");

        assertEquals(p1.getId(), p2.getId());
        Offre apres = new OffreDaoJdbc().trouverParId(o.getId()).orElseThrow();
        assertEquals(3, apres.getStockPhysique(), "Le stock ne doit etre decremente qu'une seule fois");
    }

    @Test
    void testRG11_RG12_RG13_RG14_AnnulationTransitionsStatutEtAvis() {
        Utilisateur v = creerVendeurValide("BoutiqueRG11", null);
        Produit p = creerProduitTest(null);
        Offre o = catalogueService.publierOffre(v, p.getId(), BigDecimal.valueOf(9000), 10, 1, EtatProduit.NEUF);
        Utilisateur c = creerClient();

        // Test annulation commande payee -> remboursement (RG-11)
        panierService.ajouterOuModifier(c.getId(), o.getId(), 1);
        Commande cmd1 = commandeService.validerPanier(c.getId(), "Dakar");
        commandeService.payerCommande(cmd1.getId(), "OK");
        assertDoesNotThrow(() -> commandeService.annulerCommande(c.getId(), cmd1.getId()));
        assertEquals(StatutCommande.ANNULEE, commandeService.trouverCommandeParId(cmd1.getId()).orElseThrow().getStatut());

        // Test transitions strictes RG-13 + statut parent RG-12 + avis RG-14
        panierService.ajouterOuModifier(c.getId(), o.getId(), 1);
        Commande cmd2 = commandeService.validerPanier(c.getId(), "Dakar");
        commandeService.payerCommande(cmd2.getId(), "OK");
        SousCommande sc = cmd2.getSousCommandes().get(0);
        LigneCommande lc = sc.getLignes().get(0);

        // Saut PAYEE -> EXPEDIEE interdit (RG-13)
        assertThrows(TransitionStatutException.class, () ->
                commandeService.transitionnerSousCommande(v, sc.getId(), StatutCommande.EXPEDIEE));

        // Avis avant livraison interdit (RG-14)
        assertThrows(TransitionStatutException.class, () ->
                livraisonService.laisserAvis(c.getId(), cmd2.getId(), sc.getId(), lc.getId(), o.getId(), 5, "Top"));

        // Workflow complet EN_PREPARATION -> EXPEDIEE -> LIVREE
        commandeService.transitionnerSousCommande(v, sc.getId(), StatutCommande.EN_PREPARATION);
        Expedition exp = livraisonService.creerExpedition(v, sc.getId(), "DakarExpress");
        // Annulation apres expedition interdite (RG-11)
        assertThrows(TransitionStatutException.class, () -> commandeService.annulerCommande(c.getId(), cmd2.getId()));

        livraisonService.simulerEtapeSuivi(v, exp.getId(), sc.getId(), 4); // LIVREE
        assertEquals(StatutCommande.LIVREE, commandeService.trouverCommandeParId(cmd2.getId()).orElseThrow().getStatut());

        // Avis autorise 1 fois (RG-14)
        assertDoesNotThrow(() ->
                livraisonService.laisserAvis(c.getId(), cmd2.getId(), sc.getId(), lc.getId(), o.getId(), 5, "Excellent"));
        assertThrows(ValidationException.class, () ->
                livraisonService.laisserAvis(c.getId(), cmd2.getId(), sc.getId(), lc.getId(), o.getId(), 4, "Doublon"));
    }

    @Test
    void testRG15_HachagePBKDF2EtIsolationVendeur() {
        String hash = MotDePasseUtil.hacher("monMotDePasse");
        assertTrue(MotDePasseUtil.verifier("monMotDePasse", hash));
        assertFalse(MotDePasseUtil.verifier("autre", hash));

        Utilisateur v1 = creerVendeurValide("V1", null);
        Utilisateur v2 = creerVendeurValide("V2", null);
        Produit p = creerProduitTest(null);
        Offre o1 = catalogueService.publierOffre(v1, p.getId(), BigDecimal.valueOf(5000), 5, 1, EtatProduit.NEUF);

        assertThrows(AccesRefuseException.class, () -> catalogueService.changerActivationOffre(v2, o1.getId(), false));
    }
}
