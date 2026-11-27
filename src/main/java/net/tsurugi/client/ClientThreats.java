package net.tsurugi.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;

/** Client copy of the sensor results; entries expire quickly if the server stops refreshing them. */
public final class ClientThreats {
    public record Entry(byte cat, long expires) {}

    private static final Map<Integer, Entry> THREATS = new HashMap<>();

    private ClientThreats() {}

    public static void set(int[] ids, byte[] cats) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long expires = mc.level.getGameTime() + 30;
        THREATS.clear();
        for (int i = 0; i < ids.length; i++) {
            THREATS.put(ids[i], new Entry(cats[i], expires));
        }
    }

    public static Map<Integer, Entry> get() {
        return THREATS;
    }

    public static void clear() {
        THREATS.clear();
    }
}
