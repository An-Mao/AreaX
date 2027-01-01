package dev.anye.mc.ax.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.logging.LogUtils;
import dev.anye.mc.ax.AreaX;
import dev.anye.mc.ax.register.DataRegister;
import dev.anye.mc.ax.suppress.Suppress;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;

@EventBusSubscriber(modid = AreaX.MOD_ID)
public class Events {
	private static final Logger LOGGER = LogUtils.getLogger();

	@SubscribeEvent
	public static void regCommand(RegisterCommandsEvent event) {
		event.getDispatcher().register(
				Commands.literal("ax")
						.requires(new PermissionProviderCheck<>(new PermissionCheck.Require(Permissions.COMMANDS_OWNER)))
				.then(Commands.literal("reload")
						.executes(context -> {
							Suppress.reloadConfig(context.getSource().getServer());
							context.getSource().sendSuccess(()-> Component.translatable("command.ax.reload.success"),false);
							return 1;
						})
				)
				.then(Commands.literal("debug")
						.then(Commands.literal("inquiry")
										.executes(context -> {
											if (context.getSource().getLevel() instanceof ServerLevel serverLevel && serverLevel.hasData(DataRegister.SUPPRESS)) {
												serverLevel.getData(DataRegister.SUPPRESS).inquiry(context.getSource().getPlayer());
											}
											return 1;
										})
						)
						.then(Commands.literal("point")
								.then(Commands.argument("p", IntegerArgument.integer())
										.executes(context -> {
											if (context.getSource().getLevel() instanceof ServerLevel serverLevel && serverLevel.hasData(DataRegister.SUPPRESS)) {
												serverLevel.getData(DataRegister.SUPPRESS).point(context.getSource().getPlayer(),IntegerArgument.getInteger(context,"p"));
											}
											return 1;
										})
								)
						)
						.then(Commands.literal("clear")
								.executes(context -> {
									if (context.getSource().getLevel() instanceof ServerLevel serverLevel && serverLevel.hasData(DataRegister.SUPPRESS)) {
										serverLevel.getData(DataRegister.SUPPRESS).clear(serverLevel);
									}
									return 1;
								})
						)
				)
		);
	}
		/*
	@SubscribeEvent
	public static void onStart(ServerStartedEvent event){
		event.getServer().getAllLevels().forEach(serverLevel -> {
			if (!serverLevel.hasData(DataRegister.SUPPRESS)){
				serverLevel.setData(DataRegister.SUPPRESS,new Suppress());
			}
		});
	}

		 */

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onLevel(EntityJoinLevelEvent event){
		if (event.getEntity() instanceof ServerPlayer serverPlayer){
			if (!serverPlayer.level().hasData(DataRegister.SUPPRESS)){
				serverPlayer.level().setData(DataRegister.SUPPRESS,new Suppress());
			}
		}else if (event.getEntity() instanceof LivingEntity livingEntity && event.getLevel() instanceof ServerLevel serverLevel && serverLevel.hasData(DataRegister.SUPPRESS)) {
			Suppress suppress = serverLevel.getData(DataRegister.SUPPRESS);
			if (suppress.onSpawn(livingEntity.getType(), livingEntity.blockPosition())) {
				event.setCanceled(true);
			} else suppress.onSpawn(event.getEntity());
		}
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

		/*
	@SubscribeEvent
	public static void onSpawn(MobSpawnEvent.SpawnPlacementCheck event){
		LOGGER.debug("spawn");
		if (event.getLevel() instanceof ServerLevel serverLevel
				&& serverLevel.hasData(DataRegister.SUPPRESS)
				&& serverLevel.getData(DataRegister.SUPPRESS).onSpawn(event.getEntityType(),event.getPos())) {
			LOGGER.debug("ban spawn");
			event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
		}

	}

	@SubscribeEvent
	public static void onSpawn(FinalizeSpawnEvent event){
	}
		 */


}
