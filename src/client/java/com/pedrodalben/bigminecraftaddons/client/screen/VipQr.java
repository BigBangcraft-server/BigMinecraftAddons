package com.pedrodalben.bigminecraftaddons.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Exactly two colors. Keep the original quiet zone and scale by whole pixels. */
final class VipQr implements AutoCloseable {
    private final ResourceLocation id;

    VipQr(byte[] bits) {
        if (bits.length!=2048) throw new IllegalArgumentException();
        var image = new NativeImage(128,128,false);
        for (int i=0;i<16384;i++)
            image.setPixelRGBA(i%128,i/128, (bits[i/8] & (128 >>> (i%8)))!=0 ? 0xFF000000 : 0xFFFFFFFF);
        var texture=new DynamicTexture(image);
        texture.setFilter(false,false);
        id=Minecraft.getInstance().getTextureManager().register("vip_pix",texture);
    }

    void draw(GuiGraphics graphics,int x,int y,int size) {
        graphics.blit(id,x,y,size,size,0,0,128,128,128,128);
    }

    @Override public void close() { Minecraft.getInstance().getTextureManager().release(id); }
}
