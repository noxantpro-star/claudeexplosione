package com.noxantgames.catastrophes.client;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Réglages client : config/cataclysm/config.properties (créé au premier lancement). */
final class Config {
    static float quality = 1f;       // low 0.4 / medium 0.7 / high 1.0 : nombre de sprites
    static double shake = 1.0;       // multiplicateur de secousse de caméra (0 = aucune)
    static boolean flashes = true, letterbox = true, bloom = true;

    private Config() {}

    static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("cataclysm"); }
    static Path texDir() { return dir().resolve("textures"); }

    static void load() {
        try {
            Files.createDirectories(texDir());
            Path f = dir().resolve("config.properties");
            if (!Files.exists(f)) {
                Files.writeString(f, "# Cataclysm client settings\n"
                    + "# quality: low | medium | high  (lower = fewer sprites = more FPS)\n"
                    + "quality=high\n"
                    + "# camera shake multiplier (0 = off, 1 = default, 2 = strong)\n"
                    + "shake=1.0\n"
                    + "# white flashes, cinematic black bars, bloom glow (true/false)\n"
                    + "flashes=true\n"
                    + "letterbox=true\n"
                    + "bloom=true\n"
                    + "# Custom textures: put PNG files in config/cataclysm/textures/ (same names as in textures/_generated/)\n");
            }
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(f)) { p.load(in); }
            String q = p.getProperty("quality", "high").trim().toLowerCase();
            quality = q.equals("low") ? 0.4f : q.equals("medium") ? 0.7f : 1f;
            shake = Double.parseDouble(p.getProperty("shake", "1.0").trim());
            flashes = Boolean.parseBoolean(p.getProperty("flashes", "true").trim());
            letterbox = Boolean.parseBoolean(p.getProperty("letterbox", "true").trim());
            bloom = Boolean.parseBoolean(p.getProperty("bloom", "true").trim());
        } catch (Exception ignored) { }
    }
}
