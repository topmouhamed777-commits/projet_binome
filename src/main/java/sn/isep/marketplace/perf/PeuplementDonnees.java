package sn.isep.marketplace.perf;

import sn.isep.marketplace.util.ConnectionPool;
import sn.isep.marketplace.util.MotDePasseUtil;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.Random;

/**
 * Programme de peuplement JDBC (executeBatch) :
 * >= 50 vendeurs, 20 000 produits, 50 000 offres, 10 000 commandes.
 */
public class PeuplementDonnees {
    public static void main(String[] args) throws Exception {
        long t0 = System.currentTimeMillis();
        Connection conn = ConnectionPool.getInstance().getConnection();
        conn.setAutoCommit(false);

        try {
            // 1. Comptes de demonstration + 60 vendeurs + 200 clients
            String hashAdmin = MotDePasseUtil.hacher("admin123");
            String hashVendeur = MotDePasseUtil.hacher("vendeur123");
            String hashClient = MotDePasseUtil.hacher("client123");

            long adminId = insererUtilisateur(conn, "Admin Plateforme", "admin@marche.sn", hashAdmin, "770000000", "ADMIN");
            long clientDemoId = insererUtilisateur(conn, "Awa Diop", "client1@marche.sn", hashClient, "771111111", "CLIENT");
            insererAdresse(conn, clientDemoId, "Domicile", "Sacré-Coeur 3", "Dakar", "771111111", true);

            long[] vendeurIds = new long[60];
            long[] boutiqueIds = new long[60];
            for (int i = 0; i < 60; i++) {
                String email = (i == 0) ? "vendeur1@marche.sn" : (i == 1 ? "vendeur2@marche.sn" : "vendeur" + (i + 1) + "@marche.sn");
                vendeurIds[i] = insererUtilisateur(conn, "Vendeur " + (i + 1), email, hashVendeur, "772000" + i, "VENDEUR");
                boutiqueIds[i] = insererBoutique(conn, vendeurIds[i], "Boutique Teranga #" + (i + 1),
                        "Artisanat et commerce local #" + (i + 1), "WAVE-772000" + i, "VALIDEE");
            }

            long[] clientIds = new long[200];
            clientIds[0] = clientDemoId;
            for (int i = 1; i < 200; i++) {
                clientIds[i] = insererUtilisateur(conn, "Client " + i, "client_load_" + i + "@marche.sn", hashClient, "773000" + i, "CLIENT");
            }

            // 2. Categories
            String[] nomsCat = {"Electronique", "Mode & Textile", "Alimentation", "Maison & Deco", "Beaute", "Artisanat"};
            long[] catIds = new long[nomsCat.length];
            for (int i = 0; i < nomsCat.length; i++) {
                catIds[i] = insererCategorie(conn, nomsCat[i], null, BigDecimal.valueOf(10.0));
            }
            conn.commit();

            // 3. 20 000 produits en batch
            String[] marques = {"Samsung", "Apple", "Nike", "Adidas", "Teranga", "DakarStyle", "Sony", "HP"};
            String[] couleurs = {"Noir", "Blanc", "Rouge", "Bleu", "Vert", "Or"};
            String[] tailles = {"S", "M", "L", "XL", "Standard"};
            String[] matieres = {"Coton", "Cuir", "Metal", "Plastique", "Bois"};
            Random rnd = new Random(42);

            String sqlProd = "INSERT INTO produit (nom, description, marque, categorie_id, couleur, taille, matiere, date_creation) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            long firstProdId;
            try (PreparedStatement ps = conn.prepareStatement(sqlProd, Statement.RETURN_GENERATED_KEYS)) {
                Timestamp now = Timestamp.valueOf(LocalDateTime.now());
                for (int i = 1; i <= 20000; i++) {
                    String catNom = nomsCat[i % nomsCat.length];
                    ps.setString(1, catNom + " Article Modele " + i);
                    ps.setString(2, "Description detaillee de l'article " + i + " de qualite superieure disponible au Senegal.");
                    ps.setString(3, marques[rnd.nextInt(marques.length)]);
                    ps.setLong(4, catIds[i % catIds.length]);
                    ps.setString(5, couleurs[rnd.nextInt(couleurs.length)]);
                    ps.setString(6, tailles[rnd.nextInt(tailles.length)]);
                    ps.setString(7, matieres[rnd.nextInt(matieres.length)]);
                    ps.setTimestamp(8, now);
                    ps.addBatch();
                    if (i % 2000 == 0) {
                        ps.executeBatch();
                        conn.commit();
                    }
                }
                ps.executeBatch();
                conn.commit();
            }

            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT MIN(id) FROM produit")) {
                rs.next();
                firstProdId = rs.getLong(1);
            }

            // 4. 50 000 offres en batch (2 a 3 offres par produit)
            String sqlOffre = "INSERT INTO offre (produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, version) VALUES (?, ?, ?, ?, 0, 5, ?, TRUE, 0)";
            try (PreparedStatement ps = conn.prepareStatement(sqlOffre)) {
                int count = 0;
                for (int i = 0; i < 20000 && count < 50000; i++) {
                    long prodId = firstProdId + i;
                    int nbOffres = (i < 10000) ? 3 : 2;
                    for (int j = 0; j < nbOffres && count < 50000; j++) {
                        long bId = boutiqueIds[(i + j) % boutiqueIds.length];
                        ps.setLong(1, prodId);
                        ps.setLong(2, bId);
                        ps.setBigDecimal(3, BigDecimal.valueOf(2500 + rnd.nextInt(95000)));
                        ps.setInt(4, 20 + rnd.nextInt(100));
                        ps.setString(5, (j % 2 == 0) ? "NEUF" : "OCCASION");
                        ps.addBatch();
                        count++;
                        if (count % 2500 == 0) {
                            ps.executeBatch();
                            conn.commit();
                        }
                    }
                }
                ps.executeBatch();
                conn.commit();
            }

            // 5. 10 000 commandes en batch
            String sqlCmd = "INSERT INTO commande (reference, client_id, adresse_livraison, statut, montant_total, date_creation, date_expiration) VALUES (?, ?, ?, 'LIVREE', ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlCmd)) {
                Timestamp now = Timestamp.valueOf(LocalDateTime.now());
                for (int i = 1; i <= 10000; i++) {
                    ps.setString(1, "SEED-CMD-" + i);
                    ps.setLong(2, clientIds[i % clientIds.length]);
                    ps.setString(3, "Dakar Plateau Rue " + (i % 50));
                    ps.setBigDecimal(4, BigDecimal.valueOf(15000 + (i % 50) * 500L));
                    ps.setTimestamp(5, now);
                    ps.setTimestamp(6, now);
                    ps.addBatch();
                    if (i % 2000 == 0) {
                        ps.executeBatch();
                        conn.commit();
                    }
                }
                ps.executeBatch();
                conn.commit();
            }

