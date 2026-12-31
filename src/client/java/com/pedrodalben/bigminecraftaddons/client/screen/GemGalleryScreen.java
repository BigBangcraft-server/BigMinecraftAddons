package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.client.effects.EffectPreview;
import com.pedrodalben.bigminecraftaddons.client.head.HeadCosmetics;
import com.pedrodalben.bigminecraftaddons.client.mochila.Mochilas;
import com.pedrodalben.bigminecraftaddons.effects.Effect;
import com.pedrodalben.bigminecraftaddons.client.wings.WingClient;
import com.pedrodalben.bigminecraftaddons.client.wings.WingScreen;
import com.pedrodalben.bigminecraftaddons.menu.ServiceMenu;
import com.pedrodalben.bigminecraftaddons.wings.Wings;
import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import org.lwjgl.glfw.GLFW;

/** Presentation only. Every non-local click goes through the original server container. */
public final class GemGalleryScreen extends Screen implements MenuAccess<ServiceMenu> {
    private static final int INK = 0xff0c2036, TILE = 0xff19364f, EDGE = 0xff43657e,
            PAPER = 0xfff4f9ff, SUB = 0xffc0dbea, MINT = 0xff70f2db, GOLD = 0xffffd685;
    private static final List<String> REGIONS = com.pedrodalben.bigminecraftaddons.menu.GemGallery.REGIONS;
    // Carry the return destination only across the next server-driven screen switch.
    private static long phoneUntil;
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientPacketListener> phoneConnection;
    private final boolean phone;
    static void fromPhone() {
        phoneUntil = net.minecraft.Util.getMillis() + 5000;
        phoneConnection = new java.lang.ref.WeakReference<>(net.minecraft.client.Minecraft.getInstance().getConnection());
    }

    private final ServiceMenu menu;
    private final CompoundTag data;
    private final String view;
    private final List<Integer> slots = new ArrayList<>();
    private final List<Paint> labels = new ArrayList<>();
    private final long balance;
    private WingScreen.Mannequin preview;
    private int x, y, w, h, bottom, columns, capacity, revision, selected = -1, page, region, angle, offset;
    // One-shot intent for the existing categories / wings container. Never forward purchases.
    private static int nextRoute;
    private static long routeUntil;
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientPacketListener> routeConnection;
    private static long privateReplyUntil;
    static void queryBenefits(net.minecraft.client.Minecraft client) {
        if (client.getConnection() == null) return;
        privateReplyUntil = now()+5500;
        client.getConnection().sendCommand("bmcprovador");
    }

    public static boolean consumePrivateReply() {
        boolean pending = now() < privateReplyUntil;
        privateReplyUntil = 0;
        return pending;
    }

    private int route, filter, shelfPage;
    private static long wingReplyUntil;
    public static boolean returnFromWing() {
        if (wingReplyUntil==0 || now()>wingReplyUntil) return false;
        wingReplyUntil=0;
        var client=net.minecraft.client.Minecraft.getInstance();
        if (client.screen==null && client.getConnection()!=null && routeConnection!=null &&
                routeConnection.get()==client.getConnection()) {
            nextRoute=20;
            routeUntil=now()+4000;
            client.getConnection().sendCommand("gemas asas");
        }
        return true;
    }

    private void wingAction(String command) {
        if (minecraft.getConnection()==null || pending) return;
        if (phone) fromPhone();
        wingReplyUntil=now()+5000;
        routeConnection=new java.lang.ref.WeakReference<>(minecraft.getConnection());
        onClose();
        minecraft.getConnection().sendCommand(command);
    }

    private boolean collection;
    private FittingFrame frame;
    private long queryAt, readyAt;
    private int attempts;
    private String changing = "", focus = "", feedback = "";
    private static final String[] GROUPS = {"Asas", "Chapéus", "Mochilas", "Efeitos", "Safári"};
    private static final String[] ART = {"wing_01", "head_rally", "mochila_treinador", "effects_orvalho", "floresta"};
    private static long now() { return net.minecraft.Util.getMillis(); }
    private boolean wallet, pending, expanded, spriteOnly;
    private int maxOffset;
    private interface Paint { void draw(GuiGraphics g); }

    static boolean accepts(ServiceMenu menu) {
        return !Boolean.getBoolean("bigminecraftaddons.legacyGemUi") && !menu.gemGallery.isEmpty();
    }

    GemGalleryScreen(ServiceMenu menu, Component title) {
        super(title);
        this.menu = menu;
        phone = phoneConnection != null && phoneConnection.get() == net.minecraft.client.Minecraft.getInstance().getConnection()
                && net.minecraft.Util.getMillis() < phoneUntil;
        phoneConnection = null;
        phoneUntil = 0;
        data = menu.gemGallery;
        view = data.getString("view");
        if (routeConnection != null && routeConnection.get() == net.minecraft.client.Minecraft.getInstance().getConnection() && now() < routeUntil) {
            if (view.equals("categories") && nextRoute >= 11 && nextRoute <= 13) route = nextRoute;
            collection = view.equals("wings") && nextRoute == 20;
        }
        routeConnection = null;
        nextRoute = 0;
        balance = data.getLong("available");
        for (int i = 0; i < menu.size; i++) if (data.contains("slot" + i)) slots.add(i);
    }

    private CompoundTag entry(int slot) { return data.getCompound("slot" + slot); }
    private String name(int slot) { return menu.getSlot(menu.position(slot)).getItem().getHoverName().getString(); }
    private int find(String id) {
        for (int i : slots) if (entry(i).getString("id").equals(id)) return i;
        return -1;
    }

