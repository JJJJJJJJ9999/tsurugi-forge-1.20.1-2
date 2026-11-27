package net.tsurugi.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.tsurugi.suit.TsurugiSuit;

public class TsurugiArmorItem extends ArmorItem {
    public TsurugiArmorItem(ArmorMaterial material, Type type, Properties props) {
        super(material, type, props);
    }

    /** The chest frame doubles as an elytra: glide while the suit has power. */
    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return getType() == Type.CHESTPLATE && TsurugiSuit.hasPower(entity);
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        if (getType() != Type.CHESTPLATE) {
            return false;
        }
        if (!entity.level().isClientSide && flightTicks % 20 == 0 && entity instanceof Player p) {
            TsurugiSuit.drain(p, TsurugiSuit.GLIDE_DRAIN_PER_SECOND);
        }
        return TsurugiSuit.hasPower(entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.tsurugi.suit"));
    }
}
