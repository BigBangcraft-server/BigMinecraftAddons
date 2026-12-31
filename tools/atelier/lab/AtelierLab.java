package atelier;

import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.entity.npc.*;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.pedrodalben.bigminecraftaddons.client.wardrobe.NpcWardrobe;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Disposable flat world. No operator commands, profile lookups or user saves. */
public final class AtelierLab implements ClientModInitializer {
    private final Set<Integer> interactions=java.util.concurrent.ConcurrentHashMap.newKeySet();
    private int receivedAt=-1;
    private boolean started;
    private int ticks;
    private long start;
    private final List<Entity> cast=new ArrayList<>();
    private final Path output=Path.of("evidence");
    private static final String RCT="com.gitlab.srcmc.rctmod.";
    @Override public void onInitializeClient() {
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player,level,hand,entity,hit)->{
            if (!level.isClientSide && !player.hasPermissions(2) && entity.getClass().getName().equals(RCT+"world.entities.TrainerMob"))
                interactions.add(entity.getId());
            return net.minecraft.world.InteractionResult.PASS;
        });
        start=System.nanoTime();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            try {
                if (System.nanoTime()-start>360_000_000_000L) throw new AssertionError("timeout "+mc.screen);
                if(!started && mc.screen instanceof TitleScreen && mc.getOverlay()==null) {
                    started=true;
                    Files.createDirectories(output);
                    verify(mc);
                    mc.createWorldOpenFlows().createFreshLevel("Atelier",new LevelSettings("Atelier",GameType.SURVIVAL,
                        false,Difficulty.PEACEFUL,false,new GameRules(),WorldDataConfiguration.DEFAULT),
                        new WorldOptions(7143L,false,false),
                        reg->reg.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),mc.screen);
                }
                if(!started||mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
                ticks++;
                if(ticks==75) {
                    probe(mc);
                    if(mc.screen!=null) mc.setScreen(null);
                    mc.player.setYRot(0);mc.player.setXRot(7);
                    mc.options.hideGui=true;
                    for(String id:List.of("bmc_ruinas_spawn","bma_rota_04","luzes_bmc_01","pescador_porto")) {
                        if(id.startsWith("bmc")||id.equals("pescador_porto")) {
                            var player=guide(mc,id);
                            if(!player.getSkin().texture().getPath().equals("textures/guias/"+id+".png"))throw new AssertionError(id);
                            place(mc,player);
                        } else place(mc,trainer(mc,id));
                    }
                }
                if(ticks==120) {shot(mc,"frente"); for(var e:cast) {
                    e.setYRot(0); e.setYHeadRot(0); e.setYBodyRot(0);
                }}
                if(ticks==150) {shot(mc,"costas"); clear(mc);
                    for(String name:List.of("Nácar","Vigia encoberto")) {
                        NPCEntity npc=new NPCEntity(mc.level);
                        npc.setNpc(Objects.requireNonNull(NPCClasses.INSTANCE.getByName("sacchi")));
                        npc.getEntityData().set(NPCEntity.Companion.getRESOURCE_IDENTIFIER(),ResourceLocation.parse("cobblemon:sacchi"));
                        npc.setCustomName(Component.literal(name));
                        place(mc,npc);
                    }
                    place(mc,guide(mc,"bmc_ruinas_s01"));
                    place(mc,guide(mc,"bmc_ruinas_p03"));
                }
                if(ticks==190) {
                    shot(mc,"farol");clear(mc);
                    mc.options.hideGui=false;
                    var model=new NPCEntity(mc.level);
                    var mock=new com.cobblemon.mod.common.api.npc.NPCClass();
                    mock.setId(ResourceLocation.parse("mirrortrainers:mirror_clone"));
                    mock.setResourceIdentifier(ResourceLocation.parse("cobblemon:standard"));
                    model.setNpc(mock);
                    model.getEntityData().set(NPCEntity.Companion.getRESOURCE_IDENTIFIER(),ResourceLocation.parse("cobblemon:standard"));
                    model.setCustomName(Component.literal("Treinador Atelier"));
                    model.setCustomNameVisible(true);
                    byte[] sample;
                    try (var input=mc.getResourceManager().open(ResourceLocation.parse("rctmod:textures/trainers/single/luzes_bmc_54.png"))) {
                        sample=input.readAllBytes();
                    }
                    model.getEntityData().set(NPCEntity.Companion.getNPC_PLAYER_TEXTURE(),new NPCPlayerTexture(sample,NPCPlayerModelType.DEFAULT));
                    model.getEntityData().set(NPCEntity.Companion.getASPECTS(),Set.of("model-default"));
                    if(!NpcWardrobe.defender(model)||NpcWardrobe.actor(model,model.getResourceIdentifier())!=null)throw new AssertionError("mirror");
                    var guard=new NPCEntity(mc.level);
                    guard.setNpc(Objects.requireNonNull(NPCClasses.INSTANCE.getByName("standard")));
                    guard.getEntityData().set(NPCEntity.Companion.getRESOURCE_IDENTIFIER(),ResourceLocation.parse("cobblemon:standard"));
                    guard.setCustomName(Component.literal("Líder do ginásio: Guardião"));
                    guard.setPos(1951.5,73,-2479.5);
                    if (!guard.getResourceIdentifier().equals(NpcWardrobe.id("guardiao_coroa"))) throw new AssertionError("guardian");
                    guard.setPos(1960,73,-2479.5);
                    if (NpcWardrobe.defender(guard) || !guard.getResourceIdentifier().equals(ResourceLocation.parse("cobblemon:standard"))) throw new AssertionError("outside");
                    guard.setPos(1951.5,73,-2479.5);
                    guard.setCustomName(Component.literal("Líder do ginásio: Atelier"));
                    guard.getEntityData().set(NPCEntity.Companion.getNPC_PLAYER_TEXTURE(),new NPCPlayerTexture(sample,NPCPlayerModelType.DEFAULT));
                    guard.getEntityData().set(NPCEntity.Companion.getASPECTS(),Set.of("model-default"));
                    if(!NpcWardrobe.defender(guard)||!guard.getResourceIdentifier().equals(ResourceLocation.parse("cobblemon:standard"))) throw new AssertionError("leader");
                    System.out.println("ATELIER COROA guardiao + fora + lider sintetico OK");
                    place(mc,model);
                    for(String key:List.of("cobblemonraiddens:ground","cobblemonraiddens:bug","bigminecraftaddons:guardiao_coroa")){
                        var actor=new NPCEntity(mc.level);
                        actor.setNpc(Objects.requireNonNull(NPCClasses.INSTANCE.getByName("standard")));
                        actor.getEntityData().set(NPCEntity.Companion.getRESOURCE_IDENTIFIER(),ResourceLocation.parse(key));
                        place(mc,actor);
                    }
                }
                if(ticks==235){
                    shot(mc,"defensor");
                    clear(mc);
                    mc.options.hideGui=true;
                    var type=(EntityType<?>)Class.forName(RCT+"world.entities.TrainerAssociation").getMethod("getEntityType").invoke(null);
                    place(mc,Objects.requireNonNull(type.create(mc.level)));
                    var types=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE;
                    for (String id:List.of("supplementaries:red_merchant","cobbledollars:cobble_merchant")){
                        var key=ResourceLocation.parse(id);
                        if(!types.containsKey(key))continue;
                        var kind=types.get(key);
                        place(mc,Objects.requireNonNull(kind.create(mc.level)));
                        if(id.startsWith("supplementaries")) {
                            var amber=Objects.requireNonNull(kind.create(mc.level));
                            amber.setCustomName(Component.literal("morshu"));
                            place(mc,amber);
                        }
                    }
                }
                if(ticks==270) {
                    shot(mc,"comercio");
                    // Isolated scene only. Simulate both calendar branches and restore before the next tick.
                    Class<?> misc=Class.forName("net.mehvahdjukaar.supplementaries.common.utils.MiscUtils");
                    var season=misc.getDeclaredField("festivity");
                    season.setAccessible(true);
                    Object previous=misc.getMethod("getFestivity").invoke(null);
                    try {
                        for(String mode:List.of("NONE","CHRISTMAS")){
                            Object state=season.getType().getField(mode).get(null);
                            season.set(null,state);
                            inspectLayers(mc,"mercador_"+mode);
                        }
                    } finally {season.set(null,previous);}
                    if(misc.getMethod("getFestivity").invoke(null)!=previous)throw new AssertionError("calendar");
                    System.out.println("ATELIER CALENDAR restored");
                    clear(mc);
                    var jobs=net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION;
                    for(var key:jobs.keySet().stream().filter(k->!k.getNamespace().equals("minecraft")).sorted().toList()){
                        System.out.println("ATELIER PROF "+key);
                        if(!Set.of("cobblemon","cobbledollars").contains(key.getNamespace()))continue;
                        var person=Objects.requireNonNull(EntityType.VILLAGER.create(mc.level));
                        person.setVillagerData(person.getVillagerData().setProfession(jobs.get(key)));
                        place(mc,person);
                        var z=Objects.requireNonNull(EntityType.ZOMBIE_VILLAGER.create(mc.level));
                        z.setVillagerData(z.getVillagerData().setProfession(jobs.get(key)));
                        place(mc,z);
                    }
                }
                if(ticks==310) {
                    shot(mc,"servicos");
                    clear(mc);
                    var jobs=net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION;
                    var job=jobs.get(ResourceLocation.parse("legendarymonuments:entrepreneur"));
                    var region=net.minecraft.core.registries.BuiltInRegistries.VILLAGER_TYPE.get(ResourceLocation.parse("legendarymonuments:traditional"));
                    for(int i=0;i<3;i++) {
                        var v=Objects.requireNonNull(EntityType.VILLAGER.create(mc.level));
                        if(i!=0)v.setVillagerData(v.getVillagerData().setType(region));
                        if(i!=1)v.setVillagerData(v.getVillagerData().setProfession(job));
                        place(mc,v);
                    }
                    var z=Objects.requireNonNull(EntityType.ZOMBIE_VILLAGER.create(mc.level));
                    z.setVillagerData(z.getVillagerData().setProfession(job));
                    place(mc,z);
                }
                if(ticks==345) {
                    shot(mc,"vila");
                    clear(mc);
                    send(mc);
                }
                if(receivedAt<0 && ticks>385 && received(mc)) {
                    receivedAt=ticks;
                    shot(mc,"recebidos");
                    System.out.println("ATELIER RECEIVED 88 Essentials + 2 RCT, sem OP");
                    for(int id:actual) {
                        var mob=mc.level.getEntity(id);
                        if(!mc.player.canInteractWithEntity(mob,0))throw new AssertionError("fora de alcance");
                    }
                }
                if(receivedAt>0 && (ticks-receivedAt==5||ticks-receivedAt==55)) {
                    int id=actual.get(ticks-receivedAt==5?0:1);
                    var mob=Objects.requireNonNull(mc.level.getEntity(id));
                    var result=mc.gameMode.interact(mc.player,mob,net.minecraft.world.InteractionHand.MAIN_HAND);
                    System.out.println("ATELIER CLIENT CLICK "+sent.get(id)+" "+result);
                }
                if(receivedAt>0 && ticks-receivedAt==110) {
                    if(!interactions.containsAll(actual))throw new AssertionError("server click");
                    if(!received(mc))throw new AssertionError("skin after interact");
                    for(int id:actual)System.out.println("ATELIER SERVER INTERACTION "+sent.get(id)+" OK");
                    shot(mc,"apos_interacao");
                }
                boolean trial=Files.exists(Path.of("battle-test"));
                if(trial && receivedAt>0 && ticks-receivedAt>110)battleTrial(mc,ticks-receivedAt);
                if(trialWon || (!trial && receivedAt>0 && ticks-receivedAt==110)) {
                    if(trialWon)shot(mc,"vitoria");
                    System.out.println("ATELIER FRAMES END");
                    mc.stop();
                } else if(receivedAt<0 && ticks>650){throw new AssertionError("incomplete packet delivery");
                }
            } catch(Exception e) {throw new AssertionError(e);}
        });
    }
    private static final String FIRST="bma_vigia";
    private volatile int trialId,actions;
    private volatile boolean trialWon,trialStarted;
    private int xpBefore;
    private com.cobblemon.mod.common.pokemon.Pokemon fighter;
    private Object progress;
    private void battleTrial(Minecraft mc,int t) throws Exception {
        if(trouble!=null)throw new AssertionError(trouble);
        var server=Objects.requireNonNull(mc.getSingleplayerServer());
        UUID user=mc.player.getUUID();
        if(t==112){
            mc.options.hideGui=false;
            server.execute(()->{
                try{
                    var p=Objects.requireNonNull(server.getPlayerList().getPlayer(user));
                    if(p.hasPermissions(2)||server.getPlayerList().isOp(p.getGameProfile()))throw new AssertionError("OP");
                    for(int id:actual) {
                        var old=p.serverLevel().getEntity(id);
                        if(old!=null)old.discard();
                    }
                    var api=Class.forName(RCT+"api.RCTMod").getMethod("getInstance").invoke(null);
                    var tm=api.getClass().getMethod("getTrainerManager").invoke(api);
                    progress=tm.getClass().getMethod("getData",net.minecraft.world.entity.player.Player.class).invoke(tm,p);
                    var series=progress.getClass().getMethod("getCurrentSeries").invoke(progress);
                    System.out.println("ATELIER SERIES "+series);
                    if(!"bigmoncraft".equals(series)||won())throw new AssertionError("series");
                    fighter=com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("lucario level=8 moves=aurasphere").create(p);
                    fighter.getMoveSet().clear();
                    fighter.getMoveSet().setMove(0,Objects.requireNonNull(com.cobblemon.mod.common.api.moves.Moves.getByName("aurasphere")).create());
                    xpBefore=fighter.getExperience();
                    if(!com.cobblemon.mod.common.Cobblemon.INSTANCE.getStorage().getParty(p).add(fighter))throw new AssertionError("party");
                    var clazz=Class.forName(RCT+"world.entities.TrainerMob");
                    var type=(EntityType<?>)clazz.getMethod("getEntityType").invoke(null);
                    var e=(Mob)Objects.requireNonNull(type.create(p.serverLevel()));
                    e.moveTo(p.getX(),p.getY(),p.getZ()+2.5,180,0);
                    e.setNoAi(true);e.setYHeadRot(180);e.setYBodyRot(180);
                    clazz.getMethod("setTrainerId",String.class).invoke(e,FIRST);
                    if(!p.serverLevel().addFreshEntity(e))throw new AssertionError("spawn");
                    trialId=e.getId();
                }catch(Throwable e){trouble=e;}
            });
        }
        if(t==165){
            var e=Objects.requireNonNull(mc.level.getEntity(trialId));
            var path=mc.getEntityRenderDispatcher().getRenderer(e).getTextureLocation(e);
            if(!path.toString().equals("rctmod:textures/trainers/single/bma_vigia.png"))throw new AssertionError(path);
            shot(mc,"vigia");
            var result=mc.gameMode.interact(mc.player,e,net.minecraft.world.InteractionHand.MAIN_HAND);
            System.out.println("ATELIER TRIAL "+path+" "+result);
        }
        if(t>=180 && t%10==0 && !trialWon){
            if(t==225||t==345)shot(mc,"batalha"+t);
            server.execute(()->{
                try{
                    var p=Objects.requireNonNull(server.getPlayerList().getPlayer(user));
                    var battle=com.cobblemon.mod.common.battles.BattleRegistry.getBattleByParticipatingPlayer(p);
                    if(battle==null){
                        if(trialStarted&&won()){
                            System.out.println("ATELIER WIN "+FIRST+" xp "+xpBefore+" -> "+fighter.getExperience()+" level "+fighter.getLevel()+" moves "+actions);
                            trialWon=true;
                        }
                        return;
                    }
                    if(!trialStarted)System.out.println("ATELIER BATTLE started");
                    trialStarted=true;
                    var actor=battle.getActor(p);
                    var req=actor.getRequest();
                    if(t<240||!actor.getMustChoose()||req==null||req.getWait()||req.getActive()==null||req.getActive().isEmpty())return;
                    var move=req.getActive().get(0).getMoves().stream().filter(m->m.canBeUsed()).findFirst().orElseThrow();
                    if(!"aurasphere".equals(move.getId()))throw new AssertionError("unexpected test move "+move.getId());
                    actor.setActionResponses(List.of(new com.cobblemon.mod.common.battles.MoveActionResponse(move.getId(),actor.getSide().getOppositeSide().getActivePokemon().get(0).getPNX(),null)));
                    System.out.println("ATELIER MOVE "+move.getId()+" turn "+battle.getTurn());
                    actions++;
                }catch(Throwable e){trouble=e;}
            });
        }
        if(t>900)throw new AssertionError("trial timeout");
    }
    private boolean won() throws Exception {
        return ((Set<?>)progress.getClass().getMethod("getDefeatedTrainerIds").invoke(progress)).contains(FIRST);
    }
    private final Map<Integer,String> sent=new LinkedHashMap<>();
    private final List<Integer> actual=new ArrayList<>();
    private volatile boolean ready;
    private volatile Throwable trouble;
    private void send(Minecraft mc) {
        var server=Objects.requireNonNull(mc.getSingleplayerServer());
        var user=mc.player.getUUID();
        server.execute(()->{
            try {
                var player=Objects.requireNonNull(server.getPlayerList().getPlayer(user));
                if(player.hasPermissions(2)||server.getPlayerList().isOp(player.getGameProfile()))
                    throw new AssertionError("operador");
                var level=player.serverLevel();
                var base="com.pedrodalben.bigbangessentials.npcs.render.";
                var tools=Class.forName(base+"NpcPacketSenderImpl");
                var sender=tools.getConstructor().newInstance();
                var derive=Class.forName(base+"NpcRenderService").getMethod("deriveUuid",String.class);
                var sp=net.minecraft.server.level.ServerPlayer.class;
                var info=tools.getMethod("addPlayerInfo",sp,UUID.class,String.class,String.class,String.class);
                var spawn=tools.getMethod("spawnEntity",sp,int.class,UUID.class,double.class,double.class,double.class,float.class,float.class);
                var layers=tools.getMethod("setSkinLayers",sp,int.class,byte.class);
                var ids=new ArrayList<String>();
                ids.add("bmc_ruinas_spawn");ids.add("pescador_porto");
                for(var row:JsonParser.parseString(Files.readString(Path.of("catalogo.json"))).getAsJsonArray()){
                    var v=row.getAsJsonObject();
                    if(v.get("kind").getAsString().equals("Porto")&&!ids.contains(v.get("id").getAsString()))ids.add(v.get("id").getAsString());
                }
                int n=0;
                for(String id:ids){
                    UUID uid=(UUID)derive.invoke(null,id);
                    int eid=1700000+n;
                    info.invoke(sender,player,uid,id,null,null);
                    double dx=n==0?1.8:n==1?-1.8:((n%11)-5)*1.3;
                    spawn.invoke(sender,player,eid,uid,player.getX()+dx,player.getY(),player.getZ()+(n<2?2.55:-5-n/11),180f,0f);
                    layers.invoke(sender,player,eid,(byte)127);
                    sent.put(eid,id);n++;
                }
                var clazz=Class.forName(RCT+"world.entities.TrainerMob");
                var type=(EntityType<?>)clazz.getMethod("getEntityType").invoke(null);
                for(var key:List.of("bma_rota_04","luzes_bmc_01")){
                    var entity=(Mob)Objects.requireNonNull(type.create(level));
                    entity.moveTo(player.getX()+(actual.isEmpty()?.60:-.60),player.getY(),player.getZ()+2.55,180,0);
                    entity.setYHeadRot(180);entity.setYBodyRot(180);entity.setNoAi(true);
                    clazz.getMethod("setTrainerId",String.class).invoke(entity,key);
                    if(!level.addFreshEntity(entity))throw new AssertionError(key);
                    sent.put(entity.getId(),key);actual.add(entity.getId());
                }
                ready=true;
            }catch(Throwable t){trouble=t;}
        });
    }
    private boolean received(Minecraft mc) throws Exception {
        if(trouble!=null)throw new AssertionError(trouble);
        if(!ready)return false;
        List<String> lines=new ArrayList<>();
        lines.add("id\tvia\ttexture\tstatus");
        for(var row:sent.entrySet()){
            var entity=mc.level.getEntity(row.getKey());
            var key=row.getValue();
            if(entity==null)return false;
            var path=mc.getEntityRenderDispatcher().getRenderer(entity).getTextureLocation(entity);
            boolean trainer=actual.contains(row.getKey());
            if(!trainer && (!(entity instanceof RemotePlayer p)||!p.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.JACKET)||!p.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.HAT))) return false;
            String expected=trainer?"rctmod:textures/trainers/single/"+key+".png":"bigminecraftaddons:textures/guias/"+key+".png";
            if(!expected.equals(path.toString()))throw new AssertionError(key+" -> "+path);
            lines.add(key+"\t"+(trainer?"RCT":"Essentials 1699")+"\t"+path+"\tok");
        }
        if(lines.size()!=91)throw new AssertionError("delivery count");
        Files.write(output.resolve("recebidos.tsv"),lines);
        return true;
    }
    private RemotePlayer guide(Minecraft mc,String id) {
        UUID uuid=UUID.nameUUIDFromBytes(("bigbang-npc:"+id).getBytes(StandardCharsets.UTF_8));
        return new RemotePlayer(mc.level,new GameProfile(uuid,id.substring(0,Math.min(16,id.length())))){
            {getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION,(byte)127);}
        };
    }
    @SuppressWarnings("unchecked")
    private Entity trainer(Minecraft mc,String id) throws Exception {
        Class<?> clazz=Class.forName(RCT+"world.entities.TrainerMob");
        var type=(EntityType<?>)clazz.getMethod("getEntityType").invoke(null);
        var entity=Objects.requireNonNull(type.create(mc.level));
        var field=clazz.getDeclaredField("DATA_TRAINER_ID");
        field.setAccessible(true);
        entity.getEntityData().set((EntityDataAccessor<String>)field.get(null),id);
        var tex=mc.getEntityRenderDispatcher().getRenderer(entity).getTextureLocation(entity);
        if(!tex.toString().equals("rctmod:textures/trainers/single/"+id+".png"))throw new AssertionError(id+" -> "+tex);
        return entity;
    }
    private void place(Minecraft mc,Entity e) {
        e.moveTo(mc.player.getX()+1.8-1.2*cast.size(),mc.player.getY(),mc.player.getZ()+4,180,0);
        e.setYHeadRot(180);e.setYBodyRot(180);e.setNoGravity(true);
        mc.level.addEntity(e);cast.add(e);
    }
    private void clear(Minecraft mc) {
        for(Entity e:cast)mc.level.removeEntity(e.getId(),Entity.RemovalReason.DISCARDED);
        cast.clear();
    }
    // Capture individual layer requests without flushing a second draw to the screen.
    private void inspectLayers(Minecraft mc,String scene) throws Exception {
        try(var out=Files.newBufferedWriter(output.resolve("layers-"+scene+".tsv"))){
            out.write("slot\tentity\ttexture\n");
            int slot=0;
            for(Entity e:cast){
                var memory=new ArrayList<ByteBufferBuilder>();
                var buffers=new LinkedHashMap<RenderType,BufferBuilder>();
                try {
                    mc.getEntityRenderDispatcher().render(e,0,0,4,180,0,new PoseStack(),type->
                        buffers.computeIfAbsent(type,k->{
                            var block=new ByteBufferBuilder(65536);
                            memory.add(block);
                            return new BufferBuilder(block,k.mode(),k.format());
                        }),15728880);
                    var paths=new LinkedHashSet<String>();
                    var re=java.util.regex.Pattern.compile("[a-z0-9_.-]+:textures/[a-z0-9_./-]+[.]png");
                    for(var key:buffers.keySet()){
                        var matches=re.matcher(key.toString());
                        while(matches.find())paths.add(matches.group());
                    }
                    for(String path:paths)out.write(slot+"\t"+e.getClass().getName()+"\t"+path+"\n");
                } finally {memory.forEach(ByteBufferBuilder::close);}
                slot++;
            }
        }
    }
    private void shot(Minecraft mc,String name) throws Exception {
        if(Set.of("comercio","vila","servicos","farol","defensor").contains(name))inspectLayers(mc,name);
        for(Entity e:cast) System.out.println("ATELIER RENDER "+name+" "+e.getClass().getName()+" "+mc.getEntityRenderDispatcher().getRenderer(e).getTextureLocation(e));
        try(var image=Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(output.resolve(name+".png").toFile());
        }
    }
    private void probe(Minecraft mc) throws Exception {
        int checked=0;
        var all=JsonParser.parseString(Files.readString(Path.of("catalogo.json"))).getAsJsonArray();
        try(var log=Files.newBufferedWriter(output.resolve("renderers.tsv"))) {
            log.write("id\texpected\tresolved\tstatus\n");
            for(var element:all){
                var row=element.getAsJsonObject();
                if(row.get("path").isJsonNull())continue;
                String id=row.get("id").getAsString(),path=row.get("path").getAsString();
                var expected=ResourceLocation.parse(path.substring(7).replaceFirst("/",":"));
                ResourceLocation actual=null;
                if(path.startsWith("assets/rctmod/textures/trainers/single/")) {
                    var e=trainer(mc,id);
                    actual=mc.getEntityRenderDispatcher().getRenderer(e).getTextureLocation(e);
                } else if(path.contains("textures/guias/")) {
                    actual=guide(mc,id).getSkin().texture();
                } else if(id.startsWith("tower_") && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cobblemon_battle_tower")){
                    var loader=Class.forName("battle.tower.client.CustomSkinLoader");
                    actual=(ResourceLocation)loader.getMethod("loadCustomSkin",String.class).invoke(null,"default/trainer_"+id.substring(6));
                } else if(id.startsWith("raid_") && !id.equals("raid_artist") || id.startsWith("lm_") && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("legendarymonuments")){
                    var npc=new NPCEntity(mc.level);
                    var key=ResourceLocation.parse(id.startsWith("raid_")?"cobblemonraiddens:"+id.substring(5):row.get("role").getAsString());
                    var clazz=NPCClasses.getByIdentifier(id.startsWith("raid_")?key:ResourceLocation.parse("cobblemon:"+id));
                    if(clazz!=null)npc.setNpc(clazz);
                    npc.getEntityData().set(NPCEntity.Companion.getRESOURCE_IDENTIFIER(),key);
                    actual=mc.getEntityRenderDispatcher().getRenderer(npc).getTextureLocation(npc);
                } else continue;
                log.write(id+"\t"+expected+"\t"+actual+"\t"+(expected.equals(actual)?"ok":"FAIL")+"\n");
                checked++;
            }
        }
        System.out.println("ATELIER CHECKED "+checked);
    }
    private void verify(Minecraft mc) throws Exception {
        var manager=Class.forName(RCT+"client.ModClient").getField("RESOURCE_MANAGER").get(null);
        var find=manager.getClass().getMethod("findResource",String.class,String.class);
        var all=JsonParser.parseString(Files.readString(Path.of("catalogo.json"))).getAsJsonArray();
        int failed=0,rct=0,total=0;
        try(var log=Files.newBufferedWriter(output.resolve("resources.tsv"))) {
            log.write("id\texpected\tresolved\tsource\tsha256\tstatus\n");
            for(var element:all) {
                var row=element.getAsJsonObject();
                if(row.get("path").isJsonNull())continue;
                String id=row.get("id").getAsString(),path=row.get("path").getAsString();
                var expected=ResourceLocation.parse(path.substring(7).replaceFirst("/",":"));
                var actual=expected;
                if(path.startsWith("assets/rctmod/textures/trainers/single/")) {
                    rct++;
                    actual=(ResourceLocation)((Optional<?>)find.invoke(manager,id,"textures")).orElse(null);
                }
                var resource=actual==null?null:mc.getResourceManager().getResource(actual).orElse(null);
                String hash="";
                if(resource!=null)try(var in=resource.open()){
                    hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes()));
                }
                boolean ok=expected.equals(actual)&&hash.equals(row.get("sha256").getAsString());
                log.write(id+"\t"+expected+"\t"+actual+"\t"+(resource==null?"missing":resource.sourcePackId())+"\t"+hash+"\t"+(ok?"ok":"FAIL")+"\n");
                total++; if(!ok)failed++;
            }
        }
        System.out.println("ATELIER RESOURCE total="+total+" rct="+rct+" failed="+failed);
        if(failed!=0||rct!=1679||NpcWardrobe.GUIDES.size()!=88)throw new AssertionError("resource lookup");
    }
}