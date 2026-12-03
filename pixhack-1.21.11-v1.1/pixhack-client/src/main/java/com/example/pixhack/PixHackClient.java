package com.example.pixhack;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class PixHackClient implements ClientModInitializer {
    public static final String MOD_ID = "pixhack";

    public static boolean flyEnabled = false;
    public static boolean paperBypassEnabled = true;
    public static boolean godModeEnabled = false;
    public static boolean noFallEnabled = true;
    private static int flyTicks = 0;

    private static final KeyBinding.Category PIXHACK_CATEGORY =
        KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.playC2S().register(PixHackPayload.ID, PixHackPayload.CODEC);

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pixhack.menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            PIXHACK_CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new PixHackScreen());
                }
            }

            ClientPlayerEntity player = client.player;
            if (player == null || client.world == null) return;

            boolean hasPaperPlugin = ClientPlayNetworking.canSend(PixHackPayload.ID);

            // Survival-Fly + Verbesserter PaperMC Anti-Fly Bypass
            if (flyEnabled) {
                if (hasPaperPlugin || player.isCreative()) {
                    // Mit PaperMC-Plugin: echtes, unsichtbares Server-Fliegen ohne Kick
                    if (!player.getAbilities().allowFlying) {
                        player.getAbilities().allowFlying = true;
                    }
                    player.getAbilities().flying = true;
                    player.getAbilities().setFlySpeed(0.06f);
                } else {
                    // Ohne Plugin: Velocity-Fly statt Abilities-Paket + Anti-Kick Micro-Drop alle 18 Ticks
                    double speed = paperBypassEnabled ? 0.36 : 0.65;
                    double vy = 0.0;
                    if (client.options.jumpKey.isPressed()) vy += speed;
                    if (client.options.sneakKey.isPressed()) vy -= speed;

                    flyTicks++;
                    if (paperBypassEnabled && flyTicks >= 18) {
                        flyTicks = 0;
                        // Kurzer echter Sink-Impuls setzt PaperMCs floatingTickCount auf 0 zurueck
                        vy = -0.045;
                    }

                    float yawRad = (float) Math.toRadians(player.getYaw());
                    double forward = 0.0;
                    double strafe = 0.0;
                    if (client.options.forwardKey.isPressed()) forward += 1.0;
                    if (client.options.backKey.isPressed()) forward -= 1.0;
                    if (client.options.leftKey.isPressed()) strafe += 1.0;
                    if (client.options.rightKey.isPressed()) strafe -= 1.0;

                    double vx = (-Math.sin(yawRad) * forward + Math.cos(yawRad) * strafe) * speed;
                    double vz = (Math.cos(yawRad) * forward + Math.sin(yawRad) * strafe) * speed;
                    player.setVelocity(vx, vy, vz);
                    player.fallDistance = 0.0f;
                }
            } else {
                flyTicks = 0;
            }

            // NoFall & Client-Godmode Schutz
            if ((noFallEnabled || godModeEnabled) && player.fallDistance > 2.0 && !player.isCreative()) {
                player.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, false));
            }
        });

        // Neon-HUD oben links
        HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), (drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;

            boolean linked = ClientPlayNetworking.canSend(PixHackPayload.ID);
            drawContext.drawTextWithShadow(
                client.textRenderer,
                "§5§lPIX§d§lHACK §7v1.1 " + (linked ? "§a[Paper Sync]" : "§7[R-Shift]"),
                8, 8, 0xFFFFFFFF
            );
            int y = 20;
            if (flyEnabled) {
                drawContext.drawTextWithShadow(
                    client.textRenderer,
                    "§a• Fly" + (paperBypassEnabled ? " §7(Anti-Fly Bypass)" : ""),
                    8, y, 0xFFFFFFFF
                );
                y += 10;
            }
            if (godModeEnabled) {
                drawContext.drawTextWithShadow(client.textRenderer, "§6• Godmode", 8, y, 0xFFFFFFFF);
                y += 10;
            }
            if (noFallEnabled) {
                drawContext.drawTextWithShadow(client.textRenderer, "§a• NoFall", 8, y, 0xFFFFFFFF);
            }
        });
    }

    private static boolean sendToPaper(String command) {
        if (ClientPlayNetworking.canSend(PixHackPayload.ID)) {
            ClientPlayNetworking.send(new PixHackPayload(command));
            return true;
        }
        return false;
    }

    public static void toggleFly() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        flyEnabled = !flyEnabled;
        if (flyEnabled) {
            if (sendToPaper("fly_on")) {
                player.getAbilities().allowFlying = true;
                player.getAbilities().flying = true;
                player.sendMessage(Text.literal("§d[PixHack] §aFly AN §7(Paper-Plugin Bypass aktiv)"), true);
            } else {
                player.sendMessage(Text.literal("§d[PixHack] §aVelocity-Fly AN §7(Anti-Kick Bypass aktiv)"), true);
            }
        } else {
            sendToPaper("fly_off");
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().allowFlying = false;
                player.getAbilities().flying = false;
            }
            player.sendMessage(Text.literal("§d[PixHack] §cFly AUS"), true);
        }
    }

    public static void toggleGodMode() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        godModeEnabled = !godModeEnabled;
        if (godModeEnabled) {
            if (sendToPaper("god_on")) {
                player.sendMessage(Text.literal("§d[PixHack] §6Godmode AN §7(Unverwundbar)"), true);
            } else {
                // Fallback ohne Server-Plugin (benoetigt OP)
                player.networkHandler.sendChatCommand("effect give @s minecraft:resistance 999999 255 true");
                player.networkHandler.sendChatCommand("effect give @s minecraft:regeneration 999999 255 true");
                player.sendMessage(Text.literal("§d[PixHack] §6Godmode AN §7(Client/OP-Modus)"), true);
            }
        } else {
            if (sendToPaper("god_off")) {
                player.sendMessage(Text.literal("§d[PixHack] §cGodmode AUS"), true);
            } else {
                player.networkHandler.sendChatCommand("effect clear @s minecraft:resistance");
                player.networkHandler.sendChatCommand("effect clear @s minecraft:regeneration");
                player.sendMessage(Text.literal("§d[PixHack] §cGodmode AUS"), true);
            }
        }
    }

    public static void toggleCreative() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        if (sendToPaper("toggle_creative")) {
            player.sendMessage(Text.literal("§d[PixHack] §bSpielmodus wird umgeschaltet..."), true);
        } else {
            String target = player.isCreative() ? "survival" : "creative";
            player.networkHandler.sendChatCommand("gamemode " + target);
            player.sendMessage(
                Text.literal("§d[PixHack] §e/gamemode " + target + " gesendet §7(ohne Paper-Plugin ist /op noetig)"),
                true
            );
        }
    }

    public static void teleportToPlayer(String playerName) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || playerName == null || playerName.isBlank()) return;

        String cleanName = playerName.trim();
        if (sendToPaper("tp_player:" + cleanName)) {
            player.sendMessage(Text.literal("§d[PixHack] §aTeleportiere zu §f" + cleanName), true);
            return;
        }

        // Fallback ohne Plugin: wenn Spieler nah ist (<= 8 Bloecke), Paket-Step TP; sonst /tp Befehl
        if (client.world != null) {
            for (AbstractClientPlayerEntity target : client.world.getPlayers()) {
                if (target.getName().getString().equalsIgnoreCase(cleanName)) {
                    Vec3d pos = target.getEntityPos();
                    if (player.getEntityPos().distanceTo(pos) <= 8.0) {
                        teleportToCoords(pos.x, pos.y, pos.z);
                        return;
                    }
                }
            }
        }
        player.networkHandler.sendChatCommand("tp @s " + cleanName);
        player.sendMessage(Text.literal("§d[PixHack] §a/tp zu §f" + cleanName + " §agesendet"), true);
    }

    public static List<String> getNearbyPlayerNames() {
        MinecraftClient client = MinecraftClient.getInstance();
        List<String> names = new ArrayList<>();
        if (client.world == null || client.player == null) return names;

        String self = client.player.getName().getString();
        for (AbstractClientPlayerEntity p : client.world.getPlayers()) {
            String name = p.getName().getString();
            if (!name.equals(self) && !names.contains(name)) {
                names.add(name);
            }
        }
        return names;
    }

    public static void teleportToCoords(double x, double y, double z) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        if (sendToPaper("tp_coords:" + x + "," + y + "," + z)) {
            return;
        }

        Vec3d start = player.getEntityPos();
        Vec3d end = new Vec3d(x, y, z);
        double dist = start.distanceTo(end);

        if (dist <= 8.0) {
            int steps = Math.max(3, (int) Math.ceil(dist / 1.2));
            for (int i = 1; i <= steps; i++) {
                double t = (double) i / steps;
                double sx = start.x + (end.x - start.x) * t;
                double sy = start.y + (end.y - start.y) * t;
                double sz = start.z + (end.z - start.z) * t;
                player.networkHandler.sendPacket(
                    new PlayerMoveC2SPacket.PositionAndOnGround(sx, sy, sz, true, false)
                );
            }
            player.setPosition(x, y, z);
            player.sendMessage(Text.literal("§d[PixHack] §aKurzstrecken-TP ausgefuehrt"), true);
        } else {
            player.networkHandler.sendChatCommand(String.format("tp %.1f %.1f %.1f", x, y, z));
        }
    }

    public static void teleportToLook() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        double range = ClientPlayNetworking.canSend(PixHackPayload.ID) ? 80.0 : 8.0;
        HitResult hit = player.raycast(range, 0.0f, false);
        Vec3d pos = hit.getPos();
        teleportToCoords(pos.x, pos.y + 1.0, pos.z);
    }
}
