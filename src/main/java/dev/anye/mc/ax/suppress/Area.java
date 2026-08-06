package dev.anye.mc.ax.suppress;

import com.mojang.logging.LogUtils;
import dev.anye.core.math._Math;
import dev.anye.mc.ax.AreaX;
import dev.anye.mc.ax.config.Config;
import dev.anye.mc.cores.helper.attribute.AttributeHelper;
import dev.anye.mc.cores.helper.component.ComponentStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.server.bossevents.CustomBossEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.joml.Vector2i;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.*;

public class Area{
	private static final String ATTACK_DAMAGE_KEY = "damage.attack" + AreaX.MOD_ID + "boss";
	private static final String ATTACK_SPEED_KEY = "speed.attack" + AreaX.MOD_ID + "boss";
	private static final String HEALTH_KEY = "max.health" + AreaX.MOD_ID + "boss";
	private static final String SPEED_KEY = "speed.move" + AreaX.MOD_ID + "boss";
	public static final Logger LOGGER = LogUtils.getLogger();

	private UUID uuid = UUID.randomUUID();
	private Config.Data data;
	private State state = State.DETECT;
	private Vector2i min = new Vector2i(0,0);
	private Vector2i max = new Vector2i(0,0);
	private int point = 0;
	private Vector2i center = new Vector2i(0,0);
	private long nowTick = 0;
	private long lastTick = 0;
	private final Map<String,Integer> players = new HashMap<>();
	private @Nullable CustomBossEvent bossEvent = null;

	public Area(Config.Data data){
		this.data = data;
	}
	public void setData(Config.Data data) {
		this.data = data;
	}

	public boolean playerKiller(ServerPlayer serverPlayer, LivingEntity killed){
		return switch (state){
			case DETECT -> detect(killed.blockPosition().getX(), killed.blockPosition().getZ(),serverPlayer);
			case LEVEL_1,LEVEL_2,LEVEL_3 -> addCount(serverPlayer,killed,getEntityPoint(serverPlayer,killed));
			case null, default -> include(killed.blockPosition());
		};
	}

	private int getEntityPoint(ServerPlayer serverPlayer,LivingEntity killed) {
		if (killed.getMaxHealth() > serverPlayer.getMaxHealth() * 10 && killed.getSpeed() >= serverPlayer.getSpeed()) return data.bossPoint();
		return data.point();
	}

	public int validPlayer(){
		int[] i = {1};
		players.forEach((s, integer) -> {
			if (integer >= point / players.size()) {
				i[0] *= 2;
			}
		});
		return Math.max(i[0]/2,1);
	}
	public List<String> getValidPlayer(){
		List<String> p = new ArrayList<>();
		players.forEach((s, integer) -> {
			if (integer >= point / players.size()) {
				p.add(s);
			}
		});
		return p;
	}

	private void recordPlayer(ServerPlayer serverPlayer,int count){
		String key = serverPlayer.getStringUUID();
		players.put(key,players.getOrDefault(key,0) + count);
	}


	private boolean detect(int kx,int ky,ServerPlayer serverPlayer){
		if (point < data.detectCount()){
			int x = Math.min(min.x,kx);
			int y = Math.min(min.y,ky);
			int mx = Math.max(max.x,kx);
			int my = Math.max(max.y,ky);
			if (Math.max(x - mx,y - my) / 2d < data.radius()){
				//point++;
				addPoint(serverPlayer, 1);
				recordPlayer(serverPlayer,1);
				min = new Vector2i(x,y);
				max = new Vector2i(mx,my);
				if (point >= data.detectCount()){
					refreshCenter();
					changeState(serverPlayer.level(),State.LEVEL_1);
					sendMessage(serverPlayer.level(),"area.ax.detect_done");
					bossEvent = bossBar(serverPlayer.level(),getID());
				}
				lastTick = nowTick;
				return true;
			}
		}
		return false;
	}

	private void refreshCenter(){
		int x = max.x - min.x;
		int y = max.y - min.y;
		center = new Vector2i(min.x + x / 2 ,min.y + y / 2);
	}



	public int getXD(int x){
		return x > center.x ? x - center.x : center.x - x;
	}
	public int getYD(int y){
		return y > center.y ? y - center.y : center.y - y;
	}


	public boolean inPlayers(String uuid){
		return players.containsKey(uuid);
	}

	public boolean include(int x, int y, int offset){
		return getXD(x) <= data.radius() + offset && getYD(y) <= data.radius() + offset;
	}



	public boolean include(BlockPos pos , int offset){
		return include(pos.getX(),pos.getZ(),offset);
	}

	public boolean include(BlockPos pos){
		return include(pos,data.space());
	}