    @Override public ServiceMenu getMenu() { return menu; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() {
        if (minecraft.screen == this && minecraft.player != null && minecraft.player.containerMenu == menu)
            minecraft.player.closeContainer();
        else super.onClose();
    }
    @Override public void removed() {
        if (minecraft.player != null) menu.removed(minecraft.player);
        super.removed();
    }
    @Override public void tick() {
        if (minecraft.player == null || minecraft.player.containerMenu != menu || !minecraft.player.isAlive()) {
            onClose();
            return;
        }
        if (route != 0 && menu.revision() != 0) {
            int target = route;
            route = 0;
            send(target);
            return;
        }
        if (needsFrame() && frame == null && attempts < 2 && now() >= queryAt && !pending) {
            attempts++;
            queryAt = now()+1600;
            privateReplyUntil = now()+5500;
            minecraft.getConnection().sendCommand("bmcprovador");
        }
        if (!changing.isEmpty() && now() >= queryAt) {
            changing = "";
            frame = null;
            attempts = 0;
            feedback = "Conferindo seleção…";
            rebuild();
        }
        if (readyAt != 0 && now() >= readyAt) { readyAt = 0; rebuild(); }
        if (revision != menu.revision()) {
            pending = false;
            rebuild();
        }
    }
    private boolean needsFrame() {
        return collection || view.equals("wardrobe") || view.equals("home") && menu.allows(41,0);
    }

    // Refresh only from a private, server-validated reply. Never retry a toggle.
    public void receive(FittingFrame result) {
        if (!needsFrame()) return;
        frame = result;
        feedback = "";
        if (!changing.isEmpty()) {
            var after = receipt(changing);
            feedback = after == null || !after.owned() ? "Seleção indisponível" :
                    after.worn() ? "Visual equipado" : "Visual removido";
        }
        changing = "";
        readyAt = now()+550;
        rebuild();
    }

    private FittingFrame.Item receipt(String id) {
        return frame == null ? null : frame.items().stream().filter(i -> i.id().equals(id)).findFirst().orElse(null);
    }

    private void change(String id) {
        var item = receipt(id);
        if (item == null || !item.owned() || artwork(id)==null || !changing.isEmpty() || readyAt != 0 || minecraft.getConnection()==null) return;
        changing = id;
        feedback = "Conferindo seleção…";
        queryAt = now()+5500;
        privateReplyUntil = queryAt;
        minecraft.getConnection().sendCommand("bmcprovador "+id);
        rebuild();
    }

    private void navigate(int target) {
        if (pending) return;
        nextRoute = target;
        routeUntil = now()+4000;
        routeConnection = new java.lang.ref.WeakReference<>(minecraft.getConnection());
        send(target == 20 ? 20 : 38);
    }

    private void send(int slot) {
        if (pending || !menu.allows(slot, 0) || minecraft.screen != this || minecraft.player == null
                || minecraft.player.containerMenu != menu || minecraft.gameMode == null) return;
        if (phone && slot != 49 && slot != 41 && slot != 42 && slot != 24) fromPhone();
        pending = true;
        minecraft.gameMode.handleInventoryMouseClick(menu.containerId, menu.position(slot), 0,
                ClickType.PICKUP, minecraft.player);
    }
    @Override protected void init() {
        w = Math.min(520, width - 24);
        h = Math.min(319, height - 20);
        x = (width - w)/2;
        y = (height - h)/2;
        bottom = y + h - 23;
        columns = w >= 403 ? 3 : 2;
        capacity = columns * (h >= 234 ? 2 : 1);
        page = Math.min(page, Math.max(0,(slots.size()-1)/capacity));
        if (data.getBoolean("lastPage")) {
            page = Math.max(0,(slots.size()-1)/capacity);
            data.remove("lastPage");
        }
        if (minecraft.player != null && (view.equals("wings") || view.equals("wing_confirm")))
            preview = new WingScreen.Mannequin(minecraft);
        rebuild();
    }
    private void back() {
        offset = 0;
        if (expanded) { expanded = false; rebuild(); }
        else if (wallet) { wallet = false; rebuild(); }
        else if (!focus.isEmpty()) { focus = ""; feedback = ""; rebuild(); }
        else if (selected >= 0) { selected = -1; rebuild(); }
        else if (view.endsWith("_confirm")) send(30);
        else if (view.equals("home")) {
            onClose();
            if (phone) MenuFiles.openDefault(minecraft);
        }
        else if (view.equals("wings") || view.equals("wardrobe")) {
            if (phone) fromPhone();
            onClose();
            if (minecraft.getConnection()!=null) minecraft.getConnection().sendCommand("gemas");
        } else send(45);
    }
    private void select(int slot) {
        feedback = "";
        selected = slot;
        if (view.equals("wings")) page=slots.indexOf(slot)/capacity;
        offset = angle = 0;
        rebuild();
    }
    private void rebuild() {
        clearWidgets();
        labels.clear();
        revision = menu.revision();
        maxOffset = 0;
        if (revision == 0) { text("Carregando…",x+4,y+10,PAPER); return; }
        if (route != 0) { text("Abrindo "+GROUPS[route-10]+"…",x+6,y+7,MINT); return; }
        boolean confirm = view.endsWith("_confirm");
        if (expanded) {
            enlarged(confirm ? 22 : selected);
            return;
        }
        if (!view.equals("home") || wallet) button(x,y,50,"‹ Voltar",this::back);
        else if (phone) button(x,y,54,"‹ Celular",this::back);
        text(wallet ? "Carteira" : switch (view) {
            case "home" -> phone ? "Gemas" : "BigMonCraft • Gemas";
            case "categories" -> "Categorias";
            case "wings" -> collection ? "Minha coleção" : "Catálogo de asas";
            case "wardrobe" -> switch (data.getString("category")) {
                case "head" -> "Chapéus";
                case "mochila" -> "Mochilas";
                default -> "Efeitos";
            };
            case "safari" -> "Safári";
            default -> "Confirmar";
        }, x + (view.equals("home") && !wallet && !phone ? 4 : 57), y+7, PAPER);
        String label = balance + " gemas";
        if (font.width(label)>w-190) label="Carteira";
        int bw = Math.max(66, font.width(label)+12);
        button(x+w-bw-29, y, bw, label, () -> { wallet = !wallet; offset = 0; rebuild(); });
        button(x+w-23,y,23,"×",this::onClose);
        if (wallet) {
            text("Total   " + data.getLong("total"),x+12,y+55,PAPER);
            text("Reservado   " + data.getLong("held"),x+12,y+77,SUB);
            text("Disponível   " + balance + " gemas",x+12,y+99,MINT);
            if (view.equals("home") && menu.allows(42,0)) button(x+12,y+124,116,"Histórico",()->send(42));
        } else if (view.equals("home")) home();
        else if (view.equals("categories")) categories();
        else if (!focus.isEmpty()) shelf();
        else if (view.equals("wardrobe") && selected < 0) wardrobe();
        else if (view.startsWith("wardrobe")) wearable(confirm ? 22 : selected, confirm);
        else if (collection && selected < 0) shelf();
        else if (view.equals("wings") && selected < 0) wings();
        else if (view.equals("safari") && selected < 0) safari();
        else detail(confirm ? 22 : selected, confirm);
    }
    private void text(String value, int left, int top, int color) {
        labels.add(g -> g.drawString(font,value,left,top,color,false));
    }
    private void button(int left, int top, int width, String title, Runnable action) {
        tile(left,top,width,21,title,action,null,false);
    }
    private void primary(int left, int top, int width, String title, Runnable action) {
        tile(left,top,width,21,title,action,null,true);
    }
    private void tile(int left,int top,int width,int height,String title,Runnable action,Paint paint,boolean primary) {
        var button = new Button(left,top,width,height,Component.literal(title),
                ignored -> { if (action != null) action.run(); },message -> message.get()) {
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial) {
                boolean over = active && isHoveredOrFocused();
                g.fill(left,top,left+getWidth(),top+getHeight(),over ? GOLD : primary && active ? MINT : EDGE);
                int inset = over ? 2 : 1;
                g.fill(left+inset,top+inset,left+getWidth()-inset,top+getHeight()-inset,
                        primary && active ? MINT : over ? 0xff28516c : TILE);
                if (paint != null) paint.draw(g);
                else {
                    var font = GemGalleryScreen.this.font;
                    g.drawString(font,getMessage(),left+(getWidth()-font.width(getMessage()))/2,
                            top+(getHeight()-8)/2,!active ? SUB : primary ? INK : PAPER,false);
                }
            }
        };
        button.active = action != null;
        addRenderableWidget(button);
    }
    private void sprite(GuiGraphics g, String path, int cx, int cy, int sw, int sh, int dw, int dh) {
        var id = ResourceLocation.fromNamespaceAndPath("bigminecraftaddons","textures/"+path+".png");
        if (minecraft.getResourceManager().getResource(id).isPresent())
            g.blit(id,cx-dw/2,cy-dh/2,dw,dh,0,0,sw,sh,sw,sh);
        else g.drawCenteredString(font,"Sem prévia",cx,cy-4,SUB);
    }
    private void icon(GuiGraphics g,String id,int cx,int cy,int size) {
        if (Wings.index(id)>0) sprite(g,"wings/"+id+"_icon",cx,cy,48,32,size,size*2/3);
        else {
            boolean combo=id.startsWith("combo_");
            String area = combo ? id.substring(6) : id;
            if (!REGIONS.contains(area) && !area.equals("shiny")) return;
            int side=combo ? size*2/3 : size;
            int move=combo ? size/5 : 0;
            booster(g,area,cx-move,cy-move/2,side);
            if (combo) booster(g,"shiny",cx+move,cy+move/2,side);
        }
    }
    private void booster(GuiGraphics g,String area,int cx,int cy,int size) {
        String path="item/safari/booster_"+area;
        var id=ResourceLocation.fromNamespaceAndPath("bigminecraftaddons","textures/"+path+".png");
        if (minecraft.getResourceManager().getResource(id).isPresent()) sprite(g,path,cx,cy,32,32,size,size);
        else if (area.equals("shiny")) g.drawCenteredString(font,"✦",cx,cy-4,GOLD);
        else sprite(g,"item/safari/icons/"+area,cx,cy,32,32,size,size);
    }
    private void enlarged(int slot) {
        String id=entry(slot).getString("id");
        int wing=Wings.index(id);
        boolean canModel=preview!=null && WingClient.hasModel(wing);
        int top=y+30, height=bottom-top-6;
        button(x,y,50,"‹ Voltar",this::back);
        text(name(slot),x+58,y+7,INK);
        button(x+w-23,y,23,"×",this::onClose);
        labels.add(g -> {
            g.fillGradient(x,top,x+w,top+height,0xffd8e4d7,0xffadc8be);
            if (spriteOnly || !canModel) icon(g,id,x+w/2,top+height/2,Math.min(w-10,(height-8)*3/2));
            else preview.draw(g,wing,angle,x,top,w,height);
        });
        String[] views={"Costas","Frente","Voo","Só a asa"};
        int step=(w+4)/4;
        for(int i=0;i<4;i++) {
            int v=i;
            tile(x+i*step,bottom,step-4,21,views[i],i<3 && !canModel ? null : () -> {
                spriteOnly=v==3;
                if (!spriteOnly) angle=v;
                rebuild();
            },null, (spriteOnly || !canModel) ? v==3 : angle==v);
        }
    }

