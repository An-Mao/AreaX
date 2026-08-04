package dev.anye.mc.ax.suppress;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import dev.anye.mc.ax.config.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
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

	public void onKilled(Entity killer, LivingEntity killed){
		config.ifPresent(data -> {
			if (killed instanceof ServerPlayer k) {
				areas.removeIf(area -> area.playerDeath(k));
			}else {
				if (killer instanceof ServerPlayer serverPlayer) {
					boolean r = false;
					for (Area area : areas) {
						r = area.playerKiller(serverPlayer, killed);
					}
					if (!r && areas.size() < data.levelLimit()) {
						Area area = new Area(data);
						area.playerKiller(serverPlayer, killed);
						areas.add(area);
					}
				}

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
			areas.forEach(area -> {
				if (area.include(serverPlayer.position())) LOGGER.debug("{}",area);
			});
		}
	}

	public void load(CompoundTag nbt){
		config.ifPresent(data -> {
			nbt.getList("areas").ifPresent(tags -> {
				for (int i = 0;i < tags.size();i ++){
					Area area = new Area(data);
					tags.getCompound(i).ifPresent(area::load);
					areas.add(area);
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
		areas.removeIf(Area::tick);
	}
}