	public int getNextPointWithPlayer(){
		int p = validPlayer();
		return switch (state){
			case CLOSED,DONE -> 0;
			case DETECT -> data.detectCount() * p;
			case LEVEL_1 -> data.level_1_point() * p;
			case LEVEL_2 -> data.level_2_point() * p;
			case LEVEL_3 -> data.level_3_point() * p;
		};
	}

	public int getNextPoint(){
		return switch (state){
			case CLOSED,DONE -> 0;
			case DETECT -> data.detectCount();
			case LEVEL_1 -> data.level_1_point();
			case LEVEL_2 -> data.level_2_point();
			case LEVEL_3 -> data.level_3_point();
		};
	}

	private boolean addCount(ServerPlayer serverPlayer,LivingEntity entity,int c){
		if (include(entity.blockPosition(),0)){
			//point += c;
			addPoint(serverPlayer,c);
			recordPlayer(serverPlayer,c);
			int o = validPlayer();
			if (state == State.LEVEL_1 && point >= getNextPoint() * o) {
				changeState(serverPlayer.level(),State.LEVEL_2);
				sendMessage(entity.level(),"area.ax.state_2");
			}
			if (state == State.LEVEL_2 && point >= getNextPoint() * o) {
				changeState(serverPlayer.level(),State.LEVEL_3);
				sendMessage(entity.level(),"area.ax.state_3");
			}
			if (state == State.LEVEL_3 && point >= getNextPoint() * o) {
				done(entity);
			}
			return true;
		}
		return include(entity.blockPosition());
	}

	private void done(LivingEntity entity){
		changeState((ServerLevel) entity.level(),State.DONE);
		sendMessage(entity.level(),"area.ax.done");
		MinecraftServer server = entity.level().getServer();
		if (server != null){
			List<String> ps = getValidPlayer();
			int o;
			if (ps.size() > 1) o = Math.min(20, ps.size() * 2);
			else o = 0;
			ps.forEach(s -> {
				if (server.getPlayerList().getPlayer(UUID.fromString(s)) instanceof ServerPlayer serverPlayer){
					data.rewards().forEach(reward -> {
						reward.give(serverPlayer,o);
					});
				}
			});
		}

	}

	private void sendMessage(Level level,String key){
		level.players().forEach(player -> player.sendSystemMessage(Component.translatable(key,"x:" + center.x() + " z:" + center.y())));
	}

	public boolean tick(ServerLevel serverLevel){
		nowTick ++;
		if (state == State.DONE){
			getValidPlayer().forEach(s -> {
				if (serverLevel.getServer().getPlayerList().getPlayer(UUID.fromString(s)) instanceof ServerPlayer serverPlayer) {
					if (include(serverPlayer.blockPosition())) {
						data.effects().forEach(reward -> reward.give(serverPlayer));
						if (bossEvent != null && !bossEvent.getPlayers().contains(serverPlayer)){
							bossEvent.addPlayer(serverPlayer);
						}
					}else {
						if (bossEvent != null) bossEvent.removePlayer(serverPlayer);
					}
				}
			});
		}
		if (state.getStage() > 1){
			bossEvent = bossBar(serverLevel,getID());
		}
		return nowTick - lastTick > getOutTime();
	}


	public boolean spawn(BlockPos blockPos){
		if (include(blockPos.getX(),blockPos.getZ(),0)) {
			return _Math.RD.getIntRandomNumber(1, 100) < getProbability();
		}
		return false;
	}
	public void spawn(LivingEntity livingEntity){
		if (livingEntity.getType().getCategory() == MobCategory.MONSTER
				&& include(livingEntity.blockPosition())
				&& _Math.RD.getIntRandomNumber(1, 100) < getProbability()
		) {
			enchantEntity(livingEntity);
		}
	}