    private void stage(GuiGraphics g,int x,int y,int w,int h) {
        g.fillGradient(x,y,x+w,y+h,INK,0xff1c4863);
        for(int col=10;col<w;col+=10) g.fill(x+col,y,x+col+1,y+h,0x0bafe2ee);
        for(int row=10;row<h;row+=10) g.fill(x,y+row,x+w,y+row+1,0x0bafe2ee);
    }

    private String count() {
        if (frame == null || frame.items().isEmpty()) return "";
        long wings = view.equals("home") ? data.getInt("count") :
                slots.stream().filter(i -> entry(i).getBoolean("owned")).count();
        return com.pedrodalben.bigminecraftaddons.menu.GemGallery.collectionCount(wings,frame);
    }

    private void art(GuiGraphics g,String id,int cx,int cy,int size) {
        var image = artwork(id);
        if (image == null) icon(g,id,cx,cy,size);
        else g.blit(image,cx-size/2,cy-size/2,0,0,size,size,size,size);
    }

    private void home() {
        if (!menu.allows(41,0)) { legacyHome(); return; }
        int top=y+31, gap=4, cw=(w-2*gap)/3, ch=(bottom-top-10)/2;
        String[] notes={"15 visuais","23 modelos","54 espaços","12 visuais","Boosters","Permanentes"};
        for (int i=0;i<6;i++) {
            int n=i, left=x+(cw+gap)*(i%3), t=top+(ch+gap)*(i/3);
            String title=i==5?"Minha coleção":GROUPS[i];
            String sub=i==5&&!count().isBlank()?count():notes[i];
            tile(left,t,cw,ch,title+" • "+sub,()->{
                if (n==0 || n==4) send(n==0?20:22);
                else navigate(n==5?20:10+n);
            },g->{
                int size=Math.min(78,ch-32);
                stage(g,left+4,t+4,cw-8,ch-32);
                int cx=left+cw/2,cy=t+(ch-24)/2;
                if (n==5) {
                    art(g,"wing_06",cx,cy,size);
                    art(g,"head_comet",cx,cy,Math.max(16,size/2));
                } else if (n==4) sprite(g,"item/safari/icons/floresta",cx,cy,32,32,size,size);
                else art(g,ART[n],cx,cy,size);
                g.drawCenteredString(font,title,cx,t+ch-24,n==5?GOLD:PAPER);
                g.drawCenteredString(font,sub,cx,t+ch-12,MINT);
            },false);
        }
        if (menu.allows(24,0) && (data.getBoolean("easyVipCheckout")||data.getBoolean("pixPreview")))
            primary(x,bottom,112,data.getBoolean("easyVipCheckout")?"Comprar gemas":"Prévia de pacotes",()->send(24));
        else text("Compra pausada",x+2,bottom+7,SUB);
        button(x+w-84,bottom,84,"Carteira",()->{wallet=true;rebuild();});
        if (menu.allows(42,0)) button(x+w-168,bottom,80,"Histórico",()->send(42));
    }

