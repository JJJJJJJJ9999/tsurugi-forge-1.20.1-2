package net.tsurugi.net;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.tsurugi.TsurugiMod;

public final class Network {
    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TsurugiMod.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private Network() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, Packets.Slash.class, Packets.Slash::encode, Packets.Slash::decode, Packets.Slash::handle);
        CHANNEL.registerMessage(id++, Packets.Boost.class, Packets.Boost::encode, Packets.Boost::decode, Packets.Boost::handle);
        CHANNEL.registerMessage(id++, Packets.Toggle.class, Packets.Toggle::encode, Packets.Toggle::decode, Packets.Toggle::handle);
        CHANNEL.registerMessage(id++, Packets.Threats.class, Packets.Threats::encode, Packets.Threats::decode, Packets.Threats::handle);
    }
}
