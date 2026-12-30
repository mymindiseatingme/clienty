package dev.ectl;

import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

public enum Module {
    KillAura(0), TriggerBot(0), AutoTotem(0), AutoGap(0), CrystalAura(0),
    Sprint(1), Flight(1), AutoRespawn(1), FPSBoost(1),
    PurpleSky(2), PlayerESP(2), NightVision(2), InfoHUD(2), TargetHUD(2);

    public final int category;
    public boolean on;
    Module(int category) { this.category = category; on = category == 2; }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("ectl.txt"); }

    public static void save() {
        StringBuilder s = new StringBuilder();
        for (Module m : values()) s.append(m.name()).append('=').append(m.on).append('\n');
        try { Files.writeString(file(), s); } catch (Exception ignored) {}
    }

    public static void load() {
        try {
            for (String line : Files.readAllLines(file()))
                for (Module m : values())
                    if (line.startsWith(m.name() + "=")) m.on = line.endsWith("true");
        } catch (Exception ignored) {}
    }
}
