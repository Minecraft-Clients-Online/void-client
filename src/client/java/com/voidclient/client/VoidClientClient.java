    public static class VoidGui extends Screen {
        private final Screen p;
        private static String section = "HUD";
        private static final String[] SECTIONS = { "Combat", "Movement", "Render", "Player", "HUD", "Misc" };

        public VoidGui(Screen p) { super(Component.literal("Void Client")); this.p = p; }

        @Override
        protected void init() {
            int x = (width - 360) / 2, y = (height - 240) / 2;

            // Left sidebar sections
            for (int i = 0; i < SECTIONS.length; i++) {
                String s = SECTIONS[i];
                String label = (s.equals(section) ? "§d> " : "") + s;
                addRenderableWidget(Button.builder(Component.literal(label), b -> {
                    section = s; clearWidgets(); init();
                }).bounds(x + 8, y + 34 + i * 24, 84, 20).build());
            }

            // Right side modules
            int mx = x + 104, my = y + 34;
            switch (section) {
                case "Combat" -> {
                    toggle(mx, my, "Reach HUD", () -> reach, v -> reach = v);
                }
                case "Movement" -> {
                    toggle(mx, my, "Auto-Sprint", () -> sprint, v -> sprint = v);
                }
                case "Render" -> {
                    toggle(mx, my, "Fullbright", () -> fb, v -> fb = v);
                    toggle(mx + 128, my, "Zoom", () -> zoom, v -> zoom = v);
                }
                case "Player" -> {
                    toggle(mx, my, "AppleSkin", () -> sat, v -> sat = v);
                }
                case "HUD" -> {
                    toggle(mx, my, "FPS HUD", () -> fps, v -> fps = v);
                    toggle(mx + 128, my, "Ping HUD", () -> ping, v -> ping = v);
                    toggle(mx, my + 24, "Armor HUD", () -> armor, v -> armor = v);
                    toggle(mx + 128, my + 24, "Offhand HUD", () -> offhand, v -> offhand = v);
                    toggle(mx, my + 48, "Reach HUD", () -> reach, v -> reach = v);
                }
                case "Misc" -> {
                    addRenderableWidget(Button.builder(Component.literal("Disable All"), b -> {
                        fb = fps = ping = sat = armor = zoom = sprint = reach = offhand = false;
                        clearWidgets(); init();
                    }).bounds(mx, my, 120, 20).build());
                }
            }

            addRenderableWidget(Button.builder(Component.literal("Close Menu"), b -> onClose())
                .bounds(x + 104, y + 204, 248, 20).build());
        }

        private void toggle(int x, int y, String name,
                java.util.function.Supplier<Boolean> get,
                java.util.function.Consumer<Boolean> set) {
            addRenderableWidget(Button.builder(lbl(name, get.get()), b -> {
                set.accept(!get.get());
                b.setMessage(lbl(name, get.get()));
            }).bounds(x, y, 120, 20).build());
        }

        private Component lbl(String n, boolean on) {
            return Component.literal(n + ": " + (on ? "§aON" : "§cOFF"));
        }

        @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0x88000000);
            int x = (width - 360) / 2, y = (height - 240) / 2;
            g.fill(x, y, x + 360, y + 240, 0xE614141E);
            g.fill(x, y, x + 360, y + 24, 0xFF5B2C8E);
            g.fill(x + 96, y + 24, x + 97, y + 240, 0xFF5B2C8E);
            g.centeredText(font, "VOID CLIENT 26.3", width / 2, y + 8, 0xFFFFFFFF);
            super.extractRenderState(g, mx, my, pt);
        }

        @Override public void onClose() { if (minecraft != null) minecraft.gui.setScreen(p); }
        @Override public boolean isPauseScreen() { return false; }
    }
