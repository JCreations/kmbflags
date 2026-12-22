package com.kingmidnightbreeze.flags;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

public final class FlagImageManager {
    public static final List<String> BUILTIN_FLAGS = List.of("default");
    private static final int MAX_DIMENSION = 512;

    private static final Map<String, byte[]> customFlags = new LinkedHashMap<>();

    private FlagImageManager() {}

    public static Path getFlagsDirectory() {
        return FabricLoader.getInstance().getConfigDir().resolve("kmb_flags").resolve("flags");
    }

    public static synchronized boolean saveUploadedFlag(String rawFlagId, byte[] rawPngBytes) {
        String flagId = sanitizeId(rawFlagId);
        if (flagId.isEmpty() || rawPngBytes == null || rawPngBytes.length == 0 || rawPngBytes.length > 512 * 1024) {
            return false;
        }
        try {
            Path dir = getFlagsDirectory();
            Files.createDirectories(dir);
            Path outFile = dir.resolve(flagId + ".png");
            Files.write(outFile, rawPngBytes);
            byte[] normalized = loadAndNormalizeToPng(outFile);
            if (normalized == null) {
                Files.deleteIfExists(outFile);
                return false;
            }
            customFlags.put(flagId, normalized);
            KmbFlagsMod.LOGGER.info("Saved uploaded custom flag '{}' to {}", flagId, outFile);
            return true;
        } catch (IOException e) {
            KmbFlagsMod.LOGGER.error("Failed to save uploaded flag '{}'", flagId, e);
            return false;
        }
    }

    public static synchronized int reloadFromDisk() {
        customFlags.clear();
        Path dir = getFlagsDirectory();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            KmbFlagsMod.LOGGER.error("Failed to create flags directory {}", dir, e);
            return 0;
        }

        try (Stream<Path> stream = Files.list(dir)) {
            List<Path> files = stream
                    .filter(Files::isRegularFile)
                    .sorted()
                    .toList();

            for (Path file : files) {
                String filename = file.getFileName().toString();
                String lower = filename.toLowerCase(Locale.ROOT);
                if (!lower.endsWith(".png") && !lower.endsWith(".jpg") && !lower.endsWith(".jpeg")) {
                    continue;
                }
                int dot = filename.lastIndexOf('.');
                String rawId = dot > 0 ? filename.substring(0, dot) : filename;
                String flagId = sanitizeId(rawId);
                if (flagId.isEmpty()) {
                    continue;
                }
                try {
                    byte[] pngBytes = loadAndNormalizeToPng(file);
                    if (pngBytes != null) {
                        customFlags.put(flagId, pngBytes);
                        KmbFlagsMod.LOGGER.info("Loaded custom flag '{}' from {}", flagId, filename);
                    }
                } catch (Exception e) {
                    KmbFlagsMod.LOGGER.error("Failed to load flag image {}", file, e);
                }
            }
        } catch (IOException e) {
            KmbFlagsMod.LOGGER.error("Failed to scan flags directory {}", dir, e);
        }

        return customFlags.size();
    }

    public static byte[] loadAndNormalizeToPng(Path file) throws IOException {
        BufferedImage src = ImageIO.read(file.toFile());
        if (src == null) {
            KmbFlagsMod.LOGGER.warn("ImageIO could not decode {}", file);
            return null;
        }

        int w = src.getWidth();
        int h = src.getHeight();
        int targetW = w;
        int targetH = h;
        if (w > MAX_DIMENSION || h > MAX_DIMENSION) {
            double scale = (double) MAX_DIMENSION / Math.max(w, h);
            targetW = Math.max(1, (int) Math.round(w * scale));
            targetH = Math.max(1, (int) Math.round(h * scale));
        }

        BufferedImage argb = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = argb.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, targetW, targetH, null);
        g.dispose();

        applyFabricOverlay(argb);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(argb, "PNG", baos);
        return baos.toByteArray();
    }

    /**
     * Applies a soft woven wool/linen fabric texture + subtle hem shading to any flag image
     * so both solid-color flags and custom PNG/JPEG flags blend naturally into Minecraft.
     */
    public static void applyFabricOverlay(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        // Scale weave cell size proportionally so weave stays crisp & soft on both small and large images
        int cell = Math.max(1, Math.min(w, h) / 48);
        int border = Math.max(1, Math.min(w, h) / 40);

        for (int y = 0; y < h; y++) {
            int cy = y / cell;
            for (int x = 0; x < w; x++) {
                int pixel = img.getRGB(x, y);
                int a = (pixel >>> 24) & 0xFF;
                if (a == 0) {
                    continue;
                }
                int r = (pixel >>> 16) & 0xFF;
                int g = (pixel >>> 8) & 0xFF;
                int b = pixel & 0xFF;

                int cx = x / cell;
                // Very soft, subtle linen/wool weave pattern
                float warp = ((cy & 1) == 0) ? 0.010f : -0.010f;
                float weft = ((cx & 1) == 0) ? 0.008f : -0.008f;
                float interlace = (((cx + cy) & 1) == 0) ? 0.008f : -0.008f;

                // Gentle deterministic fiber grain
                int hash = (cx * 374761393 + cy * 668265263) ^ 0x5BF03635;
                hash = (hash ^ (hash >>> 13)) * 1274126177;
                float grain = (((hash >>> 24) & 0xFF) / 255.0f - 0.5f) * 0.024f;

                // Very subtle stitched hem shadow along outer edge
                float hem = (x < border || x >= w - border || y < border || y >= h - border) ? -0.018f : 0.0f;

                float mod = 1.0f + warp + weft + interlace + grain + hem;
                int nr = clampChannel(Math.round(r * mod - (r > 240 ? 2.5f * (1.03f - mod) : 0.0f)));
                int ng = clampChannel(Math.round(g * mod - (g > 240 ? 2.5f * (1.03f - mod) : 0.0f)));
                int nb = clampChannel(Math.round(b * mod - (b > 240 ? 2.5f * (1.03f - mod) : 0.0f)));

                img.setRGB(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
            }
        }
    }

    private static int clampChannel(int v) {
        return Math.max(0, Math.min(255, v));
    }

    public static String sanitizeId(String raw) {
        return raw.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_\\-]", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
    }

    public static synchronized Map<String, byte[]> getCustomFlagsSnapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(customFlags));
    }

    public static synchronized List<String> getAllFlagIds() {
        List<String> all = new ArrayList<>(BUILTIN_FLAGS);
        for (String id : customFlags.keySet()) {
            if (!all.contains(id)) {
                all.add(id);
            }
        }
        return all;
    }

    public static synchronized String getNextFlagId(String current) {
        List<String> all = getAllFlagIds();
        if (all.isEmpty()) {
            return FlagBlockEntity.DEFAULT_FLAG_ID;
        }
        int idx = all.indexOf(current);
        return all.get((idx + 1) % all.size());
    }

    public static void syncToPlayer(ServerPlayer player) {
        FlagSyncPayload payload = new FlagSyncPayload(getCustomFlagsSnapshot());
        ServerPlayNetworking.send(player, payload);
    }

    public static void syncToAll(MinecraftServer server) {
        FlagSyncPayload payload = new FlagSyncPayload(getCustomFlagsSnapshot());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
