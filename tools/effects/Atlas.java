import com.pedrodalben.bigminecraftaddons.effects.Effect;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

class Atlas {
    static String shape(Effect e) {
        return switch(e) {
            case ORVALHO -> "....2/...22/...212/..2111/..21111/.2311111/.2311111/.2211111/..22221";
            case BROTO -> ".......22/....22221/..2222111/.22231111/.2231111/.231111/.3111/21";
            case BRASA -> "....1/...11/...112/.1.1112/.111112.1/111221111/112321111/.1232211/..22211";
            case RAIO -> "....2222/...2322/..2322/.2222/111222221/...1221/..122/..12/.1";
            case NEVE -> "....2/.2.121.2/..21212/.1123211/222333222/.1123211/..21212/.2.121.2/....2";
            case PETALA -> "..22.22/.2321222/232212221/222212211/.2211211/..11121/...111/....1";
            case PORTAL -> "...2222/..23..22/.23....21/.2..22..1/21.211.11/11.2..11/.11.111/..111";
            case MARE -> ".....222/...22332/..2311.2/.231...1/.21.2/21.221.22/112111221/.1111111";
            case CRISTAL -> "....2/...232/..22321/.2223211/.1223111/..12311/..12311/...121/....1";
            case ESTRELA -> "....2/...222/...232/222232222/.2233321/..22321/..21111/.21...11";
            case CORACAO -> ".22...22/2322.2221/232222221/222222211/.2222211/..22111/...211/....1";
            case INSIGNIA -> ".22...22/1222.2221/112222211/11.232.11/11..2..11/11.....11/.11...11/...111";
        };
    }
    static void label(Graphics2D g, String s, int x,int y,int size,int rgb) {
        g.setColor(new Color(rgb));
        g.setFont(new Font("DejaVu Sans",Font.BOLD,size));
        g.drawString(s,x,y);
    }
    public static void main(String[] args) throws Exception {
        File dir = new File("src/main/resources/assets/bigminecraftaddons/textures/effects");
        dir.mkdirs();
        BufferedImage sheet = new BufferedImage(1110,940,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x0a1122)); g.fillRect(0,0,1110,940);
        label(g,"BIGMONCRAFT     /     EFEITOS",38,47,24,0xeff7ff);
        label(g,"ESTUDO DE MOVIMENTO     •     01",760,44,15,0x8caac7);
        var entries = new StringJoiner(",\n");
        for (Effect e : Effect.values()) {
            BufferedImage icon = new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
            String[] rows = shape(e).split("/");
            for(int j=0;j<rows.length;j++) for(int k=0;k<rows[j].length();k++) {
                int color = switch(rows[j].charAt(k)) {
                    case '1' -> e.base;
                    case '2' -> e.tip;
                    case '3' -> 0xffffff;
                    default -> -1;
                };
                if(color != -1) icon.setRGB(k+3,j+3,color|0xff000000);
            }
            ImageIO.write(icon,"png",new File(dir,e.id+".png"));
            entries.add("    {\"id\":\""+e.id+"\",\"slot\":\""+e.slot.key()+"\",\"name\":\""+e.title+
                "\",\"icon\":\"bigminecraftaddons:"+e.texture()+"\"}");
            int x = 33+350*(e.ordinal()%3), y = 76+211*e.slot.ordinal();
            g.setColor(new Color(0x15213a)); g.fillRoundRect(x,y,338,199,22,22);
            label(g,new String[]{"AURA","RASTRO","CHEGADA","CAPTURA"}[e.slot.ordinal()],x+20,y+30,13,e.tip);
            label(g,e.title,x+20,y+56,20,0xf0f7ff);
            g.drawImage(icon,x+252,y-1,80,80,null);
            g.setColor(new Color(0x233454));
            g.drawOval(x+71,y+138,196,33);
            g.fillOval(x+148,y+148,42,12);
            boolean trail = e.slot == Effect.Slot.TRAIL;
            for(int i=0;i<8;i++) {
                var m=e.pose(i,e.slot.ordinal()<2 ? .12+i*.105 : .53);
                int px=x+169+(int)(trail ? 95-i*27 : m.x()*146);
                int py=y+153+(int)(m.z()*34-m.y()*56+(trail ? i*4-14 : 0));
                int size=(int)(m.size()*240);
                g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1,m.alpha()*1.4f)));
                g.drawImage(icon,px-size/2,py-size/2,size,size,null);
            }
            g.setComposite(AlphaComposite.SrcOver);
        }
        g.dispose();
        ImageIO.write(sheet,"png",new File("docs/effects.png"));
        Files.writeString(Path.of("docs/effects.json"),"""
            {
              "category":"effects", "currency":"gems", "permanent":true,
              "salesEnabled":false, "price":null,
              "items":[
            """+entries+"\n  ]\n}\n");
    }
}
