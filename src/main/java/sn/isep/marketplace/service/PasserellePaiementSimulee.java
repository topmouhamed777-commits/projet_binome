package sn.isep.marketplace.service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PasserellePaiementSimulee implements PasserellePaiement {
    private final Map<String, Boolean> transactions = new ConcurrentHashMap<>();

    @Override
    public ResultatPaiement payer(String referenceCommande, BigDecimal montant, String modeTestCarte) {
        if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            return new ResultatPaiement(false, null, "Montant invalide");
        }
        if (modeTestCarte != null && modeTestCarte.trim().equalsIgnoreCase("ECHEC")) {
            String txId = "TX-FAIL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            transactions.put(txId, false);
            return new ResultatPaiement(false, txId, "Paiement refuse en mode test");
        }
        String txId = "TX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        transactions.put(txId, true);
        return new ResultatPaiement(true, txId, "Paiement accepte (mode test)");
    }

    @Override
    public boolean verifierStatut(String transactionId) {
        return Boolean.TRUE.equals(transactions.get(transactionId));
    }

    @Override
    public boolean rembourser(String transactionId, BigDecimal montant) {
        return transactionId != null && montant != null && montant.compareTo(BigDecimal.ZERO) > 0;
    }

    @Override
    public String getNomPasserelle() {
        return "PasserelleTestSimulee";
    }
}