    private void legacyHome() {
        int cw=(w-6)/2, top=y+34, ch=bottom-top-34;
        for (int i=0; i<2; i++) {
            boolean wing=i==0;
            int left=x+i*(cw+6), slot=wing ? 20 : 22;
            String title=wing ? "Asas permanentes" : "Safári";
            String body=wing ? "15 visuais • 50 gemas cada" : "Encontros, Shiny e combo";
            tile(left,top,cw,ch,title+" • "+body,()->send(slot),g->{
                int size=Math.min(wing ? 144 : 80, (ch-48)*(wing ? 3 : 2)/2);
                stage(g,left+5,top+5,cw-10,ch-48);
                if (wing) icon(g,"wing_01",left+cw/2,top+(ch-38)/2,size);
                else sprite(g,"item/safari/icons/floresta",left+cw/2,top+(ch-38)/2,32,32,size,size);
                g.drawString(font,title+"  ›",left+8,top+ch-35,MINT,false);
                g.drawWordWrap(font,Component.literal(body),left+8,top+ch-22,cw-14,SUB);
            },false);
        }
        var links = new ArrayList<>(List.of(40,38));
        if (menu.allows(41,0)) links.add(41);
        if (menu.allows(42,0)) links.add(42);
        int step=(w+4)/links.size();
        for (int i=0; i<links.size(); i++) {
            int slot=links.get(i);
            button(x+step*i,bottom-28,step-4,switch(slot) {
                case 40 -> "Coleção "+data.getInt("count")+"/15";
                case 38 -> "Categorias";
                case 41 -> "Provador";
                default -> "Histórico";
            },()->send(slot));
        }
        if (menu.allows(24, 0) && data.getBoolean("easyVipCheckout"))
            button(x,bottom,130,"Comprar gemas",()->send(24));
        else if (menu.allows(24, 0) && data.getBoolean("pixPreview")) button(x,bottom,130,"Prévia de pacotes",()->send(24));
        else text("Compra de gemas indisponível",x+4,bottom+7,SUB);
    }
    private void categories() {
        int cw = (w-6)/2, ch = (h-34)/3-4;
        int[] actions = {10, 11, 12, 13, 40};
        String[] art = {"wing_01", "head_rally", "mochila_treinador", "effects_orvalho", "floresta"};
        for (int i = 0; i < actions.length; i++) {
            int slot = actions[i], left = x+(i%2)*(cw+6), top = y+31+(i/2)*(ch+4);
            String id = art[i], label = name(slot);
            var image = artwork(id);
            int size = Math.min(46, ch-10);
            tile(left,top,i == 4 ? w : cw,ch,label,()->send(slot),g -> {
                if (image == null) icon(g,id,left+size/2+5,top+ch/2,size);
                else g.blit(image,left+5,top+(ch-size)/2,0,0,size,size,size,size);
                g.drawString(font,label+"  ›",left+size+9,top+(ch-8)/2,MINT,false);
            },false);
        }
    }

    private ResourceLocation artwork(String id) {
        Effect effect = Effect.lookup(id);
        if (effect != null) return ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", effect.texture());
        if (id.startsWith("head_")) return HeadCosmetics.items().stream().filter(i -> i.id().equals(id))
                .map(HeadCosmetics.Item::preview).findFirst().orElse(null);
        return Mochilas.catalog().stream().filter(i -> i.id().equals(id))
                .map(Mochilas.Entry::icon).findFirst().orElse(null);
    }

    private void fitting(int slot) {
        if (pending || !menu.allows(49, 0)) return;
        focus = entry(slot).getString("id");
        filter = focus.startsWith("head_") ? 1 : focus.startsWith("mochila_") ? 2 : 3;
        offset = 0;
        feedback = "";
        rebuild();
    }

