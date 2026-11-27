package net.tsurugi.suit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

public class SuitEvents {
    /** player -> game time until which the thruster key is considered held (refreshed by packets). */
    private static final Map<UUID, Long> BOOST_UNTIL = new HashMap<>();

    public static void setBoost(ServerPlayer p, boolean on) {
        if (on) {
            BOOST_UNTIL.put(p.getUUID(), p.level().getGameTime() + 8);
        } else {
            BOOST_UNTIL.remove(p.getUUID());
        }
    }

    public static void clearBoost(ServerPlayer p) {
        BOOST_UNTIL.remove(p.getUUID());
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side != LogicalSide.SERVER) return;
        ServerPlayer p = (ServerPlayer) e.player;

        if (TsurugiSuit.isPiloting(p)) {
            if (!TsurugiSuit.hasCore(p)) {
                TsurugiSuit.disengage(p, true);
            } else {
                suitTick(p);
            }
        } else if (p.tickCount % 10 == 0) {
            TsurugiSuit.purge(p);
        }
        ThreatScanner.tick(p);
    }

    private void suitTick(ServerPlayer p) {
        boolean powered = TsurugiSuit.hasPower(p);
        if (powered) {
            TsurugiSuit.drain(p, TsurugiSuit.PASSIVE_DRAIN_PER_TICK);
        } else if (p.tickCount % 100 == 0) {
            p.displayClientMessage(Component.translatable("msg.tsurugi.low_power"), true);
        }

        Long until = BOOST_UNTIL.get(p.getUUID());
        if (until != null && until >= p.level().getGameTime() && powered) {
            TsurugiSuit.drain(p, TsurugiSuit.BOOST_DRAIN_PER_TICK);
            p.fallDistance = 0;
            if (p.tickCount % 2 == 0 && p.level() instanceof ServerLevel sl) {
                Vec3 back = p.getLookAngle().scale(-0.6);
                sl.sendParticles(ParticleTypes.FLAME, p.getX() + back.x, p.getY() + 1.0 + back.y,
                        p.getZ() + back.z, 3, 0.12, 0.12, 0.12, 0.02);
                sl.sendParticles(ParticleTypes.SMOKE, p.getX() + back.x, p.getY() + 1.0 + back.y,
                        p.getZ() + back.z, 1, 0.1, 0.1, 0.1, 0.01);
            }
            if (p.tickCount % 3 == 0) {
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                        SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.35F, 1.8F);
            }
        }
    }

    /** Heavy plating soaks up fall damage. */
    @SubscribeEvent
    public void onFall(LivingFallEvent e) {
        if (TsurugiSuit.isPiloting(e.getEntity())) {
            e.setDistance(Math.max(0.0F, e.getDistance() - 20.0F));
            e.setDamageMultiplier(e.getDamageMultiplier() * 0.25F);
        }
    }

    /** ...and crashing into walls while gliding. */
    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        if (TsurugiSuit.isPiloting(e.getEntity()) && e.getSource().is(DamageTypes.FLY_INTO_WALL)) {
            e.setAmount(e.getAmount() * 0.25F);
        }
    }

    /** Suit pieces can't exist as dropped items (they dissolve). */
    @SubscribeEvent
    public void onItemJoin(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity() instanceof ItemEntity ie
                && TsurugiSuit.isSuitPiece(ie.getItem())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent e) {
        ThreatScanner.markMining(e.getPlayer(), e.getPlayer().level().getGameTime());
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        BOOST_UNTIL.remove(e.getEntity().getUUID());
        ThreatScanner.forget(e.getEntity().getUUID());
    }
}
