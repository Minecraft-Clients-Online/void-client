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

public class VoidClientClient implements ClientModInitializer {
    public static KeyMapping openGuiKey;

    // Module states (toggled in the Void Client menu)
    public static boolean fullbrightEnabled = false;
    public static boolean hudEnabled = true;
    public static boolean zoomEnabled = false;

    // Saved vanilla settings to restore cleanly
    private static double savedGamma = 1.0;
    private static int savedFov = 70;
    private static boolean wasZooming = false;

    @Override
    public void onInitializeClient() {
        // 1. Menu keybind (Default: Right Shift)
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("void-client", "main")
        );

        openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.void-client.clickgui",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_RSHIFT,
                category
        ));

        // 2. Client tick handler: Menu keybind, Fullbright, and Zoom
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new VoidClickGuiScreen(null));
                }
            }

            if (client.options == null) return;

            // Fullbright logic
            if (fullbrightEnabled) {
                if (client.options.gamma().get() < 15.0) {
                    savedGamma = client.options.gamma().get();
                    client.options.gamma().set(16.0);
                }
            } else if (client.options.gamma().get() > 1.0 && savedGamma <= 1.0) {
                client.options.gamma().set(savedGamma);
            }

            // Zoom logic (controlled strictly by the menu toggle)
            if (zoomEnabled && !wasZooming) {
                savedFov = client.options.fov().get();
                client.options.fov().set(25);
                client.options.smoothCamera = true;
                wasZooming = true;
            } else if (!zoomEnabled && wasZooming) {
                client.options.fov().set(savedFov);
                client.options.smoothCamera = false;
                wasZooming = false;
            }
        });

        // 3. Register /void command for mobile chat access
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("void").executes(context -> {
                Minecraft client = context.getSource().getClient();
                client.execute(() -> client.gui.setScreen(new VoidClickGuiScreen(client.gui.screen())));
                return Command.SINGLE_SUCCESS;
            }));
        });

        // 4. Register FPS & Ping HUD overlay (automatically hides with F1)
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath("void-client", "stats_hud"),
                (graphics, deltaTracker) -> {
                    if (!hudEnabled) return;
                    Minecraft client = Minecraft.getInstance();
                    if (client.player == null) return;

                    int fps = client.getFps();
                    int ping = 0;
                    if (client.getConnection() != null) {
                        PlayerInfo info = client.getConnection().getPlayerInfo(client.player.getUUID());
                        if (info != null) {
                            ping = info.getLatency();
                        }
                    }

                    String hudText = fps + " FPS  |  " + ping + " ms";
                    int textWidth = client.font.width(hudText);
                    int x = 6;
                    int y = 42;

                    // Semi-transparent dark pill background + purple left accent bar
                    graphics.fill(x - 3, y - 2, x + textWidth + 4, y + 10, 0x9014141E);
                    graphics.fill(x - 3, y - 2, x - 1, y + 10, 0xFF7B3FE4);
                    graphics.text(client.font, hudText, x + 1, y, 0xFFFFFFFF, true);
                }
        );
    }

    public static void toggleFullbright(Minecraft client) {
        fullbrightEnabled = !fullbrightEnabled;
        if (client != null && client.options != null) {
            if (fullbrightEnabled) {
                savedGamma = client.options.gamma().get();
                client.options.gamma().set(16.0);
            } else {
                client.options.gamma().set(savedGamma);
            }
        }
    }

    // Touch-Friendly ClickGUI Screen
    public static class VoidClickGuiScreen extends Screen {
        private final Screen parent;

        public VoidClickGuiScreen(Screen parent) {
            super(Component.literal("Void Client"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            int panelWidth = 220;
            int panelHeight = 160;
            int startX = (this.width - panelWidth) / 2;
            int startY = (this.height - panelHeight) / 2;
            int btnWidth = panelWidth - 40;
            int btnX = startX + 20;

            // Button 1: Fullbright Toggle
            this.addRenderableWidget(Button.builder(getFullbrightLabel(), button -> {
                toggleFullbright(this.minecraft);
                button.setMessage(getFullbrightLabel());
            }).bounds(btnX, startY + 34, btnWidth, 20).build());

            // Button 2: FPS & Ping HUD Toggle
            this.addRenderableWidget(Button.builder(getHudLabel(), button -> {
                hudEnabled = !hudEnabled;
                button.setMessage(getHudLabel());
            }).bounds(btnX, startY + 60, btnWidth, 20).build());

            // Button 3: Zoom Toggle
            this.addRenderableWidget(Button.builder(getZoomLabel(), button -> {
                zoomEnabled = !zoomEnabled;
                button.setMessage(getZoomLabel());
            }).bounds(btnX, startY + 86, btnWidth, 20).build());

            // Close Menu Button
            this.addRenderableWidget(Button.builder(Component.literal("Close Menu"), button -> {
                this.onClose();
            }).bounds(btnX, startY + panelHeight - 28, btnWidth, 20).build());
        }

        private Component getFullbrightLabel() {
            return Component.literal("Fullbright: " + (fullbrightEnabled ? "§aON" : "§cOFF"));
        }

        private Component getHudLabel() {
            return Component.literal("FPS & Ping HUD: " + (hudEnabled ? "§aON" : "§cOFF"));
        }

        private Component getZoomLabel() {
            return Component.literal("Zoom: " + (zoomEnabled ? "§aON" : "§cOFF"));
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, this.width, this.height, 0x88000000);

            int panelWidth = 220;
            int panelHeight = 160;
            int startX = (this.width - panelWidth) / 2;
            int startY = (this.height - panelHeight) / 2;

            // Dark panel + purple header bar
            graphics.fill(startX, startY, startX + panelWidth, startY + panelHeight, 0xE614141E);
            graphics.fill(startX, startY, startX + panelWidth, startY + 24, 0xFF5B2C8E);

            // Title
            graphics.centeredText(this.font, "VOID CLIENT 26.3", this.width / 2, startY + 8, 0xFFFFFFFF);

            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public void onClose() {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(this.parent);
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
