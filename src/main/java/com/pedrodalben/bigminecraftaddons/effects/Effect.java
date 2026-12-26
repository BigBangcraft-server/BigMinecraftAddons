package com.pedrodalben.bigminecraftaddons.effects;

import java.util.Locale;

public enum Effect {
    ORVALHO(Slot.AURA, "Orvalho lunar", 0x42cded, 0x9782ff),
    BROTO(Slot.AURA, "Broto de jade", 0x45db91, 0xdafa62),
    BRASA(Slot.AURA, "Brasa solar", 0xff6645, 0xffdc65),
    RAIO(Slot.TRAIL, "Passo elétrico", 0xffc82c, 0xfff49f),
    NEVE(Slot.TRAIL, "Renda de gelo", 0x76baff, 0xbaffff),
    PETALA(Slot.TRAIL, "Pétalas ao vento", 0xff76a8, 0xffc1bf),
    PORTAL(Slot.ARRIVAL, "Portal astral", 0xa05afb, 0x66f8fc),
    MARE(Slot.ARRIVAL, "Maré azul", 0x308cff, 0x4fffcf),
    CRISTAL(Slot.ARRIVAL, "Geodo âmbar", 0xff9a38, 0xffeda4),
    ESTRELA(Slot.CAPTURE, "Estrela guia", 0xffbb36, 0xfff2b2),
    CORACAO(Slot.CAPTURE, "Laço de afeto", 0xeb427d, 0xffb6dc),
    INSIGNIA(Slot.CAPTURE, "Selo BigMon", 0x30cccf, 0xffce56);

    public enum Slot {
        AURA, TRAIL, ARRIVAL, CAPTURE;
        public String key() { return "effects_" + name().toLowerCase(Locale.ROOT); }
    }

    public final Slot slot;
    public final String title;
    public final int base, tip;
    public final String id;

    Effect(Slot slot, String title, int base, int tip) {
        this.slot = slot;
        this.title = title;
        this.base = base;
        this.tip = tip;
        id = "effects_" + name().toLowerCase(Locale.ROOT);
    }

    public String texture() { return "textures/effects/" + id + ".png"; }
    public static Effect lookup(String id) {
        for (Effect e : ALL) if (e.id.equals(id)) return e;
        return null;
    }
    private static final Effect[] ALL = values();

    /** Phase runs from zero to one over the lifetime of a single mote. */
    public record Mote(double x, double y, double z, float size, float alpha) {}
    public Mote pose(int i, double phase) {
        double a = i * 2.39996, r = .44, y = .14;
        float size = .145f;
        switch (this) {
            case ORVALHO -> { a += phase * 2; y += .34 + .15 * Math.sin(a * 2); }
            case BROTO -> { a -= phase; r += .12 * phase; y += .65 * phase; }
            case BRASA -> { r -= .12 * phase; y += .8 * phase * phase; }
            case RAIO -> { a = (i % 2) * Math.PI; r = .13; y += .06 * phase; }
            case NEVE -> { r = .14; y += .20 * (1 - phase); }
            case PETALA -> { r = .09 + .24 * phase; a += phase; y += .19 * Math.sin(phase * Math.PI); }
            case PORTAL -> { a += phase * 2; r = .75 - .37 * phase; y += .94 * phase; }
            case MARE -> { r = .24 + .68 * phase; y += .18 * Math.sin(phase * Math.PI); }
            case CRISTAL -> { y += (i % 3 + 1) * .27 * Math.sin(phase * Math.PI); size = .19f; }
            case ESTRELA -> { r = phase * .75; y += .55 + .45 * phase; }
            case CORACAO -> { a += .3 * Math.sin(phase * 6); y += .26 + .68 * phase + i * .035; }
            case INSIGNIA -> { r = .76 - .38 * phase; y += .64 - .4 * phase; size = .2f; }
        }
        return new Mote(Math.cos(a) * r, y, Math.sin(a) * r, size,
                (float)(.69 * Math.sin(Math.PI * phase)));
    }
}
