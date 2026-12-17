package com.pedrodalben.bigminecraftaddons.phone;

/** Client-side guard for delayed server navigation and opening requests. */
public final class PhoneOpenPolicy {
    private PhoneOpenPolicy() {}

    public static boolean accepts(long request, long loadingRequest, String origin,
                                  String currentSession, boolean otherScreen) {
        if (request < 0 || origin == null) return false;
        if (request > 0) return request == loadingRequest;
        if (!origin.isEmpty()) return origin.equals(currentSession);
        return loadingRequest == 0 && currentSession == null && !otherScreen;
    }
}
