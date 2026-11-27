package net.tsurugi.suit;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.tsurugi.item.TsurugiBladeItem;

/**
 * Server side of the Type-00 slash. The client sends the swing angle (0/45/90/135 deg, 0 = horizontal).
 * The slash is a flat line across the view, so a horizontal swing cuts a horizontal gash, a vertical
 * swing a vertical one, and so on. Soft blocks along it are cut into the surface; living things in the
 * blade's plane take heavy damage.
 */
public final class SlashHandler {
    public static final float DAMAGE = 34.0F;
    public static final double REACH = 7.0;
    public static final double HALF_LENGTH = 4.5;
    public static final double HALF_THICKNESS = 1.3;
    public static final int COOLDOWN_TICKS = 12;
    /** Dirt 0.5, sand 0.5, logs 2.0, stone 1.5 are cut; ores / deepslate (3.0+) are not. */
    public static final float MAX_HARDNESS = 2.5F;
    public static final int DEPTH = 2;
    public static final int MAX_BLOCKS = 72;

    private SlashHandler() {}

    public static int snap(int deg) {
        int d = Math.floorMod(deg, 180);
        return (Math.round(d / 45.0F) * 45) % 180;
    }

    public static void slash(ServerPlayer p, int angleDeg) {
        var held = p.getMainHandItem();
        if (!TsurugiSuit.isPiloting(p) || !(held.getItem() instanceof TsurugiBladeItem)
                || !TsurugiSuit.hasPower(p) || p.getCooldowns().isOnCooldown(held.getItem())) {
            return;
        }
        p.getCooldowns().addCooldown(held.getItem(), COOLDOWN_TICKS);
        ServerLevel level = p.serverLevel();

        double rad = Math.toRadians(snap(angleDeg));
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        Vec3 look = p.getLookAngle();
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        Vec3 up = right.cross(look).normalize();
        Vec3 dir = right.scale(cos).add(up.scale(sin)); // direction of the slash line
        Vec3 eye = p.getEyePosition();

        // ---- where does the slash land? ----
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(REACH + 1)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        boolean hitBlock = hit.getType() == HitResult.Type.BLOCK;
        Vec3 center = hitBlock ? hit.getLocation() : eye.add(look.scale(4.0));

        // ---- blocks: trace the line across the surface, follow its contour, cut DEPTH deep ----
        int broken = 0;
        if (hitBlock) {
            Set<BlockPos> targets = new LinkedHashSet<>();
            for (double t = -HALF_LENGTH; t <= HALF_LENGTH + 1e-6 && targets.size() < MAX_BLOCKS; t += 0.5) {
                Vec3 ray = center.add(dir.scale(t)).subtract(eye);
                double len = ray.length();
                if (len < 0.5) continue;
                Vec3 rd = ray.scale(1.0 / len);
                BlockHitResult h = level.clip(new ClipContext(eye, eye.add(rd.scale(REACH + 2.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                if (h.getType() != HitResult.Type.BLOCK) continue;
                for (int k = 0; k < DEPTH; k++) {
                    targets.add(BlockPos.containing(h.getLocation().add(rd.scale(0.05 + k))));
                }
            }
            for (BlockPos pos : targets) {
                BlockState st = level.getBlockState(pos);
                if (st.isAir() || !st.getFluidState().isEmpty()) continue;
                float hardness = st.getDestroySpeed(level, pos);
                if (hardness < 0 || hardness > MAX_HARDNESS) continue;
                if (level.getBlockEntity(pos) != null) continue;
                if (p.gameMode.destroyBlock(pos)) broken++;
            }
        }

        // ---- entities in the blade's plane ----
        boolean hitSomething = false;
        AABB area = new AABB(eye, eye.add(look.scale(REACH))).inflate(HALF_LENGTH + 1.5);
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (t == p || !t.isAlive() || t.isSpectator() || t instanceof ArmorStand) continue;
            if (t.isAlliedTo(p) || (t instanceof TamableAnimal ta && ta.isOwnedBy(p))) continue;
            Vec3 c = t.getBoundingBox().getCenter().subtract(eye);
            double a = c.dot(look);
            double x = c.dot(right);
            double y = c.dot(up);
            double along = x * cos + y * sin;
            double across = -x * sin + y * cos;
            double pad = Math.max(t.getBbWidth(), t.getBbHeight()) * 0.5 + 0.3;
            if (a < -pad || a > REACH + pad) continue;
            if (Math.abs(along) > HALF_LENGTH + pad || Math.abs(across) > HALF_THICKNESS + pad) continue;
            if (MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(p, t))) continue;
            if (t.hurt(level.damageSources().playerAttack(p), DAMAGE)) {
                hitSomething = true;
                t.knockback(0.9, Mth.sin(p.getYRot() * Mth.DEG_TO_RAD), -Mth.cos(p.getYRot() * Mth.DEG_TO_RAD));
            }
        }

        // ---- feedback ----
        int i = 0;
        for (double t = -HALF_LENGTH; t <= HALF_LENGTH; t += 0.6, i++) {
            Vec3 pt = center.add(dir.scale(t));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 2, 0.08, 0.08, 0.08, 0.02);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            }
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.3F, 0.7F);
        if (hitSomething) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_CRIT,
                    SoundSource.PLAYERS, 1.0F, 0.8F);
        }
        TsurugiSuit.drain(p, TsurugiSuit.SLASH_DRAIN + broken * TsurugiSuit.SLASH_BLOCK_DRAIN);
    }
}
