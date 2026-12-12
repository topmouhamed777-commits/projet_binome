package sn.isep.marketplace.perf;

import sn.isep.marketplace.dao.jdbc.OffreDaoJdbc;
import sn.isep.marketplace.modele.CritereRecherche;
import sn.isep.marketplace.service.CatalogueService;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Injecteur de charge Java (ExecutorService, 100 threads, 5 min par defaut) :
 * 70% recherches a facettes, 20% fiches produit, 10% passages de commande.
 */
public class InjecteurCharge {

    public static void main(String[] args) throws Exception {
        int dureeSecondes = 300; // 5 minutes par defaut
        int nbThreads = 100;
        for (String a : args) {
            if (a.startsWith("--seconds=")) {
                dureeSecondes = Integer.parseInt(a.substring("--seconds=".length()));
            } else if (a.startsWith("--threads=")) {
                nbThreads = Integer.parseInt(a.substring("--threads=".length()));
            }
        }

        CatalogueService catalogueService = new CatalogueService();
        PanierService panierService = new PanierService();
        CommandeService commandeService = new CommandeService();
        OffreDaoJdbc offreDao = new OffreDaoJdbc();

        // Recuperer quelques IDs d'offres et un client de test
        List<Long> offreIds = new ArrayList<>();
        long clientId;
        Connection conn = ConnectionPool.getInstance().getConnection();
        try (Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT id FROM offre WHERE active = TRUE LIMIT 200")) {
                while (rs.next()) offreIds.add(rs.getLong(1));
            }
            try (ResultSet rs = st.executeQuery("SELECT id FROM utilisateur WHERE role = 'CLIENT' LIMIT 1")) {
                rs.next();
                clientId = rs.getLong(1);
            }
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }

        if (offreIds.isEmpty()) {
            System.out.println("Aucune offre en base. Executez d'abord PeuplementDonnees.");
            return;
        }

        // Comparaison pagination LIMIT/OFFSET vs Keyset + Pool vs Connexion directe
        comparerPaginationEtPool(offreDao);

        String[] mots = {"Article", "Samsung", "Modele", "Senegal", "Coton", "Noir"};
        // Prechauffage du cache et du pool (2 s)
        for (String m : mots) {
            CritereRecherche cw = new CritereRecherche();
            cw.setMotCle(m);
            cw.setDisponibleUniquement(true);
            cw.setPage(0);
            cw.setTaillePage(20);
            catalogueService.rechercher(cw);
        }
        for (int i = 0; i < Math.min(20, offreIds.size()); i++) {
            catalogueService.consulterFicheOffre(offreIds.get(i));
        }

        List<Long> latencesRechercheMs = Collections.synchronizedList(new ArrayList<>());
        List<Long> latencesFicheMs = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger totalRequetes = new AtomicInteger(0);
        AtomicInteger erreurs = new AtomicInteger(0);

        ExecutorService pool = Executors.newFixedThreadPool(nbThreads);
        long finMillis = System.currentTimeMillis() + dureeSecondes * 1000L;

        System.out.println("Demarrage injecteur : " + nbThreads + " threads pendant " + dureeSecondes + " s...");
        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < nbThreads; t++) {
            final int tid = t;
            futures.add(pool.submit(() -> {
                Random rnd = new Random(tid + System.nanoTime());
                while (System.currentTimeMillis() < finMillis) {
                    int tirage = rnd.nextInt(100);
                    totalRequetes.incrementAndGet();
                    try {
                        if (tirage < 70) {
                            CritereRecherche crit = new CritereRecherche();
                            crit.setMotCle(mots[rnd.nextInt(mots.length)]);
                            crit.setDisponibleUniquement(true);
                            crit.setPage(0);
                            crit.setTaillePage(20);
                            long start = System.nanoTime();
                            catalogueService.rechercher(crit);
                            latencesRechercheMs.add((System.nanoTime() - start) / 1_000_000L);
                        } else if (tirage < 90) {
                            Long id = offreIds.get(rnd.nextInt(Math.min(20, offreIds.size())));
                            long start = System.nanoTime();
                            catalogueService.consulterFicheOffre(id);
                            latencesFicheMs.add((System.nanoTime() - start) / 1_000_000L);
                        } else {
                            Long id = offreIds.get(rnd.nextInt(offreIds.size()));
                            synchronized (InjecteurCharge.class) {
                                panierService.ajouterOuModifier(clientId, id, 1);
                                commandeService.validerPanier(clientId, "Dakar Test Charge");
                            }
                        }
                    } catch (Exception ex) {
                        erreurs.incrementAndGet();
                    }
                }
            }));
        }

        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        long p95Recherche = calculerP95(latencesRechercheMs);
        long p95Fiche = calculerP95(latencesFicheMs);
        double tauxErreur = totalRequetes.get() == 0 ? 0.0 : (erreurs.get() * 100.0) / totalRequetes.get();
        int surventes = compterSurventes();

        System.out.println("=== RESULTATS CAMPAGNE DE CHARGE ===");
        System.out.println("Total requetes      : " + totalRequetes.get());
        System.out.println("p95 recherche       : " + p95Recherche + " ms (cible < 500 ms)");
        System.out.println("p95 fiche produit   : " + p95Fiche + " ms (cible < 200 ms)");
        System.out.println("Taux d'erreur       : " + String.format("%.2f%%", tauxErreur) + " (cible < 1%)");
        System.out.println("Cas de survente     : " + surventes + " (cible 0)");
    }

    private static void comparerPaginationEtPool(OffreDaoJdbc offreDao) throws Exception {
        long t1 = System.nanoTime();
        offreDao.listerParOffset(20, 40000);
        long offsetMs = (System.nanoTime() - t1) / 1_000_000L;

        long t2 = System.nanoTime();
        offreDao.listerParCurseur(10000L, 20);
        long keysetMs = (System.nanoTime() - t2) / 1_000_000L;

        long t3 = System.nanoTime();
        try (Connection c = ConnectionPool.getInstance().openDirectConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
        }
        long directMs = (System.nanoTime() - t3) / 1_000_000L;

        long t4 = System.nanoTime();
        Connection pc = ConnectionPool.getInstance().getConnection();
        try (PreparedStatement ps = pc.prepareStatement("SELECT 1"); ResultSet rs = ps.executeQuery()) {
            rs.next();
        } finally {
            ConnectionPool.getInstance().releaseConnection(pc);
        }
        long poolMs = (System.nanoTime() - t4) / 1_000_000L;

        System.out.println("[Benchmark Pagination] OFFSET 40000=" + offsetMs + " ms vs Keyset=" + keysetMs + " ms");
        System.out.println("[Benchmark Connexion ] Directe=" + directMs + " ms vs Pool=" + poolMs + " ms");
    }

    private static long calculerP95(List<Long> valeurs) {
        if (valeurs.isEmpty()) return 0;
        List<Long> copie = new ArrayList<>(valeurs);
        Collections.sort(copie);
        int idx = (int) Math.ceil(0.95 * copie.size()) - 1;
        return copie.get(Math.max(0, Math.min(idx, copie.size() - 1)));
    }

    private static int compterSurventes() throws Exception {
        Connection conn = ConnectionPool.getInstance().getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM offre WHERE stock_physique < 0 OR stock_reserve < 0 OR stock_physique < stock_reserve")) {
            rs.next();
            return rs.getInt(1);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }
}
