package com.example.pixhack;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

public class PixHackScreen extends Screen {
    private TextFieldWidget playerField;
    private TextFieldWidget xField;
    private TextFieldWidget yField;
    private TextFieldWidget zField;
    private int selectedPlayerIndex = 0;

    public PixHackScreen() {
        super(Text.literal("PIX HACK v1.1"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 110;
        int w = 196;

        // 1. Fly & Anti-Fly Bypass
        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Survival-Fly: " + (PixHackClient.flyEnabled ? "§aAN" : "§cAUS")),
            btn -> {
                PixHackClient.toggleFly();
                btn.setMessage(Text.literal("Survival-Fly: " + (PixHackClient.flyEnabled ? "§aAN" : "§cAUS")));
            }
        ).dimensions(cx - w / 2, top, 96, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Anti-Fly: " + (PixHackClient.paperBypassEnabled ? "§aAN" : "§cAUS")),
            btn -> {
                PixHackClient.paperBypassEnabled = !PixHackClient.paperBypassEnabled;
                btn.setMessage(Text.literal("Anti-Fly: " + (PixHackClient.paperBypassEnabled ? "§aAN" : "§cAUS")));
            }
        ).dimensions(cx + 2, top, 96, 20).build());

        // 2. Godmode & NoFall
        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Godmode: " + (PixHackClient.godModeEnabled ? "§6AN" : "§cAUS")),
            btn -> {
                PixHackClient.toggleGodMode();
                btn.setMessage(Text.literal("Godmode: " + (PixHackClient.godModeEnabled ? "§6AN" : "§cAUS")));
            }
        ).dimensions(cx - w / 2, top + 24, 96, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("NoFall: " + (PixHackClient.noFallEnabled ? "§aAN" : "§cAUS")),
            btn -> {
                PixHackClient.noFallEnabled = !PixHackClient.noFallEnabled;
                btn.setMessage(Text.literal("NoFall: " + (PixHackClient.noFallEnabled ? "§aAN" : "§cAUS")));
            }
        ).dimensions(cx + 2, top + 24, 96, 20).build());

        // 3. Creative & Blick-TP
        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("§bCreative / Survival"),
            btn -> {
                PixHackClient.toggleCreative();
                this.close();
            }
        ).dimensions(cx - w / 2, top + 48, 96, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("§dBlick-TP"),
            btn -> {
                PixHackClient.teleportToLook();
                this.close();
            }
        ).dimensions(cx + 2, top + 48, 96, 20).build());

        // 4. Spieler-TP Bereich
        int pRow = top + 84;
        List<String> nearby = PixHackClient.getNearbyPlayerNames();
        this.playerField = new TextFieldWidget(this.textRenderer, cx - w / 2, pRow, 126, 20, Text.literal("Spielername"));
        if (!nearby.isEmpty()) {
            this.playerField.setText(nearby.get(0));
        }
        this.addDrawableChild(this.playerField);

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("§eNaechster"),
            btn -> {
                List<String> players = PixHackClient.getNearbyPlayerNames();
                if (!players.isEmpty()) {
                    selectedPlayerIndex = (selectedPlayerIndex + 1) % players.size();
                    this.playerField.setText(players.get(selectedPlayerIndex));
                }
            }
        ).dimensions(cx + 32, pRow, 66, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("§aZu Spieler teleportieren"),
            btn -> {
                PixHackClient.teleportToPlayer(this.playerField.getText());
                this.close();
            }
        ).dimensions(cx - w / 2, pRow + 24, w, 20).build());

        // 5. Koordinaten-TP Bereich
        int cRow = top + 144;
        int px = this.client != null && this.client.player != null ? (int) this.client.player.getX() : 0;
        int py = this.client != null && this.client.player != null ? (int) this.client.player.getY() : 80;
        int pz = this.client != null && this.client.player != null ? (int) this.client.player.getZ() : 0;

        this.xField = new TextFieldWidget(this.textRenderer, cx - w / 2, cRow, 62, 20, Text.literal("X"));
        this.xField.setText(String.valueOf(px));
        this.addDrawableChild(this.xField);

        this.yField = new TextFieldWidget(this.textRenderer, cx - 31, cRow, 62, 20, Text.literal("Y"));
        this.yField.setText(String.valueOf(py));
        this.addDrawableChild(this.yField);

        this.zField = new TextFieldWidget(this.textRenderer, cx + 36, cRow, 62, 20, Text.literal("Z"));
        this.zField.setText(String.valueOf(pz));
        this.addDrawableChild(this.zField);

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("§aZu Koordinaten TP"),
            btn -> {
                try {
                    double tx = Double.parseDouble(this.xField.getText().trim());
                    double ty = Double.parseDouble(this.yField.getText().trim());
                    double tz = Double.parseDouble(this.zField.getText().trim());
                    PixHackClient.teleportToCoords(tx, ty, tz);
                    this.close();
                } catch (NumberFormatException ignored) {
                }
            }
        ).dimensions(cx - w / 2, cRow + 24, w, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x88000000);
        int cx = this.width / 2;
        int top = this.height / 2 - 130;

        context.fill(cx - 114, top, cx + 114, top + 242, 0xDD12081F);
        context.drawStrokedRectangle(cx - 114, top, 228, 242, 0xFFB84DFF);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int top = this.height / 2 - 130;

        context.drawCenteredTextWithShadow(this.textRenderer, "§5§lPIX §d§lHACK §7v1.1 (1.21.11)", cx, top + 8, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, "§7Spieler-TP (Name eintippen):", cx, top + 93, 0xFFAAAAAA);
        context.drawCenteredTextWithShadow(this.textRenderer, "§7Koordinaten-TP (X / Y / Z):", cx, top + 153, 0xFFAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
