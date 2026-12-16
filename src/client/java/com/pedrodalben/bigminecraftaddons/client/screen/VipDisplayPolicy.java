package com.pedrodalben.bigminecraftaddons.client.screen;

import java.net.URI;
import java.util.Set;

final class VipDisplayPolicy {
    private VipDisplayPolicy() {}

    // Echo the opaque button value. Its meaning and lifetime belong to the server.
    static String reply(String button, String sealed) {
        return sealed.isEmpty() ? button : button + ":" + sealed;
    }

    static int zoomPixels(int width, int height) {
        return Math.max(1, (Math.min(width, height) - 32) / 128) * 128;
    }

    static URI checkedUrl(String value) {
        var url=URI.create(value);
        if (!"https".equals(url.getScheme()) || url.getRawUserInfo()!=null || url.getPort()!=-1 || url.getFragment()!=null)
            throw new IllegalArgumentException();
        if ("bigbangcraft.com.br".equals(url.getHost()) && url.getQuery()==null &&
                Set.of("/termos-de-uso","/politica-de-privacidade","/politica-de-reembolso","/politica-de-chargeback","/documentos-legais","/minecraft_profiles").contains(url.getRawPath())) return url;
        if ("www.mercadopago.com.br".equals(url.getHost()) && "/checkout/v1/redirect".equals(url.getRawPath())
                && url.getRawQuery()!=null && url.getRawQuery().matches("pref_id=[A-Za-z0-9_-]{1,256}")) return url;
        throw new IllegalArgumentException();
    }
}
