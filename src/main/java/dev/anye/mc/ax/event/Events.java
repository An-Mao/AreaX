package dev.anye.mc.ax.event;

import com.mojang.logging.LogUtils;
import dev.anye.mc.ax.AreaX;
import dev.anye.mc.ax.register.DataRegister;
import dev.anye.mc.ax.suppress.Suppress;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;

@EventBusSubscriber(modid = AreaX.MOD_ID)
public class Events {
	private static final Logger LOGGER = LogUtils.getLogger();

	@SubscribeEvent
	public static void regCommand(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("ax")
				.then(Commands.literal("debug")
						.then(Commands.literal("inquiry")
										.executes(context -> {
											if (context.getSource().getLevel() instanceof ServerLevel serverLevel && serverLevel.hasData(DataRegister.SUPPRESS)) {
												serverLevel.getData(DataRegister.SUPPRESS).inquiry(null);
											}
											return 1;
										})
						)
				)
		);
	}

	@SubscribeEvent
	public static void onStart(ServerStartedEvent event){
		event.getServer().getAllLevels().forEach(serverLevel -> {
			if (!serverLevel.hasData(DataRegister.SUPPRESS)){
				serverLevel.setData(DataRegister.SUPPRESS,new Suppress());
			}
		});
	}

	@SubscribeEvent
	public static void onTick(LevelTickEvent.Post event) {
		if (event.getLevel() instanceof ServerLevel serverLevel && serverLevel.hasData(DataRegister.SUPPRESS))
			serverLevel.getData(DataRegister.SUPPRESS).tick(serverLevel);

	}

	@SubscribeEvent
	public static void onDeath(LivingDeathEvent event){
		if (event.getEntity().level() instanceof ServerLevel serverLevel && serverLevel.hasData(DataRegister.SUPPRESS))
			serverLevel.getData(DataRegister.SUPPRESS).onKilled(event.getSource().getEntity(),event.getEntity());
	}

	@SubscribeEvent
	public static void onSpawn(MobSpawnEvent.SpawnPlacementCheck event){
		if (event.getLevel() instanceof ServerLevel serverLevel
				&& serverLevel.hasData(DataRegister.SUPPRESS)
				&& serverLevel.getData(DataRegister.SUPPRESS).onSpawn(event.getEntityType(),event.getPos())) {

			event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
		}
	}
	@SubscribeEvent
	public static void onSpawn(EntityJoinLevelEvent event){
		if (event.getLevel() instanceof ServerLevel serverLevel
				&& serverLevel.hasData(DataRegister.SUPPRESS)
				) {
			serverLevel.getData(DataRegister.SUPPRESS).onSpawn(event.getEntity());
		}
	}


}
