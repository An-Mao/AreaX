package dev.anye.mc.ax.suppress;

import dev.anye.core.math._Math;
import dev.anye.mc.ax.AreaX;
import dev.anye.mc.ax.config.Config;
import dev.anye.mc.cores.helper.attribute.AttributeHelper;
import dev.anye.mc.cores.helper.component.ComponentHelp;
import dev.anye.mc.cores.helper.component.ComponentStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Area{
	private static final String ATTACK_DAMAGE_KEY = "damage.attack" + AreaX.MOD_ID + "boss";
	private static final String ATTACK_SPEED_KEY = "speed.attack" + AreaX.MOD_ID + "boss";
	private static final String HEALTH_KEY = "max.health" + AreaX.MOD_ID + "boss";
	private static final String SPEED_KEY = "speed.move" + AreaX.MOD_ID + "boss";




	private Config.Data data;
	private State state;
	private double minX;
	private double maxX;
	private double minY;
	private double maxY;
	private int count;
	private Vec3 center;
	private long nowTick;
	private long lastTick;

	public Area(Config.Data data){
		this(data, State.DETECT,0,0,0,0,0,new Vec3(0,0,0));
	}
	public Area(Config.Data data,
	            State state,
	            double minX, double maxX,
	            double minY,double maxY,
	            int count,
	            Vec3 center){
		this.data = data;
		this.state = state;
		this.minX = minX;
		this.maxX = maxX;
		this.minY = minY;
		this.maxY = maxY;
		this.count = count;
		this.center = center;

	}

	public void setData(Config.Data data) {
		this.data = data;
	}

	public boolean playerKiller(ServerPlayer serverPlayer, LivingEntity killed){
		return switch (state){
			case DETECT -> detect(killed.getX(), killed.getY(),serverPlayer);
			case LEVEL_1,LEVEL_2,LEVEL_3 -> addCount(killed,getEntityPoint(serverPlayer,killed));
			case null, default -> false;
		};
	}

	private int getEntityPoint(ServerPlayer serverPlayer,LivingEntity killed) {
		if (killed.getMaxHealth() > serverPlayer.getMaxHealth() * 10 && killed.getSpeed() >= serverPlayer.getSpeed()) return data.bossPoint();
		return data.point();
	}


	private boolean detect(double kx,double ky,LivingEntity livingEntity){
		if (count < data.detectCount()){
			double x = Math.min(minX,kx);
			double y = Math.min(minY,ky);
			double _x = Math.max(maxX,kx);
			double _y = Math.max(maxY,ky);
			if (Math.max(x - _x,y - _y) / 2d < data.radius()){
				count++;
				minX = x;
				minY = y;
				maxX = _x;
				maxY = _y;
				if (count >= data.detectCount()){
					center = new Vec3(maxX - minX,0,maxY - minY);
					state = State.LEVEL_1;
					sendMessage(livingEntity.level(),"area.ax.detect_done");
				}
				lastTick = nowTick;
				return true;
			}
		}
		return false;
	}

	public double getXD(double x){
		return x > center.x ? x - center.x : center.x - x;
	}
	public double getYD(double y){
		return y > center.y ? y - center.y : center.y - y;
	}

	public boolean include(int x, int y, int offset){
		return include(x,(double) y,offset);
	}
	public boolean include(double x, double y, int offset){
		return getXD(x) <= data.radius() + offset && getYD(y) <= data.radius() + offset;
	}


	public boolean include(Vec3 pos , int offset){
		return include(pos.x,pos.y,offset);
	}

	public boolean include(Vec3 pos){
		return include(pos,data.space());
	}

	private boolean addCount(LivingEntity entity,int c){
		if (include(entity.position(),0)){
			count += c;
			if (state == State.LEVEL_1 && count >= data.level_1_count()) {
				state = State.LEVEL_2;
				sendMessage(entity.level(),"area.ax.state_2");
			}
			if (state == State.LEVEL_2 && count >= data.level_2_count()) {
				state = State.LEVEL_3;
				sendMessage(entity.level(),"area.ax.state_3");
			}
			if (state == State.LEVEL_3 && count >= data.level_3_count()) {
				state = State.DONE;
				sendMessage(entity.level(),"area.ax.done");
			}
			return true;
		}
		return include(entity.position());
	}

	private void sendMessage(Level level,String key){
		level.players().forEach(player -> player.sendSystemMessage(Component.translatable(key,center.toString())));
	}

	public boolean tick(){
		nowTick ++;
		return nowTick - lastTick > getOutTime();
	}


	public boolean spawn(BlockPos blockPos){
		if (include(blockPos.getX(),blockPos.getZ(),0)) {
			return _Math.RD.getIntRandomNumber(1, 100) < getProbability();
		}
		return false;
	}
	public void spawn(LivingEntity livingEntity){
		if (livingEntity.getType().getCategory() == MobCategory.MONSTER && include(livingEntity.position())){
			if (_Math.RD.getIntRandomNumber(1, 100) < getProbability()) {
				livingEntity.setCustomName(ComponentStyle.Flash("[X]"+livingEntity.getName().getString(), ComponentStyle.RainbowType.BW));
				AttributeHelper.setAttribute(livingEntity, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_KEY, getRandom(10, 30), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
				AttributeHelper.setAttribute(livingEntity, Attributes.MAX_HEALTH, HEALTH_KEY, getRandom(10, 30), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
				AttributeHelper.setAttribute(livingEntity, Attributes.ATTACK_SPEED, ATTACK_SPEED_KEY, getRandom(10, 30), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
				AttributeHelper.setAttribute(livingEntity, Attributes.MOVEMENT_SPEED, SPEED_KEY, getRandom(10, 20), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			}
		}
	}
	public double getRandom(int min ,int max){
		return (double) _Math.RD.getIntRandomNumber(min, max) / 10;
	}



	public int getProbability(){
		return switch (state){
			case CLOSED, DETECT -> 0;
			case LEVEL_1 -> data.level_1_probability();
			case LEVEL_2 -> data.level_2_probability();
			case LEVEL_3 -> data.level_3_probability();
			case DONE -> data.doneProbability();
		};
	}




	private long getOutTime(){
		return switch (state){
			case DETECT ->  data.detectOutTime();
			case LEVEL_1 -> data.level_1_outTime();
			case null, default -> 0;
		};
	}


	@Override
	public String toString() {
		return "Area{" +
				"state=" + state +
				", minX=" + minX +
				", maxX=" + maxX +
				", minY=" + minY +
				", maxY=" + maxY +
				", count=" + count +
				", center=" + center +
				'}';
	}

	public void load(CompoundTag nbt){
		state = State.fromInt(nbt.getIntOr("state",1));
		minX = nbt.getDoubleOr("minX",0);
		maxX = nbt.getDoubleOr("maxX",0);
		minY = nbt.getDoubleOr("minY",0);
		maxY = nbt.getDoubleOr("maxY",0);
		count = nbt.getIntOr("count",0);
		center = new Vec3(nbt.getDoubleOr("x",0),0,nbt.getDoubleOr("z",0));
	}

	public CompoundTag save(){
		CompoundTag nbt = new CompoundTag();
		nbt.putInt("state",state.getStage());
		nbt.putDouble("minX",minX);
		nbt.putDouble("maxX",maxX);
		nbt.putDouble("minY",minY);
		nbt.putDouble("maxY",maxY);
		nbt.putInt("count",count);
		nbt.putDouble("x",center.x);
		nbt.putDouble("z",center.z);
		return nbt;
	}


	public boolean playerDeath(ServerPlayer k) {
		if (include(k.position())){
			count -= data.playerPoint();
			return count <= 0;
		}
		return false;
	}
}
