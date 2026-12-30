package dev.ectl;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class Ectl implements ClientModInitializer {
    private boolean flew, lit, eating;
    private Player last;
    private String death = "";

    public void onInitializeClient() {
        Module.load();
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.ectl.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) mc.setScreen(new Menu());
            if (mc.player != null && mc.gameMode != null && mc.level != null) tick(mc);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("ectl", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            g.fill(4, 4, 90, 18, 0xB0200038);
            g.text(mc.font, "ECTL Client", 9, 7, 0xFFC77DFF);
            int y = 22;
            for (Module m : Module.values()) if (m.on) {
                g.fill(4, y - 1, 6, y + 9, 0xFF9D4EDD);
                double w = (Math.sin(System.currentTimeMillis() / 400.0 + y / 20.0) + 1) / 2;
                int color = 0xFF000000 | ((int) (150 + 90 * w) << 16) | ((int) (80 + 100 * w) << 8) | 255;
                g.text(mc.font, m.name(), 9, y, color);
                y += 11;
            }
            var p = mc.player;
            if (p == null) return;
            int b = g.guiHeight() - 14;
            if (Module.InfoHUD.on) {
                g.text(mc.font, "XYZ " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()
                    + " | FPS " + mc.getFps(), 5, b, 0xFFE0AAFF);
                if (!death.isEmpty()) g.text(mc.font, "Laatste dood: " + death, 5, b - 11, 0xFFC77DFF);
            }
            if (Module.TargetHUD.on && last != null && last.isAlive() && p.distanceToSqr(last) < 64) {
                int x = g.guiWidth() / 2 + 12, ty = g.guiHeight() / 2 + 12;
                g.fill(x, ty, x + 110, ty + 26, 0xC0200038);
                g.text(mc.font, last.getName().getString(), x + 5, ty + 4, 0xFFFFFFFF);
                int bar = (int) (100 * Math.min(1f, last.getHealth() / last.getMaxHealth()));
                g.fill(x + 5, ty + 17, x + 5 + bar, ty + 21, 0xFF9D4EDD);
            }
        });
    }

    private void tick(Minecraft mc) {
        var p = mc.player;
        if (p.isDeadOrDying()) {
            death = p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
            if (Module.AutoRespawn.on) { p.respawn(); mc.setScreen(null); }
            return;
        }
        if (Module.Sprint.on && p.input.hasForwardImpulse()) p.setSprinting(true);

        if (Module.Flight.on) { p.getAbilities().flying = true; flew = true; }
        else if (flew) { p.getAbilities().flying = p.isCreative() && p.getAbilities().flying; flew = false; }

        if (Module.NightVision.on) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
            lit = true;
        } else if (lit) { p.removeEffect(MobEffects.NIGHT_VISION); lit = false; }

        fps(mc);

        if (mc.screen != null) return;

        if (Module.AutoTotem.on && !p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                && p.containerMenu == p.inventoryMenu) {
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                int slot = i < 9 ? 36 + i : i;
                mc.gameMode.handleContainerInput(p.inventoryMenu.containerId, slot, 40, ContainerInput.SWAP, p);
                break;
            }
        }

        boolean hungry = Module.AutoGap.on && p.getHealth() <= 12;
        if (hungry) for (int i = 0; i < 9; i++) if (p.getInventory().getItem(i).is(Items.GOLDEN_APPLE)) {
            p.getInventory().setSelectedSlot(i);
            mc.options.keyUse.setDown(true);
            eating = true;
            return;
        }
        if (eating) { mc.options.keyUse.setDown(false); eating = false; }

        if (Module.CrystalAura.on && !p.isUsingItem() && p.getHealth() > 10) crystals(mc);

        if (p.getAttackStrengthScale(0.5f) < 1f || p.isUsingItem()) return;
        Entity target = null;
        if (Module.TriggerBot.on && mc.crosshairPickEntity instanceof Player t) target = t;
        if (Module.KillAura.on) {
            double best = 3.0 * 3.0;
            for (Player t : mc.level.players()) {
                double d = p.distanceToSqr(t);
                if (t != p && t.isAlive() && !t.isSpectator() && d <= best && p.hasLineOfSight(t)) {
                    best = d; target = t;
                }
            }
        }
        if (target != null) {
            mc.gameMode.attack(p, target);
            if (target instanceof Player t) last = t;
            p.swing(InteractionHand.MAIN_HAND);
        }
    }

    private Runnable restore;

    private void fps(Minecraft mc) {
        var o = mc.options;
        if (Module.FPSBoost.on && restore == null) {
            var particles = o.particles().get();
            var clouds = o.cloudStatus().get();
            var shadows = o.entityShadows().get();
            var distance = o.renderDistance().get();
            restore = () -> {
                o.particles().set(particles);
                o.cloudStatus().set(clouds);
                o.entityShadows().set(shadows);
                o.renderDistance().set(distance);
            };
            o.particles().set(ParticleStatus.MINIMAL);
            o.cloudStatus().set(CloudStatus.OFF);
            o.entityShadows().set(false);
            o.renderDistance().set(Math.min(distance, 8));
        } else if (!Module.FPSBoost.on && restore != null) {
            restore.run();
            restore = null;
        }
    }

    private void crystals(Minecraft mc) {
        var p = mc.player;
        Player enemy = null;
        for (Player t : mc.level.players())
            if (t != p && t.isAlive() && !t.isSpectator() && p.distanceToSqr(t) < 36
                    && (enemy == null || p.distanceToSqr(t) < p.distanceToSqr(enemy))) enemy = t;
        if (enemy == null) return;
        last = enemy;

        // eerst alle crystals bij de vijand breken
        for (Entity c : mc.level.entitiesForRendering())
            if (c instanceof EndCrystal && c.isAlive() && p.distanceToSqr(c) <= 9 && c.distanceToSqr(enemy) < 36) {
                mc.gameMode.attack(p, c);
                p.swing(InteractionHand.MAIN_HAND);
            }

        int slot = -1;
        for (int i = 0; i < 9; i++) if (p.getInventory().getItem(i).is(Items.END_CRYSTAL)) { slot = i; break; }
        if (slot < 0) return;

        // beste plek: zo dicht mogelijk bij de vijand
        BlockPos best = null;
        double bestDist = 16;
        for (BlockPos pos : BlockPos.betweenClosed(enemy.blockPosition().offset(-3, -2, -3), enemy.blockPosition().offset(3, 1, 3))) {
            var state = mc.level.getBlockState(pos);
            if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK)) continue;
            BlockPos up = pos.above();
            if (!mc.level.isEmptyBlock(up) || !mc.level.getEntities((Entity) null, new AABB(up).expandTowards(0, 1, 0)).isEmpty()) continue;
            double d = enemy.distanceToSqr(Vec3.atCenterOf(up));
            if (d < bestDist && p.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) <= 20) {
                bestDist = d;
                best = pos.immutable();
            }
        }
        if (best == null) return;
        p.getInventory().setSelectedSlot(slot);
        mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(best).add(0, 0.5, 0), Direction.UP, best, false));
        p.swing(InteractionHand.MAIN_HAND);
    }
}
