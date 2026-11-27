package net.tsurugi;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.tsurugi.item.TsurugiArmorItem;
import net.tsurugi.item.TsurugiBladeItem;
import net.tsurugi.item.TsurugiCoreItem;
import net.tsurugi.item.TsurugiMaterial;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TsurugiMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TsurugiMod.MOD_ID);

    private static Item.Properties props() {
        return new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC);
    }

    public static final RegistryObject<Item> CORE =
            ITEMS.register("tsurugi_core", () -> new TsurugiCoreItem(props()));
    public static final RegistryObject<Item> BLADE =
            ITEMS.register("tsurugi_blade", () -> new TsurugiBladeItem(props()));
    public static final RegistryObject<Item> HELMET = ITEMS.register("tsurugi_helmet",
            () -> new TsurugiArmorItem(TsurugiMaterial.INSTANCE, ArmorItem.Type.HELMET, props()));
    public static final RegistryObject<Item> CHESTPLATE = ITEMS.register("tsurugi_chestplate",
            () -> new TsurugiArmorItem(TsurugiMaterial.INSTANCE, ArmorItem.Type.CHESTPLATE, props()));
    public static final RegistryObject<Item> LEGGINGS = ITEMS.register("tsurugi_leggings",
            () -> new TsurugiArmorItem(TsurugiMaterial.INSTANCE, ArmorItem.Type.LEGGINGS, props()));
    public static final RegistryObject<Item> BOOTS = ITEMS.register("tsurugi_boots",
            () -> new TsurugiArmorItem(TsurugiMaterial.INSTANCE, ArmorItem.Type.BOOTS, props()));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("tsurugi",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tsurugi"))
                    .icon(() -> new ItemStack(CORE.get()))
                    .displayItems((params, out) -> out.accept(CORE.get()))
                    .build());

    private ModItems() {}
}
