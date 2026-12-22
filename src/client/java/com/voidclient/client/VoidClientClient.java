package com.voidclient.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class VoidClientClient implements ClientModInitializer {
    public static KeyMapping openGuiKey;
    public static boolean fullbright = false, hud = true, zoom = false, autoSprint = false, armorHud = true;
    private static int savedFov = 70, forwardTicks = 0;
    private static boolean wasZooming = false;
    private static final EquipmentSlot[] ARMOR_SLOTS = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    @Override
    public void onInitializeClient() {
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("void-client", "main"));
        openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.void-client.clickgui", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, cat));

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            while (openGuiKey.consumeClick()) if (c.gui.screen() == null) c.gui.setScreen(new VoidClickGuiScreen(null));
            if (c.player != null) {
                if (fullbright && !c.player.hasEffect(MobEffects.NIGHT_VISION)) {
                    c.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
                } else if (!fullbright && c.player.hasEffect(MobEffects.NIGHT_VISION)) {
                    MobEffectInstance e = c.player.getEffect(MobEffects.NIGHT_VISION);
                    if (e != null && e.isInfiniteDuration()) c.player.removeEffect(MobEffects.NIGHT_VISION);
                }
                if (c.options != null) {
                    if (autoSprint && c.options.keyUp.isDown() && !c.player.isShiftKeyDown()) {
                        forwardTicks++;
                        if (forwardTicks >= 7) c.options.keySprint.setDown(true);
                    } else if (forwardTicks > 0) {
                        forwardTicks = 0;
                        c.options.keySprint.setDown(false);
                    }
                }
            }
            if (c.options != null) {
                if (zoom && !wasZooming) { savedFov = c.options.fov().get(); c.options.fov().set(25); c.options.smoothCamera = true; wasZooming = true; }
                else if (!zoom && wasZooming) { c.options.fov().set(savedFov); c.options.smoothCamera = false; wasZooming = false; }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((d, r) -> d.register(ClientCommands.literal("void").executes(ctx -> {
            Minecraft c = ctx.getSource().getClient();
            c.execute(() -> c.gui.setScreen(new VoidClickGuiScreen(c.gui.screen())));
            return Command.SINGLE_SUCCESS;
        })));

        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("void-client", "stats_hud"), (g, t) -> {
            Minecraft c = Minecraft.getInstance();
            if (c.player == null) return;
            if (hud) {
                int ping = 0;
                if (c.getConnection() != null) {
                    PlayerInfo info = c.getConnection().getPlayerInfo(c.player.getUUID());
                    if (info != null) ping = info.getLatency();
                }
                String txt = c.getFps() + " FPS  |  " + ping + " ms";
                g.fill(3, 40, 10 + c.font.width(txt), 52, 0x9014141E);
                g.fill(3, 40, 5, 52, 0xFF7B3FE4);
                g.text(c.font, txt, 7, 42, 0xFFFFFFFF, true);
            }
            if (armorHud) {
                int y = 42, sw = c.getWindow().getGuiScaledWidth();
                for (EquipmentSlot slot : ARMOR_SLOTS) {
                    ItemStack stack = c.player.getItemBySlot(slot);
                    if (stack.isEmpty()) continue;
                    int max = stack.getMaxDamage(), rem = max - stack.getDamageValue();
                    String dTxt = max > 0 ? String.valueOf(rem) : "";
                    int col = (max > 0 && rem < max * 0.2f) ? 0xFFFF5555 : (max > 0 && rem < max * 0.5f) ? 0xFFFFFF55 : 0xFFFFFFFF;
                    int boxW = 20 + (dTxt.isEmpty() ? 0 : c.font.width(dTxt) + 4);
                    int x = sw - boxW - 6;
                    g.fill(x, y, sw - 6, y + 18, 0x9014141E);
                    g.fill(sw - 8, y, sw - 6, y + 18, 0xFF7B3FE4);
                    g.item(stack, x + 2, y + 1);
                    if (!dTxt.isEmpty()) g.text(c.font, dTxt, x + 20, y + 5, col, true);
                    y += 20;
                }
            }
        });
    }

    public static class VoidClickGuiScreen extends Screen {
        private final Screen parent;
        public VoidClickGuiScreen(Screen parent) { super(Component.literal("Void Client")); this.parent = parent; }

        @Override
        protected void init() {
            int x = (this.width - 220) / 2 + 20, y = (this.height - 212) / 2;
            this.addRenderableWidget(Button.builder(lbl("Fullbright", fullbright), b -> { fullbright = !fullbright; b.setMessage(lbl("Fullbright", fullbright)); }).bounds(x, y + 34, 180, 20).build());
            this.addRenderableWidget(Button.builder(lbl("FPS & Ping HUD", hud), b -> { hud = !hud; b.setMessage(lbl("FPS & Ping HUD", hud)); }).bounds(x, y + 60, 180, 20).build());
            this.addRenderableWidget(Button.builder(lbl("Zoom", zoom), b -> { zoom = !zoom; b.setMessage(lbl("Zoom", zoom)); }).bounds(x, y + 86, 180, 20).build());
            this.addRenderableWidget(Button.builder(lbl("Auto-Sprint", autoSprint), b -> { autoSprint = !autoSprint; b.setMessage(lbl("Auto-Sprint", autoSprint)); }).bounds(x, y + 112, 180, 20).build());
            this.addRenderableWidget(Button.builder(lbl("Armor HUD", armorHud), b -> { armorHud = !armorHud; b.setMessage(lbl("Armor HUD", armorHud)); }).bounds(x, y + 138, 180, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("Close Menu"), b -> this.onClose()).bounds(x, y + 184, 180, 20).build());
        }

        private Component lbl(String n, boolean on) { return Component.literal(n + ": " + (on ? "§aON" : "§cOFF")); }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
            g.fill(0, 0, this.width, this.height, 0x88000000);
            int x = (this.width - 220) / 2, y = (this.height - 212) / 2;
            g.fill(x, y, x + 220, y + 212, 0xE614141E);
            g.fill(x, y, x + 220, y + 24, 0xFF5B2C8E);
            g.centeredText(this.font, "VOID CLIENT 26.3", this.width / 2, y + 8, 0xFFFFFFFF);
            super.extractRenderState(g, mx, my, pt);
        }

        @Override
        public void onClose() { if (this.minecraft != null) this.minecraft.gui.setScreen(this.parent); }
        @Override
        public boolean isPauseScreen() { return false; }
    }
}
