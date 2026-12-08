package com.kmusic.client;

import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class KeyBinds {
    private KeyBinds() {}

    private static final String CAT = "key.categories.kmusic";
    public static final KeyMapping OPEN = new KeyMapping("key.kmusic.open", GLFW.GLFW_KEY_M, CAT);
    public static final KeyMapping PREV = new KeyMapping("key.kmusic.prev", GLFW.GLFW_KEY_LEFT, CAT);
    public static final KeyMapping PLAY_PAUSE = new KeyMapping("key.kmusic.playpause", GLFW.GLFW_KEY_UP, CAT);
    public static final KeyMapping NEXT = new KeyMapping("key.kmusic.next", GLFW.GLFW_KEY_RIGHT, CAT);
}
