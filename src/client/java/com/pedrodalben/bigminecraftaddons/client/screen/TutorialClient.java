package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.tutorial.Tutorials.State;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;

public final class TutorialClient {
    private TutorialClient(){}
    private static Set<String> read=Set.of();
    private static boolean connected;
    private static Screen previous;
    public static boolean pending(String id){return connected&&!read.contains(id);}
    public static void init(){
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{read=Set.of();connected=false;previous=null;});
        ClientPlayNetworking.registerGlobalReceiver(State.TYPE,(msg,context)->{
            connected=true;
            read=new HashSet<>(Arrays.asList(msg.read().split(",")));
            if(Set.of("guia","diarias","chaves").contains(msg.tab()))
                context.client().tell(()->MenuFiles.openTutorialTab(context.client(),msg.tab()));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            var s=mc.screen;
            if(s==previous || !connected)return;
            previous=s;
            if(s==null || !pending("terrenos") || !s.getClass().getName().equals("dev.ftb.mods.ftblibrary.ui.ScreenWrapper"))return;
            try {
                var gui=s.getClass().getMethod("getGui").invoke(s);
                if(gui!=null && gui.getClass().getName().equals("dev.ftb.mods.ftbchunks.client.gui.ChunkScreen"))
                    request(mc,"terrenos");
            } catch(ReflectiveOperationException ignored){ /* Optional FTB version. */ }
        });
    }
    static void request(Minecraft client,String id){
        var conn=client.getConnection();
        if(conn!=null && pending(id))conn.sendCommand("guias iniciar "+id);
    }
}
