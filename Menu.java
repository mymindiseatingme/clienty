package dev.ectl;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class Menu extends Screen {
    private static final int W = 100, H = 18;
    private static final String[] NAMES = {"PVP", "PLAYER", "VISUALS"};
    public Menu() { super(Component.literal("ECTL Client")); }

    private int colX(int c) { return width / 2 - 155 + c * 105; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fillGradient(0, 0, width, height, 0x903C096C, 0xC010002B);
        g.centeredText(font, "ECTL CLIENT", width / 2, 20, 0xFFE0AAFF);
        for (int c = 0; c < 3; c++) {
            int x = colX(c), y = 36;
            g.fillGradient(x, y, x + W, y + H, 0xFF9D4EDD, 0xFF5A189A);
            g.centeredText(font, NAMES[c], x + W / 2, y + 5, 0xFFFFFFFF);
            for (Module m : Module.values()) {
                if (m.category != c) continue;
                y += H;
                boolean hover = mx >= x && mx < x + W && my >= y && my < y + H;
                g.fill(x, y, x + W, y + H, m.on ? 0xE07B2CBF : hover ? 0xE03C096C : 0xE0180030);
                g.text(font, m.name(), x + 7, y + 5, m.on ? 0xFFFFFFFF : 0xFFBFA8D8);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        for (int c = 0; c < 3; c++) {
            int y = 36;
            for (Module m : Module.values()) {
                if (m.category != c) continue;
                y += H;
                if (e.button() == 0 && e.x() >= colX(c) && e.x() < colX(c) + W && e.y() >= y && e.y() < y + H) {
                    m.on = !m.on;
                    Module.save();
                    return true;
                }
            }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
