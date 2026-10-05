package dev.anye.mc.ax.register;

import com.mojang.serialization.MapCodec;
import dev.anye.mc.ax.AreaX;
import dev.anye.mc.ax.suppress.Suppress;
import dev.anye.mc.cores.register.Register;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class DataRegister {
	public static final Register<AttachmentType<?>> ATTACHMENT_TYPE_REGISTER = new Register<>(NeoForgeRegistries.ATTACHMENT_TYPES, AreaX.MOD_ID);
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<Suppress>> SUPPRESS = ATTACHMENT_TYPE_REGISTER.register("suppress",()->AttachmentType.builder(() -> new Suppress()).serialize(MapCodec.assumeMapUnsafe(Suppress.CODEC)).build());
	private DataRegister(){}

	public static void register(IEventBus bus){
		ATTACHMENT_TYPE_REGISTER.register(bus);
	}
}
