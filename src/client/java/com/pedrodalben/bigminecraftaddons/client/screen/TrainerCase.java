package com.pedrodalben.bigminecraftaddons.client.screen;

import net.minecraft.client.gui.GuiGraphics;

/** Shared casing for phone pages and synchronized landscape panels. */
final class TrainerCase {
    private TrainerCase() {}

    static void draw(GuiGraphics g, int x, int y, int w, int h, int shell, int light) {
        cut(g,x+2,y+4,w,h,10,0x77000000);
        cut(g,x,y,w,h,10,0xFF39131C);
        cut(g,x+1,y+1,w-2,h-2,9,shell);
        cut(g,x+2,y+2,w-4,h-4,8,0x50FFFFFF);
        cut(g,x+3,y+3,w-6,h-6,8,shell);
        cut(g,x+7,y+7,w-14,h-14,7,0xFF761F25);
        cut(g,x+8,y+8,w-16,h-16,6,0xFF101723);
        for (int side : new int[]{0,1}) {
            int edge = side == 0 ? x-2 : x+w-7;
            int grip = Math.min(55,h/5);
            for (int top : new int[]{y+h/4-grip/2,y+3*h/4-grip/2}) {
                cut(g,edge,top,9,grip,3,0xFF111621);
                for (int j=4;j<grip-4;j+=5) {
                    g.fill(edge+2,top+j,edge+5,top+j+2,0xFF424452);
                    g.fill(edge+5,top+j-1,edge+7,top+j+1,0xFF424452);
                }
            }
            for (int py : new int[]{y+6,y+h-11}) {
                int px = side == 0 ? x+7 : x+w-12;
                cut(g,px,py,5,5,1,0xFF401C26);
                g.fill(px+1,py+1,px+4,py+4,0xFF9CA7B4);
                g.fill(px+1,py+2,px+4,py+3,0xFF354052);
            }
        }
        for (int py : new int[]{y+1,y+h-10}) {
            int c=x+w/2;
            cut(g,c-25,py,50,10,4,0xFF30313D);
            cut(g,c-16,py+2,32,6,2,0xFF060F1C);
            cut(g,c-10,py+4,20,2,1,light);
            for (int j=0;j<3;j++) {
                g.fill(c-39+j*4,py+3,c-37+j*4,py+6,0xFF481621);
                g.fill(c+29+j*4,py+3,c+31+j*4,py+6,0xFF481621);
            }
        }
    }

    static void cut(GuiGraphics g,int x,int y,int w,int h,int bevel,int color) {
        g.fill(x,y+bevel,x+w,y+h-bevel,color);
        for (int i=0;i<bevel;i++) {
            int l=x+bevel-i,r=x+w-bevel+i;
            g.fill(l,y+i,r,y+i+1,color);
            g.fill(l,y+h-i-1,r,y+h-i,color);
        }
    }
}