	private void enchantEntity(LivingEntity livingEntity){
		livingEntity.setCustomName(ComponentStyle.Flash("[X]"+livingEntity.getName().getString(), ComponentStyle.RainbowType.BW));
		AttributeHelper.setAttribute(livingEntity, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_KEY, getRandom(10, 30), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		AttributeHelper.setAttribute(livingEntity, Attributes.MAX_HEALTH, HEALTH_KEY, getRandom(10, 30), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		AttributeHelper.setAttribute(livingEntity, Attributes.ATTACK_SPEED, ATTACK_SPEED_KEY, getRandom(10, 30), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		AttributeHelper.setAttribute(livingEntity, Attributes.MOVEMENT_SPEED, SPEED_KEY, getRandom(10, 20), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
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
			case LEVEL_2 -> data.level_2_outTime();
			case LEVEL_3 -> data.level_3_outTime();
			case DONE -> data.duration();
			case null, default -> 0;
		};
	}


	@Override
	public String toString() {
		return "Area{" +
				"uuid="+uuid.toString()+
				"state=" + state +
				", min=(" + min.x +","+min.y+")"+
				", max=(" + max.x +","+max.y+")"+
				", point=" + point +
				", center=(" + center.x +","+center.y+")"+
				", nowTick=" + nowTick +
				", lastTick=" + lastTick +
				", players=" + players +
				'}';
	}

	public void load(CompoundTag nbt){
		uuid = UUID.fromString(nbt.getStringOr("uuid",uuid.toString()));
		state = State.fromInt(nbt.getIntOr("state",1));
		min = new Vector2i(nbt.getIntOr("minX",0),nbt.getIntOr("minY",0));
		max = new Vector2i(nbt.getIntOr("maxX",0),nbt.getIntOr("maxY",0));
		point = nbt.getIntOr("point",0);
		center = new Vector2i(nbt.getIntOr("x",0),nbt.getIntOr("y",0));
		nowTick = nbt.getLongOr("nowTick",0);
		lastTick = nbt.getLongOr("lastTick",0);
		players.clear();

		nbt.getList("players").ifPresent(tags -> {
			for (int i = 0;i < tags.size();i ++){
				tags.getCompound(i).ifPresent(compoundTag -> {
					compoundTag.getString("uuid").ifPresent(s -> {
						players.put(s,compoundTag.getIntOr("point",0));
					});
				});
			}
		});
	}

	public CompoundTag save(){
		CompoundTag nbt = new CompoundTag();
		nbt.putString("uuid",uuid.toString());
		nbt.putInt("state",state.getStage());
		nbt.putInt("minX",min.x);
		nbt.putInt("minY",min.y);
		nbt.putInt("maxX",max.x);
		nbt.putInt("maxY",max.y);
		nbt.putInt("point", point);
		nbt.putInt("x",center.x);
		nbt.putInt("y",center.y);
		nbt.putLong("nowTick",nowTick);
		nbt.putLong("lastTick",lastTick);
		ListTag tags = new ListTag();
		players.forEach((s,i) -> {
			CompoundTag c = new CompoundTag();
			c.putString("uuid",s);
			c.putInt("point",i);
			tags.add(c);
		});
		nbt.put("players",tags);

		return nbt;
	}


	public boolean playerDeath(ServerPlayer k) {
		if (include(k.blockPosition())){
			addPoint(k,-data.playerPoint());
			//point -= data.playerPoint();
			return point <= 0;
		}
		return false;
	}

	public void addPoint(ServerPlayer serverPlayer, int point) {
		this.point += point;
		recordPlayer(serverPlayer,point);
		update(serverPlayer.level().getServer());
	}

	public void changeState(ServerLevel serverLevel,State state){
		this.state = state;
		update(serverLevel.getServer());
	}




	public Identifier getID(){
		return Identifier.fromNamespaceAndPath(AreaX.MOD_ID,uuid.toString());
	}

	public String getStateName(){
		return "state.ax."+state.getStage()+".name";
	}

	public void update(MinecraftServer server){
		if (bossEvent != null){
			int mp = getNextPointWithPlayer();
			if (mp == 0){
				bossEvent.setMax(1);
				bossEvent.setValue(1);
			}else {
				bossEvent.setMax(mp);
				bossEvent.setValue(point);
			}
			bossEvent.setName(name());
			bossEvent.removeAllPlayers();
			players.forEach((s, _) -> {
				if (server.getPlayerList().getPlayer(UUID.fromString(s)) instanceof ServerPlayer serverPlayer
						&& include(serverPlayer.blockPosition())
				){
					bossEvent.addPlayer(serverPlayer);
				}
			});
			bossEvent.setVisible(true);
		}
	}

	public boolean remove(MinecraftServer server){
		if (bossEvent != null){
			CustomBossEvents events = server.getCustomBossEvents();
			events.remove(bossEvent);
		}
		return true;
	}

	public CustomBossEvent bossBar(ServerLevel level,Identifier id){
		if (level.getServer() instanceof MinecraftServer server) {
			CustomBossEvents events = server.getCustomBossEvents();
			CustomBossEvent event = events.get(id);
			if (event == null) {
				event = events.create(level.getRandom(), id,name());
				event.setColor(BossEvent.BossBarColor.BLUE);
			}
			return event;
		}
		return null;
	}

	public Component name(){
		return Component.translatable("bossbar.ax.name", Component.translatable(getStateName()).getString(), "x:" + center.x() + " z:" + center.y(), point);
	}
}
