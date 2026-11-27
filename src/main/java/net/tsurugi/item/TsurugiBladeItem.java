package net.tsurugi.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;

/**
 * The Type-00 blade. Powered slashes are driven by {@code SlashHandler} (client click packet).
 * When the suit is out of power it falls back to a normal (heavy) melee weapon.
 */
public class TsurugiBladeItem extends Item {
    private static final UUID REACH_UUID = UUID.fromString("6d0b5a0e-3f0a-4c61-9d57-6b7a1c0f2a11");
    private Multimap<Attribute, AttributeModifier> modifiers;

    public TsurugiBladeItem(Properties props) {
        super(props);
    }

    /** Never break blocks the vanilla way; the slash does that. */
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return super.getDefaultAttributeModifiers(slot);
        }
        if (modifiers == null) {
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                    "Weapon modifier", 9.0, AttributeModifier.Operation.ADDITION));
            b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                    "Weapon modifier", -3.0, AttributeModifier.Operation.ADDITION));
            b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_UUID,
                    "Blade reach", 3.0, AttributeModifier.Operation.ADDITION));
            modifiers = b.build();
        }
        return modifiers;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.tsurugi.blade.1"));
        tips.add(Component.translatable("tooltip.tsurugi.blade.2"));
        tips.add(Component.translatable("tooltip.tsurugi.suit"));
    }
}
