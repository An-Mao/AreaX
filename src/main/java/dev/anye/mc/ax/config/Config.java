package dev.anye.mc.ax.config;

import com.google.gson.reflect.TypeToken;
import dev.anye.core.json._JsonConfig;
import dev.anye.core.system._File;
import dev.anye.mc.ax.AreaX;

public class Config extends _JsonConfig<Config.Data> {
	private static final String FILE = _File.getFilePath(AreaX.CONFIG_DIR, "config.json");

	public Config() {
		super(FILE, Data.DEFAULT, new TypeToken<>(){});
	}


	public record Data(
			int radius,
			int space,
			int levelLimit,
			int point,
			int bossPoint,
			int detectCount,
			long detectOutTime,
			long level_1_count,
			long level_1_outTime,
			int level_1_probability,
			long level_2_count,
			long level_2_outTime,
			int level_2_probability,
			long level_3_count,
			long level_3_outTime,
			int level_3_probability,
			long duration,
			int doneProbability,
			int playerPoint
	){
		public static Data DEFAULT = new Data(
				128,
				128,
				3,
				1,
				5,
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
				10
		);

	}
}