            long duree = (System.currentTimeMillis() - t0) / 1000;
            System.out.println("Peuplement termine en " + duree + " s (60 vendeurs, 20 000 produits, 50 000 offres, 10 000 commandes).");
            System.out.println("Admin ID=" + adminId + " | Client demo=client1@marche.sn / client123 | Vendeur1=vendeur1@marche.sn / vendeur123 | Admin=admin@marche.sn / admin123");
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private static long insererUtilisateur(Connection conn, String nom, String email, String hash, String tel, String role) throws SQLException {
        String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe_hash, telephone, role, date_creation) VALUES (?, ?, ?, ?, ?, NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nom);
            ps.setString(2, email);
            ps.setString(3, hash);
            ps.setString(4, tel);
            ps.setString(5, role);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static void insererAdresse(Connection conn, long userId, String lib, String rue, String ville, String tel, boolean def) throws SQLException {
        String sql = "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, telephone, est_defaut) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, lib);
            ps.setString(3, rue);
            ps.setString(4, ville);
            ps.setString(5, tel);
            ps.setBoolean(6, def);
            ps.executeUpdate();
        }
    }

    private static long insererBoutique(Connection conn, long vendeurId, String nom, String desc, String rib, String statut) throws SQLException {
        String sql = "INSERT INTO boutique (vendeur_id, nom, description, coordonnees_reversement, statut, date_creation) VALUES (?, ?, ?, ?, ?, NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, vendeurId);
            ps.setString(2, nom);
            ps.setString(3, desc);
            ps.setString(4, rib);
            ps.setString(5, statut);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static long insererCategorie(Connection conn, String nom, Long parentId, BigDecimal taux) throws SQLException {
        String sql = "INSERT INTO categorie (nom, parent_id, taux_commission) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nom);
            if (parentId == null) ps.setNull(2, Types.BIGINT);
            else ps.setLong(2, parentId);
            ps.setBigDecimal(3, taux);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
