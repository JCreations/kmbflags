package com.kingmidnightbreeze.flags.client;

import com.kingmidnightbreeze.flags.FlagImageManager;
import com.kingmidnightbreeze.flags.KmbFlagsMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientFlagTextures {
    private static final Identifier DEFAULT_TEX = KmbFlagsMod.id("textures/flags/default.png");
    private static final Map<String, Identifier> dynamicTextures = new ConcurrentHashMap<>();

    private ClientFlagTextures() {}

    public static java.util.List<String> getLoadedFlagIds() {
        java.util.List<String> list = new java.util.ArrayList<>();
        list.add("default");
        for (String id : dynamicTextures.keySet()) {
            if (!list.contains(id)) {
                list.add(id);
            }
        }
        return list;
    }

    public static Identifier resolveTexture(String flagId) {
        if (flagId == null || flagId.isEmpty()) {
            return DEFAULT_TEX;
        }
        Identifier dynamic = dynamicTextures.get(flagId);
        if (dynamic != null) {
            return dynamic;
        }
        return DEFAULT_TEX;
    }

    public static void loadLocalFlagsOnClient() {
        Map<String, byte[]> local = FlagImageManager.getCustomFlagsSnapshot();
        if (!local.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) {
                mc.execute(() -> applyTexturesOnRenderThread(local));
            }
        }
    }

    public static void applySyncedFlags(Map<String, byte[]> flags) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            mc.execute(() -> applyTexturesOnRenderThread(flags));
        }
    }

    private static void applyTexturesOnRenderThread(Map<String, byte[]> flags) {
        TextureManager tm = Minecraft.getInstance().getTextureManager();

        // Release previously registered dynamic textures
        for (Identifier oldId : dynamicTextures.values()) {
            try {
                tm.release(oldId);
            } catch (Exception ignored) {
            }
        }
        dynamicTextures.clear();

        for (Map.Entry<String, byte[]> entry : flags.entrySet()) {
            String flagId = entry.getKey();
            byte[] pngBytes = entry.getValue();
            if (pngBytes == null || pngBytes.length == 0) {
                continue;
            }
            try (NativeImage img = NativeImage.read(pngBytes)) {
                Identifier texId = KmbFlagsMod.id("dynamic/flag_" + flagId);
                TextureResources resources = TextureResources.from2dImage(texId::toString, img);
                tm.registerProvider(texId, new ExternalTextureProvider(resources));
                dynamicTextures.put(flagId, texId);
                KmbFlagsMod.LOGGER.info("Registered client GPU texture for flag '{}'", flagId);
            } catch (IOException e) {
                KmbFlagsMod.LOGGER.error("Failed to decode synced flag texture '{}'", flagId, e);
            }
        }
    }
}
