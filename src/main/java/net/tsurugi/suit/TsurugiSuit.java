package net.tsurugi.suit;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.tsurugi.ModItems;
import net.tsurugi.item.TsurugiArmorItem;
import net.tsurugi.item.TsurugiBladeItem;

/** Shared suit state + helpers. "Piloting" == wearing the Tsurugi chest frame. */
public final class TsurugiSuit {
    /** Suit output is cut when the hunger bar is at or below this (never starves you). */
    public static final int POWER_FLOOR = 4;
    /** Exhaustion per tick just for wearing the suit (4.0 exhaustion = 1 hunger point). */
    public static final float PASSIVE_DRAIN_PER_TICK = 0.002F;
    public static final float GLIDE_DRAIN_PER_SECOND = 0.15F;
    public static final float BOOST_DRAIN_PER_TICK = 0.02F;
    public static final float SLASH_DRAIN = 0.6F;
    public static final float SLASH_BLOCK_DRAIN = 0.03F;

    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private TsurugiSuit() {}

    public static boolean isSuitPiece(ItemStack s) {
        return s.getItem() instanceof TsurugiArmorItem || s.getItem() instanceof TsurugiBladeItem;
    }

    public static boolean isPiloting(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof TsurugiArmorItem;
    }

    public static boolean hasPower(LivingEntity e) {
        return e instanceof Player p
                && (p.getAbilities().instabuild || p.getFoodData().getFoodLevel() > POWER_FLOOR);
    }

    /** Drain hunger (server side). Vanilla ignores this in creative. */
    public static void drain(Player p, float exhaustion) {
        if (!p.level().isClientSide) {
            p.causeFoodExhaustion(exhaustion);
        }
    }

    public static boolean hasCore(Player p) {
        Inventory inv = p.getInventory();
        Item core = ModItems.CORE.get();
        for (ItemStack s : inv.items) {
            if (s.is(core)) return true;
        }
        for (ItemStack s : inv.offhand) {
            if (s.is(core)) return true;
        }
        return false;
    }

    public static void toggle(ServerPlayer p) {
        if (isPiloting(p)) {
            disengage(p, false);
        } else {
            engage(p);
        }
    }

    public static void engage(ServerPlayer p) {
        if (isPiloting(p)) return;
        equip(p, EquipmentSlot.HEAD, ModItems.HELMET.get());
        equip(p, EquipmentSlot.CHEST, ModItems.CHESTPLATE.get());
        equip(p, EquipmentSlot.LEGS, ModItems.LEGGINGS.get());
        equip(p, EquipmentSlot.FEET, ModItems.BOOTS.get());
        giveBlade(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        p.displayClientMessage(Component.translatable("msg.tsurugi.boarded"), true);
    }

    public static void disengage(ServerPlayer p, boolean lostCore) {
        boolean wasPiloting = isPiloting(p);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (isSuitPiece(p.getItemBySlot(slot))) {
                p.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        purge(p);
        SuitEvents.clearBoost(p);
        if (wasPiloting) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.2F);
            p.displayClientMessage(Component.translatable(
                    lostCore ? "msg.tsurugi.no_core" : "msg.tsurugi.disengaged"), true);
        }
    }

    /** Remove every suit piece from the player's inventory / armor / offhand. */
    public static void purge(Player p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (isSuitPiece(inv.items.get(i))) inv.items.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < inv.armor.size(); i++) {
            if (isSuitPiece(inv.armor.get(i))) inv.armor.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            if (isSuitPiece(inv.offhand.get(i))) inv.offhand.set(i, ItemStack.EMPTY);
        }
    }

    private static void equip(ServerPlayer p, EquipmentSlot slot, Item item) {
        ItemStack old = p.getItemBySlot(slot);
        p.setItemSlot(slot, new ItemStack(item));
        if (!old.isEmpty()) {
            giveOrDrop(p, old);
        }
    }

    private static void giveOrDrop(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    /** Put the blade in a hotbar slot (never the one holding the core) and select it. */
    private static void giveBlade(ServerPlayer p) {
        Inventory inv = p.getInventory();
        Item core = ModItems.CORE.get();
        int target = -1;
        for (int i = 0; i < 9 && target < 0; i++) {
            int slot = (inv.selected + i) % 9;
            if (inv.getItem(slot).isEmpty()) target = slot;
        }
        if (target < 0) {
            target = inv.selected;
            if (inv.getItem(target).is(core)) target = (target + 1) % 9;
        }
        ItemStack displaced = inv.getItem(target);
        inv.setItem(target, new ItemStack(ModItems.BLADE.get()));
        if (!displaced.isEmpty()) {
            giveOrDrop(p, displaced);
        }
        inv.selected = target;
        p.connection.send(new ClientboundSetCarriedItemPacket(target));
    }
}
