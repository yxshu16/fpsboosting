package yash.fpsboost;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.function.Consumer;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class FpsBoost implements ClientModInitializer {
    private final Path backup = FabricLoader.getInstance().getConfigDir().resolve("fpsboost-backup.properties");

    public static boolean noParticles, noSky, noDecor, freeze;
    private final Path cuts = FabricLoader.getInstance().getConfigDir().resolve("fpsboost-cuts.properties");
    public static boolean mace;
    private final Path maceFlag = FabricLoader.getInstance().getConfigDir().resolve("fpsboost-mace.flag");

    @Override
    public void onInitializeClient() {
        loadCuts();
        mace = Files.exists(maceFlag);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
            literal("fps").executes(c -> help(c.getSource()))
            .then(literal("help").executes(c -> help(c.getSource())))
            .then(literal("status").executes(c -> status(c.getSource())))
            .then(cut("noparticles", v -> noParticles = v))
            .then(cut("nosky", v -> noSky = v))
            .then(cut("nodecor", v -> noDecor = v))
            .then(cut("freeze", v -> freeze = v))
            .then(literal("mace")
                .then(literal("on").executes(c -> setMace(c.getSource(), true)))
                .then(literal("off").executes(c -> setMace(c.getSource(), false))))
            .then(literal("max")
                .then(literal("on").executes(c -> max(c.getSource())))
                .then(literal("off").executes(c -> run(c.getSource(), false))))
            .then(literal("potato")
                .then(literal("on").executes(c -> run(c.getSource(), true)))
                .then(literal("off").executes(c -> run(c.getSource(), false))))));
    }

    private int run(FabricClientCommandSource source, boolean on) {
        Options o = source.getClient().options;
        try {
            if (on) {
                if (!Files.exists(backup)) save(o);
                o.renderDistance().set(Math.min(o.renderDistance().get(), 10));
                o.cloudStatus().set(CloudStatus.OFF);
                o.particles().set(ParticleStatus.MINIMAL);
                o.entityShadows().set(false);
                o.ambientOcclusion().set(false);
                o.bobView().set(false);
                o.fovEffectScale().set(0.0);
                o.screenEffectScale().set(0.0);
                o.glintStrength().set(0.0);
                o.biomeBlendRadius().set(0);
            } else {
                if (!Files.exists(backup)) {
                    source.sendFeedback(Component.literal("Potato mode is already off"));
                    return 1;
                }
                restore(o);
                Files.delete(backup);
            }
            noParticles = noSky = noDecor = freeze = on;
            saveCuts();
            o.save();
            source.sendFeedback(Component.literal("Potato mode " + (on ? "on" : "off")));
        } catch (IOException | RuntimeException e) {
            source.sendError(Component.literal("FPS Boost failed: " + e.getMessage()));
        }
        return 1;
    }

    // Potato mode plus very short distances. "/fps max off" restores the saved settings.
    private int max(FabricClientCommandSource source) {
        run(source, true);
        Options o = source.getClient().options;
        o.renderDistance().set(4);
        o.simulationDistance().set(5);
        o.save();
        source.sendFeedback(Component.literal("Max FPS on: far players may not be visible"));
        return 1;
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> cut(String name, Consumer<Boolean> set) {
        return literal(name)
            .then(literal("on").executes(c -> apply(c.getSource(), name, set, true)))
            .then(literal("off").executes(c -> apply(c.getSource(), name, set, false)));
    }

    private int apply(FabricClientCommandSource source, String name, Consumer<Boolean> set, boolean on) {
        set.accept(on);
        try {
            saveCuts();
            source.sendFeedback(Component.literal(name + (on ? " on" : " off")));
        } catch (IOException e) {
            source.sendError(Component.literal("Could not save: " + e.getMessage()));
        }
        return 1;
    }

    private void saveCuts() throws IOException {
        Properties p = new Properties();
        p.setProperty("noparticles", String.valueOf(noParticles));
        p.setProperty("nosky", String.valueOf(noSky));
        p.setProperty("nodecor", String.valueOf(noDecor));
        p.setProperty("freeze", String.valueOf(freeze));
        try (Writer w = Files.newBufferedWriter(cuts)) { p.store(w, "FPS Boost cuts"); }
    }

    private void loadCuts() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(cuts)) { p.load(r); }
        catch (IOException e) { return; }
        noParticles = Boolean.parseBoolean(p.getProperty("noparticles"));
        noSky = Boolean.parseBoolean(p.getProperty("nosky"));
        noDecor = Boolean.parseBoolean(p.getProperty("nodecor"));
        freeze = Boolean.parseBoolean(p.getProperty("freeze"));
    }

    private int help(FabricClientCommandSource source) {
        source.sendFeedback(Component.literal(
            "/fps potato|max|mace|noparticles|nosky|nodecor|freeze on|off, /fps status"));
        return 1;
    }

    private int status(FabricClientCommandSource source) {
        source.sendFeedback(Component.literal("FPS " + source.getClient().getFps()
            + " | particles cut " + noParticles + " | sky cut " + noSky
            + " | decor cut " + noDecor + " | frozen " + freeze + " | mace " + mace));
        return 1;
    }

    private int setMace(FabricClientCommandSource source, boolean on) {
        mace = on;
        try {
            if (on) Files.writeString(maceFlag, "on");
            else Files.deleteIfExists(maceFlag);
            source.sendFeedback(Component.literal("Mace mode " + (on ? "on" : "off")));
        } catch (IOException e) {
            source.sendError(Component.literal("Could not save: " + e.getMessage()));
        }
        return 1;
    }

    private void save(Options o) throws IOException {
        Properties p = new Properties();
        p.setProperty("render", String.valueOf(o.renderDistance().get()));
        p.setProperty("clouds", o.cloudStatus().get().name());
        p.setProperty("particles", o.particles().get().name());
        p.setProperty("shadows", String.valueOf(o.entityShadows().get()));
        p.setProperty("ao", String.valueOf(o.ambientOcclusion().get()));
        p.setProperty("bob", String.valueOf(o.bobView().get()));
        p.setProperty("fov", String.valueOf(o.fovEffectScale().get()));
        p.setProperty("screen", String.valueOf(o.screenEffectScale().get()));
        p.setProperty("glint", String.valueOf(o.glintStrength().get()));
        p.setProperty("blend", String.valueOf(o.biomeBlendRadius().get()));
        p.setProperty("sim", String.valueOf(o.simulationDistance().get()));
        try (Writer w = Files.newBufferedWriter(backup)) { p.store(w, "Settings before potato mode"); }
    }

    private void restore(Options o) throws IOException {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(backup)) { p.load(r); }
        o.renderDistance().set(Integer.parseInt(p.getProperty("render")));
        o.simulationDistance().set(Integer.parseInt(
            p.getProperty("sim", String.valueOf(o.simulationDistance().get()))));
        o.cloudStatus().set(CloudStatus.valueOf(p.getProperty("clouds")));
        o.particles().set(ParticleStatus.valueOf(p.getProperty("particles")));
        o.entityShadows().set(Boolean.parseBoolean(p.getProperty("shadows")));
        o.ambientOcclusion().set(Boolean.parseBoolean(p.getProperty("ao")));
        o.bobView().set(Boolean.parseBoolean(p.getProperty("bob")));
        o.fovEffectScale().set(Double.parseDouble(p.getProperty("fov")));
        o.screenEffectScale().set(Double.parseDouble(p.getProperty("screen")));
        o.glintStrength().set(Double.parseDouble(p.getProperty("glint")));
        o.biomeBlendRadius().set(Integer.parseInt(p.getProperty("blend")));
    }
}
