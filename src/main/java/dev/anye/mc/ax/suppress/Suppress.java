package dev.anye.mc.ax.suppress;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import dev.anye.core.other._Transfer;
import dev.anye.mc.ax.config.Config;
import dev.anye.mc.ax.register.DataRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

public class Suppress {
	public static final Logger LOGGER = LogUtils.getLogger();
	private static final Config config = new Config();
	public static final Codec<Suppress> CODEC = Codec.withAlternative(CompoundTag.CODEC, TagParser.FLATTENED_CODEC).xmap(Suppress::new, Suppress::save);
	private final List<Area> areas = new ArrayList<>();
	public Suppress(){}
	public Suppress(CompoundTag nbt){
		load(nbt);
	}

	public void reload(){
		config.ifPresent(data -> {
			areas.forEach(area -> area.setData(data));
		});
	}

	public static void reloadConfig(MinecraftServer server){
		config.reload();
		server.getAllLevels().forEach(serverLevel -> {
			if (serverLevel.hasData(DataRegister.SUPPRESS)){
				serverLevel.getData(DataRegister.SUPPRESS).reload();
			}
		});
	}
	public void onKilled(Entity killer, LivingEntity killed){
		if (killer instanceof ServerPlayer serverPlayer) {
			_Transfer<Area.Result> transfer = new _Transfer<>(Area.Result.NONE);
			areas.removeIf(area -> {
				if (transfer.get().v() > 4) {
					return area.playerKiller(serverPlayer, killed, transfer);
				}
				return false;
			});

			transfer.ifPresent(result -> {
				if (result.v() > 4) {
					createArea(serverPlayer, killed);
				}
			});
		}
	}

	public void createArea(ServerPlayer serverPlayer, LivingEntity killed){
		config.ifPresent(data -> {
			if (areas.size() < data.levelLimit()) {
				Area area = new Area(data);
				_Transfer<Area.Result> result = new _Transfer<>(Area.Result.NONE);
				area.playerKiller(serverPlayer, killed,result);
				result.ifPresent(result1 -> {
					if (result1 == Area.Result.INCLUDE){
						areas.add(area);
					}
				});
			}
		});
	}


	public boolean onSpawn(EntityType<?> entity, BlockPos blockPos){
		if (entity.getCategory() == MobCategory.MONSTER) {
			for (Area area : areas){
				if (area.spawn(blockPos)) return true;
			}
		}
		return false;
	}
	public void onSpawn(Entity entity){
		if (entity instanceof LivingEntity livingEntity){
			areas.forEach(area -> area.spawn(livingEntity));
		}
	}


	public void inquiry(ServerPlayer serverPlayer){
		if (serverPlayer == null){
			areas.forEach(area -> LOGGER.debug("areas => {}",area));
		}else {
			boolean[] has = {false};
			areas.forEach(area -> {
				if (area.include(serverPlayer.blockPosition())) {
					has[0] = true;
					serverPlayer.sendSystemMessage(Component.literal(area.toString()));
				}
			});
			if (!has[0]){
				areas.forEach(area -> {
					if (area.inPlayers(serverPlayer.getStringUUID())) {
						serverPlayer.sendSystemMessage(Component.literal(area.toString()));
					}
				});
			}

		}
	}

	public void load(CompoundTag nbt){
		config.ifPresent(data -> {
			areas.clear();
			nbt.getList("areas").ifPresent(tags -> {
				for (int i = 0;i < tags.size();i ++){
					tags.getCompound(i).ifPresent(compoundTag -> {
						Area area = new Area(data);
						area.load(compoundTag);
						areas.add(area);
					});
				}
			});
		});
	}

	public CompoundTag save(){
		CompoundTag nbt = new CompoundTag();
		ListTag tags = new ListTag();
		areas.forEach(area -> tags.add(area.save()));
		nbt.put("areas",tags);
		return nbt;
	}

	public void tick(ServerLevel serverLevel) {
		areas.removeIf(area -> area.tick(serverLevel));
	}

	public void point(@Nullable ServerPlayer serverPlayer, int point) {
		if (serverPlayer != null){
			boolean[] has = {false};
			areas.forEach(area -> {
				if (area.include(serverPlayer.blockPosition())) {
					has[0] = true;
					area.addPoint(serverPlayer,point);
					serverPlayer.sendSystemMessage(Component.literal(area.toString()));
				}
			});
			if (!has[0]){
				areas.forEach(area -> {
					if (area.inPlayers(serverPlayer.getStringUUID())) {
						area.addPoint(serverPlayer,point);
						serverPlayer.sendSystemMessage(Component.literal(area.toString()));
					}
				});
			}

		}
	}

	public void clear(ServerLevel serverLevel) {
		areas.removeIf(area -> area.remove(serverLevel.getServer()));
	}
}
