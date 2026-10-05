package dev.anye.mc.ax.config;

import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import dev.anye.core.json._JsonConfig;
import dev.anye.core.json._JsonConfigR;
import dev.anye.core.math._Math;
import dev.anye.core.system._File;
import dev.anye.mc.ax.AreaX;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;

import java.util.List;

public class Config extends _JsonConfigR<Config.Data> {
	public static final Logger LOGGER = LogUtils.getLogger();
	private static final String FILE = _File.getFilePath(AreaX.CONFIG_DIR, "config.json");

	public Config() {
		super(FILE, Data.DEFAULT, new TypeToken<>(){});
	}


	public record Data(
			int radius,
			int space,
			int levelLimit,
			int detectCount,
			long detectOutTime,
			int level_1_point,
			long level_1_outTime,
			int level_1_probability,
			int level_2_point,
			long level_2_outTime,
			int level_2_probability,
			int level_3_point,
			long level_3_outTime,
			int level_3_probability,
			long duration,
			int doneProbability,
			List<Reward> rewards,
			List<Effect> effects
	){
		public static Data DEFAULT = new Data(
				128,
				128,
				3,
				100,
				12000,
				300,
				24000,
				20,
				700,
				24000,
				40,
				1100,
				24000,
				65,
				120000,
				90,
				List.of(
						new Reward(Items.IRON_INGOT,10,20,50),
						new Reward(Items.DIAMOND,2,2,100),
						new Reward(Items.GOLDEN_APPLE,1,2,100)
				),
				List.of(
						new Effect(MobEffects.LUCK,3),
						new Effect(MobEffects.HERO_OF_THE_VILLAGE,2)
				)
		);

	}

	public record Reward(String item,int min,int max,int probability){
		public Reward(Item item,int min,int max,int probability){
			this(BuiltInRegistries.ITEM.getKey(item).toString(),min,max,probability);
		}
		public void give(ServerPlayer serverPlayer){
			give(serverPlayer,0);
		}
		public void give(ServerPlayer serverPlayer,int offset){
			if (serverPlayer != null && probability + offset >= _Math.RD.getIntRandomNumber(1,100)){
				Identifier key = Identifier.tryParse(item);
				if (key != null){
					BuiltInRegistries.ITEM.get(key).ifPresent(itemReference -> {
						serverPlayer.getInventory().placeItemBackInInventory(new ItemStack(itemReference, _Math.RD.getIntRandomNumber(min,max)), Prediction.SERVER_ONLY);
					});
				}
			}
		}

	}
	public record Effect(String effect,int lvl){
		public Effect(Holder<MobEffect> effect, int lvl){
			this(effect.getKey().identifier().toString(),lvl);
		}

		public void give(ServerPlayer serverPlayer){
			if (serverPlayer != null){
				Identifier key = Identifier.tryParse(effect);
				if (key != null){
					BuiltInRegistries.MOB_EFFECT.get(key).ifPresent(effectReference -> {
						serverPlayer.addEffect(new MobEffectInstance(effectReference,100,lvl));
					});
				}
			}
		}

	}
}
