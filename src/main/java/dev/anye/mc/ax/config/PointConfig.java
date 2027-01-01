package dev.anye.mc.ax.config;

import com.google.gson.reflect.TypeToken;
import dev.anye.core.json._JsonConfig;
import dev.anye.core.json._JsonConfigR;
import dev.anye.core.system._File;
import dev.anye.mc.ax.AreaX;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

public class PointConfig extends _JsonConfigR<PointConfig.Data> {
	private static final String FILE = _File.getFilePath(AreaX.CONFIG_DIR, "point.json");
	public static final PointConfig I = new PointConfig();


	public PointConfig() {
		super(FILE, Data.DEFAULT, new TypeToken<>(){});
	}

	public int getPoint(LivingEntity entity){
		return getPoint(entity,false);
	}
	public int getPoint(LivingEntity entity,boolean boss){
		return getPoint(entity.typeHolder().getRegisteredName(),boss);
	}
	public int getPoint(String key,boolean boss){
		if (data != null){
			int point = data.point.getOrDefault(key,data.defaultPoint);
			return boss ? point * data.bossPointMulti : point;
		}
		return 0;
	}

	public record Data(int defaultPoint, int bossPointMulti, Map<String,Integer> point){
		public static final Data DEFAULT = new Data(1,5,defaultEntityPoint());


		private static Map<String,Integer> defaultEntityPoint(){
			Map<String,Integer> map = new HashMap<>();
			map.put("minecraft:player",-10);

			return map;
		}
	}
}
