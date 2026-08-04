package dev.anye.mc.ax;

import com.mojang.logging.LogUtils;
import dev.anye.core.system._File;
import dev.anye.mc.ax.register.DataRegister;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;


@Mod(AreaX.MOD_ID)
public class AreaX {
	public static final String MOD_ID = "ax";
	public static final Logger LOGGER = LogUtils.getLogger();
	public static final String CONFIG_DIR = _File.getFileFullPathWithRun("config", "NekoUI");
	static {

		_File.checkAndCreateDir(CONFIG_DIR);
	}

	public AreaX(IEventBus modEventBus, ModContainer modContainer){
		DataRegister.register(modEventBus);
	}
}