    private String status(FittingFrame.Item item) {
        if (item == null) return frame == null && attempts < 2 ? "Consultando coleção…" : "Indisponível";
        if (!item.owned()) return "Bloqueado";
        if (!item.worn()) return "Na coleção";
        String id=item.id();
        if (id.startsWith("mochila_") && minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.ELYTRA))
            return "Equipada • Oculta pelo élitro";
        if (id.startsWith("head_") && !minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty())
            return "Equipado • Oculto pelo capacete";
        return id.startsWith("mochila_") ? "Equipada" : "Equipado";
    }

    private void equipButton(FittingFrame.Item item) {
        boolean enabled = item!=null && item.owned() && changing.isEmpty() && readyAt==0;
        String label = !changing.isEmpty() ? "Aguarde…" : item==null ? "Consultar" : item.worn() ? "Desequipar" : "Equipar";
        primary(x+w-125,bottom,125,label,enabled ? ()->change(item.id()) :
                item==null && attempts>=2 ? ()->{attempts=0;queryAt=now();rebuild();} : null);
    }

    private String titleFor(String id) {
        var effect=Effect.lookup(id);
        if (effect!=null) return effect.title;
        if (id.startsWith("head_")) return HeadCosmetics.items().stream().filter(i->i.id().equals(id))
                .map(HeadCosmetics.Item::name).findFirst().orElse("Indisponível");
        return Mochilas.catalog().stream().filter(i->i.id().equals(id)).map(Mochilas.Entry::name)
                .findFirst().orElse("Indisponível");
    }

    private static final String BAG_HELP =
            "Cada compra cria um baú virtual de 54 espaços. Duas mochilas somam 108 espaços em dois baús. "
            + "Use /mochila para abrir ou escolher um baú. Acesse direto com /mochila 1 ou /mochila 2. "
            + "Trocar ou remover o visual mantém os itens guardados. Abra em Sobrevivência, a pé no mundo normal.";

    private void bagButton(FittingFrame.Item item) {
        if (item == null || !item.owned() || !item.id().startsWith("mochila_")) return;
        button(x,bottom-24,100,"Abrir mochila",()->{
            if (pending || !changing.isEmpty() || minecraft.getConnection()==null) return;
            onClose();
            minecraft.getConnection().sendCommand("mochila");
        });
    }

    private void shelf() {
        if (!focus.isEmpty()) {
            var item=receipt(focus);
            var effect=Effect.lookup(focus);
            int cy=(y+30+bottom)/2;
            labels.add(g->{
                stage(g,x,y+30,100,bottom-y-38);
                if (effect!=null) EffectPreview.draw(g,effect,x+2,cy-32,
                    minecraft.options.particles().get()==net.minecraft.client.ParticleStatus.MINIMAL ? 10 : minecraft.player.tickCount);
                else art(g,focus,x+50,cy,82);
            });
            String note=effect==null ? filter==2 ? BAG_HELP :
                    "Um chapéu por vez." : switch (effect.slot) {
                case AURA -> "Aura";
                case TRAIL -> "Rastro";
                case ARRIVAL -> "Chegada";
                case CAPTURE -> "Captura";
            }+" • Um por tipo";
            paragraphs(List.of(titleFor(focus),status(item),note,feedback),x+110,y+36,w-110,bottom-y-44);
            button(x,bottom,92,collection?"‹ Minha coleção":"‹ Catálogo",this::back);
            if (item!=null && !item.owned()) {
                if (collection) button(x+w-135,bottom,135,"Ver "+GROUPS[filter],()->navigate(filter+10));
                else text("Prévia gratuita",x+w-99,bottom+7,MINT);
            }
            else { equipButton(item); bagButton(item); }
            return;
        }
        int step=(w+3)/4;
        for(int i=0;i<4;i++) {
            int n=i;
            Runnable action=()->{filter=n;shelfPage=0;rebuild();};
            if (filter==i) primary(x+step*i,y+30,step-3,GROUPS[i],action);
            else button(x+step*i,y+30,step-3,GROUPS[i],action);
        }
        if (filter!=0 && (frame==null || frame.items().isEmpty())) {
            text(frame==null && attempts<2?"Consultando coleção…":"Coleção indisponível",x+6,y+70,SUB);
            button(x,bottom,110,"Atualizar",()->{frame=null;attempts=0;queryAt=now();});
            return;
        }
        String prefix=switch(filter) {case 1->"head_";case 2->"mochila_";default->"effects_";};
        var ids=new ArrayList<String>();
        if (filter==0) {
            for(int slot:slots) if (entry(slot).getBoolean("owned")) ids.add(entry(slot).getString("id"));
        } else for(var item:frame.items()) if(item.owned() && item.id().startsWith(prefix)) ids.add(item.id());
        if (ids.isEmpty()) {
            text("Você ainda não tem itens nesta categoria.",x+6,y+70,SUB);
            button(x,bottom,110,"Ver loja",this::back);
            return;
        }
        int rows=h>=237?2:1, limit=columns*rows, pages=(ids.size()+limit-1)/limit;
        shelfPage=Math.min(shelfPage,pages-1);
        int cw=(w+4)/columns-4,ch=(bottom-y-56)/rows-4;
        for (int i=0;i<limit && shelfPage*limit+i<ids.size();i++) {
            String id=ids.get(shelfPage*limit+i);
            int slot=find(id), wing=Wings.index(id);
            int l=x+i%columns*(cw+4),t=y+56+i/columns*(ch+4);
            String title=wing>0?name(slot):titleFor(id);
            String state=wing>0 ? WingClient.equipped(wing)?"Equipada":"Na coleção"
                    : status(receipt(id));
            tile(l,t,cw,ch,title+" • "+state,()->{
                if(wing>0) select(slot);
                else {focus=id;feedback="";offset=0;rebuild();}
            },g->{
                art(g,id,l+cw/2,t+(ch-24)/2,Math.min(69,ch-29));
                g.drawString(font,font.plainSubstrByWidth(title,cw-10),l+5,t+ch-24,PAPER,false);
                g.drawString(font,font.plainSubstrByWidth(state,cw-10),l+5,t+ch-12,
                        state.startsWith("Bloq")?SUB:state.startsWith("Equip")?MINT:GOLD,false);
            },false);
        }
        button(x,bottom,30,"‹",shelfPage==0?null:()->{shelfPage--;rebuild();});
        text((shelfPage+1)+" / "+pages,x+37,bottom+7,PAPER);
        button(x+78,bottom,30,"›",shelfPage+1>=pages?null:()->{shelfPage++;rebuild();});
        button(x+w-110,bottom,110,"Ver loja",this::back);
    }

    private void wardrobe() {
        int cw = (w + 5) / columns - 5, ch = (bottom - y - 29) / (capacity / columns) - 5;
        for (int k = 0; k < capacity && page * capacity + k < slots.size(); k++) {
            int slot = slots.get(page * capacity + k);
            int left = x + k % columns * (cw + 5), top = y + 29 + k / columns * (ch + 5);
            var item = entry(slot);
            var art = artwork(item.getString("id"));
            String title = name(slot);
            String status = item.getBoolean("owned") ? status(receipt(item.getString("id"))) : item.getLong("cost") + " gemas"
                    + (item.getBoolean("available") ? "  ›" : " • Bloqueado");
            tile(left, top, cw, ch, title + " • " + status, () -> select(slot), g -> {
                int size = Math.min(82, ch - 36);
                stage(g, left + 4, top + 4, cw - 8, ch - 34);
                if (art != null) g.blit(art, left + (cw-size)/2, top + (ch-26-size)/2, 0, 0, size, size, size, size);
                else g.drawCenteredString(font, "Sem prévia", left + cw/2, top + 10, SUB);
                g.drawString(font, font.plainSubstrByWidth(title, cw-12), left+6, top+ch-25, PAPER, false);
                g.drawString(font, font.plainSubstrByWidth(status,cw-12), left+6, top+ch-13, item.getBoolean("owned") ? MINT : GOLD, false);
            }, false);
        }
        int pages = (slots.size()+capacity-1)/capacity;
        int prior = data.getInt("page") * ((21+capacity-1)/capacity);
        int remaining = Math.max(0, data.getInt("totalItems") - slots.size());
        int total = prior + pages + (menu.allows(50,0) ? (remaining+capacity-1)/capacity : 0);
        button(x,bottom,32,"‹",page > 0 ? () -> {page--; rebuild();} : menu.allows(48,0) ? () -> send(48) : null);
        text((prior+page+1)+" / "+total,x+41,bottom+7,PAPER);
        button(x+86,bottom,32,"›",page+1 < pages ? () -> {page++; rebuild();} : menu.allows(50,0) ? () -> send(50) : null);
        button(x+w-100,bottom,100,"Provador grátis",()->fitting(slots.get(page*capacity)));
    }

    private void wearable(int slot, boolean confirm) {
        var item = entry(slot);
        String id = item.getString("id");
        boolean mine = item.getBoolean("owned"), available = item.getBoolean("available");
        long cost = item.getLong("cost");
        var art = artwork(id);
        int left = x + 110, center = (y+29+bottom)/2;
        labels.add(g -> {
            stage(g, x, y+29, 103, bottom-y-34);
            var effect = Effect.lookup(id);
            if (effect != null) EffectPreview.draw(g, effect, x+4, center-32,
                    minecraft.options.particles().get() == net.minecraft.client.ParticleStatus.MINIMAL ? 10 : minecraft.player.tickCount);
            else if (art != null) g.blit(art, x+15, center-36, 0, 0, 72, 72, 72, 72);
        });
        var saved = receipt(id);
        String state = mine ? status(saved) : !available ? "Compra indisponível" :
                balance < cost ? "Faltam " + (cost-balance) + " gemas" : "Saldo após a compra • " + (balance-cost);
        if (id.startsWith("mochila_") && (mine || available)) {
            paragraphs(List.of(name(slot), cost+" gemas", state, feedback, BAG_HELP),
                    left, y+36, w-110, bottom-y-46);
            if (mine && !confirm) bagButton(saved);
        } else paragraphs(List.of(name(slot), item.getString("detail"), cost+" gemas", state, feedback),
                left, y+36, w-110, bottom-y-46);
        if (confirm || !available && !mine) button(x,bottom,100,confirm ? "Cancelar" : "‹ Catálogo",this::back);
        else button(x,bottom,100,"Provador grátis",()->fitting(slot));
        if (confirm) primary(x+w-166,bottom,166,"Confirmar • "+cost+" gemas",menu.allows(32,0) && art != null ? ()->send(32) : null);
        else if (mine) equipButton(saved);
        else if (!available) button(x+w-140,bottom,140,"Abrir provador",()->fitting(slot));
        else primary(x+w-166,bottom,166,art == null ? "Sem prévia" : "Revisar compra",art == null ? null : ()->send(slot));
    }

    private void wings() {
        int cols=columns, gap=5, cw=(w+gap)/cols-gap, rows=capacity/cols;
        int top=y+29,ch=(bottom-top)/rows-gap;
        for (int k=0; k<capacity && page*capacity+k<slots.size(); k++) {
            int slot=slots.get(page*capacity+k);
            int left=x+k%cols*(cw+gap), t=top+k/cols*(ch+gap);
            var item=entry(slot);
            String id=item.getString("id"), title=name(slot), badge=item.getString("badge");
            String status=item.getBoolean("owned") ? WingClient.equipped(Wings.index(id)) ? "Equipada" : "Na coleção"
                    : item.getLong("cost")+" gemas";
            if (badge.isBlank()) badge="Sem bônus ativo";
            String effect=badge;
            tile(left,t,cw,ch,title+" • "+effect+" • "+status,()->select(slot),g->{
                int art=ch-49;
                stage(g,left+4,t+4,cw-8,art-4);
                g.drawString(font,id.substring(5),left+7,t+7,SUB,false);
                icon(g,id,left+cw/2,t+(art+4)/2,Math.min(96,(art-4)*3/2));
                g.drawString(font,title,left+6,t+art+3,PAPER,false);
                g.drawWordWrap(font,Component.literal(effect),left+6,t+art+14,cw-12,MINT);
                g.drawString(font,status,left+6,t+ch-13,GOLD,false);
                String more = cw>124 ? "Detalhes ›" : "›";
                g.drawString(font,more,left+cw-6-font.width(more),t+ch-13,MINT,false);
            },false);
        }
        int pages=(slots.size()+capacity-1)/capacity;
        button(x,bottom,32,"‹",page==0?null:()->{page--;rebuild();});
        text((page+1)+" / "+pages,x+41,bottom+7,PAPER);
        button(x+79,bottom,32,"›",page+1==pages?null:()->{page++;rebuild();});
        button(x+w-97,bottom,97,"Minha coleção",()->{collection=true;rebuild();});
    }
    private String reason(int slot) {
        var d = entry(slot);
        long until = d.getLong("until");
        if (until > 0) {
            long seconds = Math.max(0, (until-menu.serverClock()+999)/1000);
            return seconds == 0 ? "Expirou • Atualize" : "Ativo • " + (seconds/60) + " min " + seconds%60 + " s";
        }
        String reason = d.getString("reason");
        if (!reason.isBlank()) return reason;
        if (!menu.allows(slot,0)) return "Oferta indisponível";
        return balance < d.getLong("cost") ? "Faltam "+(d.getLong("cost")-balance)+" gemas" : "";
    }
    private String savings(CompoundTag d) {
        long a=d.getInt("regionalCost"), b=d.getInt("shinyCost"), cost=d.getLong("cost");
        if (a<=0 || b<=0 || cost<=0 || cost>=a+b) return "";
        return a+" + "+b+" = "+(a+b)+" • Economize "+(a+b-cost);
    }
    private String kind(CompoundTag d) {
        String id=d.getString("id");
        return id.equals("shiny") ? "Chance de Shiny" : id.startsWith("combo_") ? "Combo" : "Mais encontros";
    }
    private void safari() {
        var available = REGIONS.stream().filter(id->find(id)>=0).toList();
        if (available.isEmpty() && find("shiny")<0) {
            text("Serviço do Safári indisponível.",x+8,y+62,PAPER);
            button(x+8,y+90,116,"Tentar novamente",()->send(43));
            return;
        }
        String area=available.isEmpty() ? "" : available.get(region%available.size());
        int regional=find(area);
        if (regional>=0) {
            button(x,y+28,26,"‹",()->{region=Math.floorMod(region-1,available.size());rebuild();});
            text("Região • "+entry(regional).getString("area")+"   "+(region+1)+"/"+available.size(),x+33,y+35,MINT);
            button(x+w-26,y+28,26,"›",()->{region=(region+1)%available.size();rebuild();});
        }
        int top=y+55, step=(bottom-top-18)/3;
        boolean wide=w>=403 && step>=55 && regional>=0 && find("shiny")>=0 && find("combo_"+area)>=0;
        int row=0;
        for (int slot : new int[]{regional,find("shiny"),find("combo_"+area)}) {
            if (slot<0) continue;
            var d=entry(slot);
            String id=d.getString("id"), title=kind(d), cost=d.getLong("cost")>0 ? d.getLong("cost")+" gemas" : "Sem preço";
            boolean combo=id.startsWith("combo_");
            String summary=combo ? "Regional + Shiny"+(savings(d).isBlank() ? "" : " • "+savings(d)) : d.getString("rate");
            if (wide) {
                int cw=(w+5)/3-5, left=x+row++*(cw+5), ch=step*3-4;
                String scope=id.equals("shiny") ? "Todos os Safáris" : d.getString("area");
                String copy=combo ? (savings(d).isBlank() ? "Os dois efeitos juntos" : savings(d)+" gemas") : summary;
                tile(left,top,cw,ch,title+" • "+scope+" • "+summary+" • "+cost+" • "+reason(slot),()->select(slot),g->{
                    int art=ch-114;
                    stage(g,left+4,top+4,cw-8,art-4);
                    icon(g,id,left+cw/2,top+(art+4)/2,Math.min(52,art-8));
                    g.drawString(font,combo ? "Combo • Os dois" : title,left+7,top+art+6,PAPER,false);
                    g.drawString(font,combo ? "Regional + Shiny" : scope,left+7,top+art+19,MINT,false);
                    g.drawWordWrap(font,Component.literal(copy),left+7,top+art+34,cw-14,SUB);
                    g.drawString(font,cost+"  ›",left+7,top+ch-47,GOLD,false);
                    g.fill(left+6,top+ch-35,left+cw-6,top+ch-34,EDGE);
                    String state=reason(slot);
                    g.drawWordWrap(font,Component.literal(state.isBlank() ? "Ver detalhes ›" : state),
                            left+7,top+ch-28,cw-14,state.isBlank()?MINT:PAPER);
                },false);
                continue;
            }
            int t=top+row++*step;
            tile(x,t,w,step-4,title+" • "+summary+" • "+cost+" • "+reason(slot),()->select(slot),g->{
                int size=Math.min(36,step-10);
                icon(g,id,x+size/2+5,t+step/2-2,size);
                int left=x+size+10;
                g.drawString(font,title,left,t+5,PAPER,false);
                g.drawString(font,cost,x+w-8-font.width(cost),t+5,GOLD,false);
                g.drawWordWrap(font,Component.literal(summary),left,t+16,w-size-17,SUB);
                String blocked=reason(slot);
                if (step>=40 && font.width(summary)<=w-size-17)
                    g.drawString(font,blocked.isBlank() ? "Ver detalhes ›" : blocked,left,t+step-14,MINT,false);
            },false);
        }
        text("Shiny em todos • Regional na região escolhida",x+2,bottom-15,SUB);
        button(x+w-77,bottom,77,"Atualizar",()->send(43));
        int sample=regional<0 ? find("shiny") : regional;
        text(entry(sample).getString("duration"),x+2,bottom+7,GOLD);
    }
    private void detail(int slot, boolean confirm) {
        var d=entry(slot);
        String id=d.getString("id");
        int wing=Wings.index(id);
        boolean owned=d.getBoolean("owned");
        long cost=d.getLong("cost");
        int top=y+30;
        String title=wing>0 ? name(slot) : kind(d)+(id.equals("shiny") ? " • Todos os Safáris" : " • "+d.getString("area"));
        text(title,x+3,top,PAPER);
        String price=owned ? WingClient.equipped(wing) ? "Equipada" : "Na coleção" : cost>0 ? cost+" gemas" : "Preço indisponível";
        text(price,x+w-font.width(price)-4,top,GOLD);
        int pw=wing>0 ? Math.min(w*43/100,216) : 0;
        int left=x+pw+(wing>0 ? 10 : 4), bodyWidth=x+w-left-4;
        var lines=new ArrayList<String>();
        if (wing>0) {
            int ah=bottom-top-45;
            tile(x,top+16,pw,ah,"Ampliar prévia de "+title,()->{
                expanded=true;
                spriteOnly=false;
                rebuild();
            },g->{
                stage(g,x+2,top+18,pw-4,ah-4);
                if (preview!=null && WingClient.hasModel(wing)) preview.draw(g,wing,angle,x+2,top+18,pw-4,ah-18);
                else icon(g,id,x+pw/2,top+16+ah/2,Math.min(120,pw-12));
                g.drawCenteredString(font,"Ampliar prévia",x+pw/2,top+ah+2,MINT);
            },false);
            String[] angles={"Costas","Frente","Voo"};
            for (int n=0;n<3;n++) {
                int v=n;
                tile(x+n*pw/3,bottom-24,pw/3-1,20,angles[n],()->{angle=v;rebuild();},null,angle==n);
            }
            lines.add("Asa permanente • Prévia sem custo");
            if (d.contains("effect")) {
                lines.add(d.getString("effect"));
                if (d.getInt("cooldown")>0) lines.add("Intervalo de "+d.getInt("cooldown")+" s");
                lines.add("Em sobrevivência, após 30 s sem combate. Não acumula com outros bônus.");
                lines.add("Bloqueado em PvP, arenas, ginásios, raids, torneios, masmorras, Safári, instâncias e batalhas.");
            } else lines.add("Nenhum benefício ativo informado pelo servidor.");
        } else {
            lines.add(d.getString("scope"));
            lines.add(d.getString("rate"));
            if (d.contains("shiny")) lines.add(d.getString("shiny"));
            lines.add(d.getString("limits"));
            lines.add(d.getString("duration"));
            lines.add("Ativa imediatamente, fora da expedição. Não inclui ingresso nem estende a visita.");
            lines.add("Visita com bônus fora do ranking, mesmo se o efeito expirar. O mesmo bônus não acumula.");
            if (!savings(d).isEmpty()) lines.add(savings(d)+" gemas");
        }
        String blocked=confirm ? (!menu.allows(32,0) ? (cost>balance ? "Faltam "+(cost-balance)+" gemas" : "Indisponível") : "")
                : owned ? "" : reason(slot);
        if (confirm && blocked.isEmpty()) lines.add(0,"Saldo após confirmar • "+(balance-cost)+" gemas");
        if (!blocked.isBlank()) lines.add(0,blocked);
        paragraphs(lines,left,top+17,bodyWidth,bottom-top-21);
        if (confirm) {
            button(x,bottom,78,"Cancelar",()->send(30));
            primary(x+w-179,bottom,179,blocked.isBlank() ?
                    (wing>0 ? "Comprar por " : "Ativar por ")+cost+" gemas" : "Indisponível",
                    blocked.isBlank() ? ()->send(32) : null);
        } else {
            if (wing>0 && collection) {
                button(x,bottom,92,"‹ Minha coleção",this::back);
            } else if (wing>0) {
                button(x,bottom,30,"‹",()->select(slots.get(Math.floorMod(slots.indexOf(slot)-1,slots.size()))));
                button(x+34,bottom,30,"›",()->select(slots.get((slots.indexOf(slot)+1)%slots.size())));
            } else button(x,bottom,79,"Atualizar",()->send(43));
            primary(x+w-178,bottom,178,owned ? WingClient.equipped(wing) ? "Desativar asa" : "Equipar asa" :
                    blocked.isBlank() ? (wing>0 ? "Revisar compra" : "Revisar ativação") : "Indisponível",
                    owned ? ()->wingAction(WingClient.equipped(wing) ? "asas desativar" : "asas equipar "+id) : blocked.isBlank() ? ()->send(slot) : null);
        }
    }
    private void paragraphs(List<String> sections,int left,int top,int width,int height) {
        var wrapped = new ArrayList<net.minecraft.util.FormattedCharSequence>();
        var starts=new ArrayList<Integer>();
        for (String section:sections) {
            starts.add(wrapped.size());
            wrapped.addAll(font.split(Component.literal(section),width-25));
        }
        int gap=Math.clamp((height-11*wrapped.size())/Math.max(1,sections.size()-1),0,7);
        int count=Math.max(1,height/11);
        maxOffset=Math.max(0,wrapped.size()-count);
        offset=Math.clamp(offset,0,maxOffset);
        labels.add(g->{
            int py=top;
            for(int i=0;i<count && offset+i<wrapped.size();i++) {
                int n=i+offset;
                if (i>0 && starts.contains(n)) py+=gap;
                g.drawString(font,wrapped.get(n),left,py,n==0 ? MINT : starts.contains(n) ? PAPER : SUB,false);
                py+=11;
            }
        });
        if (maxOffset>0) {
            button(left+width-21,top,21,"↑",offset==0?null:()->scroll(-count+1));
            button(left+width-21,top+height-22,21,"↓",offset>=maxOffset?null:()->scroll(count-1));
        }
    }
    private void scroll(int delta) { offset=Math.clamp(offset+delta,0,maxOffset); rebuild(); }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if (maxOffset==0) return super.mouseScrolled(mx,my,dx,dy);
        scroll(dy>0 ? -2 : 2);
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (key==GLFW.GLFW_KEY_ESCAPE) { back();return true; }
        if (key==GLFW.GLFW_KEY_PAGE_DOWN || key==GLFW.GLFW_KEY_PAGE_UP) {
            scroll(key==GLFW.GLFW_KEY_PAGE_DOWN ? 4 : -4);return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        g.fill(0,0,width,height,0x9e020810);
        g.fill(x-7,y-7,x+w+7,y+h+7,EDGE);
        g.fill(x-6,y-6,x+w+6,y+h+6,expanded ? 0xfff4edda : INK);
        g.fill(x-6,y-6,x+w+6,y-3,0xffeb5750);
        g.fill(x-1,y+24,x+w+1,y+25,EDGE);
        for (Paint label:labels) label.draw(g);
        super.render(g,mx,my,partial);
    }
    // Screen.render calls this after the custom labels. Dim the world only once, before them.
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {}
}
