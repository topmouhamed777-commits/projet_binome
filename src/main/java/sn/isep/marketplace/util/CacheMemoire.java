package sn.isep.marketplace.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CacheMemoire<K, V> {
    private static class Entree<V> {
        final V valeur;
        final long expirationMillis;

        Entree(V valeur, long expirationMillis) {
            this.valeur = valeur;
            this.expirationMillis = expirationMillis;
        }
    }

    private final Map<K, Entree<V>> store = new ConcurrentHashMap<>();
    private final long ttlMillis;

    public CacheMemoire(long ttlSeconds) {
        this.ttlMillis = Math.max(1, ttlSeconds) * 1000L;
    }

    public V get(K key) {
        Entree<V> entree = store.get(key);
        if (entree == null) {
            return null;
        }
        if (System.currentTimeMillis() > entree.expirationMillis) {
            store.remove(key);
            return null;
        }
        return entree.valeur;
    }

    public void put(K key, V value) {
        if (key == null || value == null) {
            return;
        }
        store.put(key, new Entree<>(value, System.currentTimeMillis() + ttlMillis));
    }

    public void invalidate(K key) {
        store.remove(key);
    }

    public void clear() {
        store.clear();
    }

    public int size() {
        return store.size();
    }
}
