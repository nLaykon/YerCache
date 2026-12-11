package uk.laykon.jade.utils;

import org.bukkit.NamespacedKey;
import uk.laykon.jade.Main;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;


//!Unnecessary but nice to have, reuses namespaced keys instead of creating new ones, faster typing + ig saves memory.
public class NKeys {
    private static final ConcurrentMap<String, NamespacedKey> keys = new ConcurrentHashMap<>();

    public static NamespacedKey getKey(String id) {
        return keys.computeIfAbsent(id, key -> new NamespacedKey(Main.getInstance(), key));
    }
}
