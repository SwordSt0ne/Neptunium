package dev.neptunium.mixin;

import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket")
interface ListenerAndPacketAccessor {
	@Accessor("packet")
	Packet<?> neptunium$packet();
}
