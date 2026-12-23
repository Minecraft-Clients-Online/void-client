package com.voidclient.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class VoidClientClient implements ClientModInitializer {
    public static KeyMapping key;
    public static boolean fb = false, fps = true, ping = true, zoom = false, sprint = false, armor = true, sat = true, reach = true, offhand = true;
    private static int fov = 70, ticks = 0;
    private static boolean zooming = false;
    private static final EquipmentSlot[] SLOTS = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
    private static final String[] DRUM_FULL = { "..XXXX...", ".X....X..", "X......X.", "X......X.", "X.....X..", ".X...XX..", "..XXX..X.", ".......XX", "........X" };
    private static final String[] DRUM_HALF = { ".....X...", "......X..", ".......X.", ".......X.", "......X..", ".....XX..", ".......X.", ".......XX", "........X" };

    @Override
    public void onInitializeClient() {
        var cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("void-client", "main"));
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.void-client.clickgui", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, cat));

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            while (key.consumeClick()) if (c.gui.screen() == null) c.gui.setScreen(new VoidGui(null));
            if (c.player != null) {
                if (fb && !c.player.hasEffect(MobEffects.NIGHT_VISION)) c.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
                else if (!fb && c.player.hasEffect(MobEffects.NIGHT_VISION)) {
                    var e = c.player.getEffect(MobEffects.NIGHT_VISION);
                    if (e != null && e.isInfiniteDuration()) c.player.removeEffect(MobEffects.NIGHT_VISION);
                }
                if (c.options != null) {
                    if (sprint && c.options.keyUp.isDown() && !c.player.isShiftKeyDown()) {
                        if (++ticks >= 7) c.options.keySprint.setDown(true);
                    } else if (ticks > 0) { ticks = 0; c.options.keySprint.setDown(false); }
                }
            }
            if (c.options != null) {
                if (zoom && !zooming) { fov = c.options.fov().get(); c.options.fov().set(25); c.options.smoothCamera = true; zooming = true; }
                else if (!zoom && zooming) { c.options.fov().set(fov); c.options.smoothCamera = false; zooming = false; }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((d, r) -> d.register(ClientCommands.literal("void").executes(ctx -> {
            var c = ctx.getSource().getClient();
            c.execute(() -> c.gui.setScreen(new VoidGui(c.gui.screen())));
            return Command.SINGLE_SUCCESS;
        })));

        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("void-client", "hud"), (g, t) -> {
            var c = Minecraft.getInstance();
            if (c.player == null) return;
            int y = 40;
            if (fps || ping) {
                int p = 0;
                if (ping && c.getConnection() != null) {
                    PlayerInfo i = c.getConnection().getPlayerInfo(c.player.getUUID());
                    if (i != null) p = i.getLatency();
                }
                String txt = (fps && ping) ? c.getFps() + " FPS | " + p + " ms" : fps ? c.getFps() + " FPS" : p + " ms";
                g.fill(3, y, 10 + c.font.width(txt), y + 12, 0x9014141E);
                g.fill(3, y, 5, y + 12, 0xFF7B3FE4);
                g.text(c.font, txt, 7, y + 2, 0xFFFFFFFF, true);
                y += 15;
            }
            if (armor) {
                for (var s : SLOTS) {
                    ItemStack st = c.player.getItemBySlot(s);
                    if (st.isEmpty()) continue;
                    int max = st.getMaxDamage(), rem = max - st.getDamageValue();
                    String d = max > 0 ? String.valueOf(rem) : "";
                    int col = (max > 0 && rem < max * 0.2f) ? 0xFFFF5555 : (max > 0 && rem < max * 0.5f) ? 0xFFFFFF55 : 0xFFFFFFFF;
                    g.fill(3, y, 25 + (d.isEmpty() ? 0 : c.font.width(d) + 4), y + 18, 0x9014141E);
                    g.fill(3, y, 5, y + 18, 0xFF7B3FE4);
                    g.item(st, 6, y + 1);
                    if (!d.isEmpty()) g.text(c.font, d, 24, y + 5, col, true);
                    y += 19;
                }
            }
        });

        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("void-client", "offhand"), (g, t) -> {
            var c = Minecraft.getInstance();
            if (!offhand || c.player == null) return;
            ItemStack st = c.player.getOffhandItem();
            int x = c.getWindow().getGuiScaledWidth() / 2 - 142;
            int y = c.getWindow().getGuiScaledHeight() - 21;
            int accent = st.isEmpty() ? 0xFFFF5555 : 0xFF7B3FE4;
            g.fill(x, y, x + 22, y + 20, 0x9014141E);
            g.fill(x, y, x + 2, y + 20, accent);
            if (!st.isEmpty()) {
                g.item(st, x + 4, y + 2);
                if (st.getCount() > 1) {
                    String cnt = String.valueOf(st.getCount());
                    g.text(c.font, cnt, x + 20 - c.font.width(cnt), y + 11, 0xFFFFFFFF, true);
                }
            } else {
                g.text(c.font, "-", x + 9, y + 6, 0xFFFF5555, true);
            }
        });

        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("void-client", "reach"), (g, t) -> {
            var c = Minecraft.getInstance();
            if (!reach || c.player == null || c.level == null) return;
            if (c.hitResult != null && c.hitResult.getType() == HitResult.Type.ENTITY) {
                var target = ((EntityHitResult) c.hitResult).getEntity();
                if (target instanceof LivingEntity living && living.isAlive()) {
                    double minReach = 0.0;
                    double maxReach = c.player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);

                    var attackRange = c.player.getMainHandItem().get(DataComponents.ATTACK_RANGE);
                    if (attackRange != null) {
                        minReach = attackRange.minReach();
                        maxReach = attackRange.maxReach();
                    }

                    double distSq = c.player.getEyePosition().distanceToSqr(c.hitResult.getLocation());
                    if (distSq >= minReach * minReach && distSq <= maxReach * maxReach) {
                        int cx = c.getWindow().getGuiScaledWidth() / 2;
                        int cy = c.getWindow().getGuiScaledHeight() / 2;
                        int r = 8;
                        int light = c.level.getMaxLocalRawBrightness(c.player.blockPosition());
                        int col = (light >= 8) ? 0xFF7B3FE4 : 0xFFFF5555;
                        g.fill(cx - r, cy - r, cx + r, cy - r + 1, col);
                        g.fill(cx - r, cy + r - 1, cx + r, cy + r, col);
                        g.fill(cx - r, cy - r, cx - r + 1, cy + r, col);
                        g.fill(cx + r - 1, cy - r, cx + r, cy + r, col);
                    }
                }
            }
        });

        HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, Identifier.fromNamespaceAndPath("void-client", "sat"), (g, t) -> {
            var c = Minecraft.getInstance();
            if (!sat || c.player == null || c.gameMode == null || !c.gameMode.canHurtPlayer()) return;
            int r = c.getWindow().getGuiScaledWidth() / 2 + 91, top = c.getWindow().getGuiScaledHeight() - 39;
            float s = c.player.getFoodData().getSaturationLevel();
            for (int i = 0; i < 10; i++) {
                float pts = s - i * 2f;
                if (pts <= 0f) break;
                int x = r - i * 8 - 9;
                String[] shape = pts >= 1.5f ? DRUM_FULL : DRUM_HALF;
                for (int py = 0; py < 9; py++)
                    for (int px = 0; px < 9; px++)
                        if (shape[py].charAt(px) == 'X') g.fill(x + px, top + py, x + px + 1, top + py + 1, 0xFFFFD700);
            }
        });
    }
    public static class VoidGui extends Screen {
        private final Screen p;
        public VoidGui(Screen p) { super(Component.literal("Void Client")); this.p = p; }

        @Override
        protected void init() {
            int x = (width - 240) / 2 + 12, y = (height - 218) / 2;
            addRenderableWidget(Button.builder(lbl("Fullbright", fb), b -> { fb = !fb; b.setMessage(lbl("Fullbright", fb)); }).bounds(x, y + 30, 105, 20).build());
            addRenderableWidget(Button.builder(lbl("Auto-Sprint", sprint), b -> { sprint = !sprint; b.setMessage(lbl("Auto-Sprint", sprint)); }).bounds(x + 111, y + 30, 105, 20).build());
            addRenderableWidget(Button.builder(lbl("FPS HUD", fps), b -> { fps = !fps; b.setMessage(lbl("FPS HUD", fps)); }).bounds(x, y + 54, 105, 20).build());
            addRenderableWidget(Button.builder(lbl("Ping HUD", ping), b -> { ping = !ping; b.setMessage(lbl("Ping HUD", ping)); }).bounds(x + 111, y + 54, 105, 20).build());
            addRenderableWidget(Button.builder(lbl("AppleSkin", sat), b -> { sat = !sat; b.setMessage(lbl("AppleSkin", sat)); }).bounds(x, y + 78, 105, 20).build());
            addRenderableWidget(Button.builder(lbl("Armor HUD", armor), b -> { armor = !armor; b.setMessage(lbl("Armor HUD", armor)); }).bounds(x + 111, y + 78, 105, 20).build());
            addRenderableWidget(Button.builder(lbl("Zoom", zoom), b -> { zoom = !zoom; b.setMessage(lbl("Zoom", zoom)); }).bounds(x, y + 102, 105, 20).build());
            addRenderableWidget(Button.builder(lbl("Reach HUD", reach), b -> { reach = !reach; b.setMessage(lbl("Reach HUD", reach)); }).bounds(x + 111, y + 102, 105, 20).build());
            addRenderableWidget(Button.builder(lbl("Offhand HUD", offhand), b -> { offhand = !offhand; b.setMessage(lbl("Offhand HUD", offhand)); }).bounds(x, y + 126, 105, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Disable All"), b -> { fb = fps = ping = sat = armor = zoom = sprint = reach = offhand = false; clearWidgets(); init(); }).bounds(x + 111, y + 126, 105, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Close Menu"), b -> onClose()).bounds(x, y + 162, 216, 20).build());
        }

        private Component lbl(String n, boolean on) { return Component.literal(n + ": " + (on ? "§aON" : "§cOFF")); }

        @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0x88000000);
            int x = (width - 240) / 2, y = (height - 218) / 2;
            g.fill(x, y, x + 240, y + 218, 0xE614141E);
            g.fill(x, y, x + 240, y + 24, 0xFF5B2C8E);
            g.centeredText(font, "VOID CLIENT 26.3", width / 2, y + 8, 0xFFFFFFFF);
            super.extractRenderState(g, mx, my, pt);
        }

        @Override public void onClose() { if (minecraft != null) minecraft.gui.setScreen(p); }
        @Override public boolean isPauseScreen() { return false; }
    }
}
