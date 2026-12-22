package com.voidclient;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public class VoidClientClient implements ClientModInitializer {
    public static KeyMapping openGuiKey;

    @Override
    public void onInitializeClient() {
        // 1. Rebindable Keybind (Default: Right Shift - changeable in Options > Controls)
        KeyMapping.Category category = KeyMapping.Category.register(
                ResourceLocation.fromNamespaceAndPath("void-client", "main")
        );

        openGuiKey = KeyBindingHelper.registerKeyMapping(new KeyMapping(
                "key.void-client.clickgui",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));

        // 2. Open ClickGUI when keybind is pressed
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new VoidClickGuiScreen());
                }
            }
        });

        // 3. Register /void command (ideal for mobile / MJLauncher)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("void").executes(context -> {
                Minecraft client = context.getSource().getClient();
                client.execute(() -> client.setScreen(new VoidClickGuiScreen()));
                return Command.SINGLE_SUCCESS;
            }));
        });
    }

    // Touch-Friendly ClickGUI Screen
    public static class VoidClickGuiScreen extends Screen {
        public VoidClickGuiScreen() {
            super(Component.literal("Void Client"));
        }

        @Override
        protected void init() {
            int panelWidth = 220;
            int panelHeight = 180;
            int startX = (this.width - panelWidth) / 2;
            int startY = (this.height - panelHeight) / 2;

            // Close button at the bottom of the panel (easy to tap on mobile)
            this.addRenderableWidget(Button.builder(Component.literal("Close Menu"), button -> {
                this.onClose();
            }).bounds(startX + 20, startY + panelHeight - 32, panelWidth - 40, 22).build());
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            // Dim background
            graphics.fill(0, 0, this.width, this.height, 0x88000000);

            int panelWidth = 220;
            int panelHeight = 180;
            int startX = (this.width - panelWidth) / 2;
            int startY = (this.height - panelHeight) / 2;

            // Main dark panel + purple accent border
            graphics.fill(startX, startY, startX + panelWidth, startY + panelHeight, 0xE614141E);
            graphics.fill(startX, startY, startX + panelWidth, startY + 24, 0xFF5B2C8E);

            // Title text
            graphics.drawCenteredString(this.font, "VOID CLIENT 26.3", this.width / 2, startY + 8, 0xFFFFFFFF);
            graphics.drawCenteredString(this.font, "No modules added yet", this.width / 2, startY + 65, 0xFFAAAAAA);

            super.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
