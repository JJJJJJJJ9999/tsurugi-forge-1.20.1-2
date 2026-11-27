package net.tsurugi.suit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;
import net.tsurugi.net.Network;
import net.tsurugi.net.Packets;

/**
 * Tsurugi sensors. Works with the core anywhere in the inventory (stronger range while piloting).
 * Threat detection is behavior based, so modded mobs are picked up too:
 * anything {@link Enemy} / MONSTER category, anything targeting a player or aggressive, and anything
 * "acting": swinging its arm (mining, attacking), recently broke a block, carrying a stolen block,
 * a fusing creeper or lit TNT.
 */
public final class ThreatScanner {
    public static final byte HOSTILE = 1;
    public static final byte AGGRESSIVE = 2;
    public static final byte ACTIVITY = 3;
    public static final byte DANGER = 4;

    public static final double RANGE_CARRIED = 40.0;
    public static final double RANGE_PILOTING = 64.0;
    private static final int MAX_TRACKED = 64;

    private static final Map<UUID, Long> RECENT_MINING = new HashMap<>();
    private static final Map<UUID, Set<Integer>> KNOWN = new HashMap<>();
    private static final Map<UUID, Long> LAST_ALERT = new HashMap<>();

    private ThreatScanner() {}

    public static void markMining(Player p, long time) {
        RECENT_MINING.put(p.getUUID(), time);
    }

    public static void forget(UUID id) {
        RECENT_MINING.remove(id);
        KNOWN.remove(id);
        LAST_ALERT.remove(id);
    }

    public static void tick(ServerPlayer p) {
        if (p.tickCount % 10 != 0) return;
        if (!TsurugiSuit.hasCore(p)) {
            KNOWN.remove(p.getUUID());
            return;
        }
        long now = p.level().getGameTime();
        double range = TsurugiSuit.isPiloting(p) ? RANGE_PILOTING : RANGE_CARRIED;

        List<Hit> hits = new ArrayList<>();
        for (Entity e : p.level().getEntities(p, p.getBoundingBox().inflate(range),
                en -> en instanceof LivingEntity || en instanceof PrimedTnt)) {
            double d = e.distanceTo(p);
            if (d > range) continue;
            byte cat = classify(p, e, now);
            if (cat != 0) hits.add(new Hit(e, cat, d));
        }
        hits.sort(Comparator.comparingDouble(h -> h.dist));
        if (hits.size() > MAX_TRACKED) hits = hits.subList(0, MAX_TRACKED);

        int[] ids = new int[hits.size()];
        byte[] cats = new byte[hits.size()];
        Set<Integer> current = new HashSet<>();
        int hostile = 0, aggressive = 0, activity = 0, danger = 0;
        boolean fresh = false;
        Set<Integer> before = KNOWN.getOrDefault(p.getUUID(), Set.of());
        for (int i = 0; i < hits.size(); i++) {
            Hit h = hits.get(i);
            ids[i] = h.entity.getId();
            cats[i] = h.cat;
            current.add(ids[i]);
            switch (h.cat) {
                case HOSTILE -> hostile++;
                case AGGRESSIVE -> aggressive++;
                case ACTIVITY -> activity++;
                default -> danger++;
            }
            boolean serious = h.cat != HOSTILE && h.dist <= 32;
            if (!before.contains(ids[i]) && (serious || h.dist <= 16)) fresh = true;
        }
        KNOWN.put(p.getUUID(), current);

        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Packets.Threats(ids, cats));

        if (!hits.isEmpty() && p.tickCount % 20 == 0) {
            List<String> parts = new ArrayList<>();
            if (danger > 0) parts.add("§4" + danger + " DANGER§r");
            if (aggressive > 0) parts.add("§c" + aggressive + " aggressive§r");
            if (hostile > 0) parts.add("§6" + hostile + " hostile§r");
            if (activity > 0) parts.add("§e" + activity + " active§r");
            p.displayClientMessage(Component.translatable("msg.tsurugi.scan",
                    String.join(", ", parts) + " §7(" + (int) hits.get(0).dist + "m)"), true);
        }
        if (fresh && now - LAST_ALERT.getOrDefault(p.getUUID(), -100L) >= 40) {
            LAST_ALERT.put(p.getUUID(), now);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_PLING.value(),
                    SoundSource.PLAYERS, 0.4F, 1.6F);
        }
    }

    private static byte classify(ServerPlayer owner, Entity e, long now) {
        if (e == owner || !e.isAlive() || e.isSpectator() || e.isAlliedTo(owner)) return 0;
        if (e instanceof TamableAnimal t && t.isOwnedBy(owner)) return 0;
        if (e instanceof PrimedTnt) return DANGER;
        if (!(e instanceof LivingEntity le)) return 0;
        if (le instanceof IronGolem g && g.isPlayerCreated()) return 0;
        if (le instanceof Creeper c && c.getSwellDir() > 0) return DANGER;

        if (le instanceof Player other) {
            boolean mining = now - RECENT_MINING.getOrDefault(other.getUUID(), -1000L) < 60;
            return (mining || other.swinging) ? ACTIVITY : 0;
        }

        boolean hostile = le instanceof Enemy || le.getType().getCategory() == MobCategory.MONSTER;
        if (le instanceof Mob m) {
            if (m.getTarget() instanceof Player) return AGGRESSIVE;
            if (hostile) return HOSTILE;
            if (m.isAggressive()) return AGGRESSIVE;
        } else if (hostile) {
            return HOSTILE;
        }
        if (le instanceof EnderMan em && em.getCarriedBlock() != null) return ACTIVITY;
        if (le.swinging) return ACTIVITY;
        return 0;
    }

    private record Hit(Entity entity, byte cat, double dist) {}
}
