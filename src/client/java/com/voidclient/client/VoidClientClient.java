package com.voidclient.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class VoidClientClient implements ClientModInitializer {
    public static KeyMapping openGuiKey;

    @Override
    public void onInitializeClient() {
        // 1. Register keybind category and key mapping (Default: Right Shift)
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("void-client", "main")
        );

        openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.void-client.clickgui",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_RSHIFT,
                category
        ));

        // 2. Open menu when keybind is pressed
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new VoidClickGuiScreen(null));
                }
            }
        });

        // 3. Register /void command
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("void").executes(context -> {
                Minecraft client = context.getSource().getClient();
                client.execute(() -> client.gui.setScreen(new VoidClickGuiScreen(client.gui.screen())));
                return Command.SINGLE_SUCCESS;
            }));
        });
    }

    // Touch-Friendly Menu Screen (Minecraft 26.3 rendering API)
    public static class VoidClickGuiScreen extends Screen {
        private final Screen parent;

        public VoidClickGuiScreen(Screen parent) {
            super(Component.literal("Void Client"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            int panelWidth = 220;
            int panelHeight = 180;
            int startX = (this.width - panelWidth) / 2;
            int startY = (this.height - panelHeight) / 2;

            this.addRenderableWidget(Button.builder(Component.literal("Close Menu"), button -> {
                this.onClose();
            }).bounds(startX + 20, startY + panelHeight - 32, panelWidth - 40, 20).build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            // Dim background
            graphics.fill(0, 0, this.width, this.height, 0x88000000);

            int panelWidth = 220;
            int panelHeight = 180;
            int startX = (this.width - panelWidth) / 2;
            int startY = (this.height - panelHeight) / 2;

            // Main dark panel + purple header bar
            graphics.fill(startX, startY, startX + panelWidth, startY + panelHeight, 0xE614141E);
            graphics.fill(startX, startY, startX + panelWidth, startY + 24, 0xFF5B2C8E);

            // Title & status text
            graphics.centeredText(this.font, "VOID CLIENT 26.3", this.width / 2, startY + 8, 0xFFFFFFFF);
            graphics.centeredText(this.font, "No modules added yet", this.width / 2, startY + 65, 0xFFAAAAAA);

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
