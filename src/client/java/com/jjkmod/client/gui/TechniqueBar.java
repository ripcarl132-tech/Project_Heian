package com.jjkmod.client.gui;

import com.jjkmod.JJKMod;
import com.jjkmod.client.ClientState;
import com.jjkmod.combat.Stats;
import com.jjkmod.data.PlayerData;
import com.jjkmod.ritual.Ritual;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Barra lateral izquierda: cuatro técnicas y la energía maldita. */
public final class TechniqueBar {
    private static final ResourceLocation DISMANTLE = JJKMod.id("textures/gui/ability/desmantelar.png");
    private static final float[] before = new float[4];
    private static final long[] usedAt = new long[4];
    private static final long[] readyAt = new long[4];
    private static float shownEnergy;
    private static float slide;

    private TechniqueBar() {
    }

    public static void render(GuiGraphics g, KeyMapping[] keys) {
        Minecraft mc = Minecraft.getInstance();
        PlayerData data = ClientState.data;
        Ritual ritual = data == null ? null : Ritual.byId(data.ritual());
        if (ritual == null || mc.options.hideGui) {
            slide = 0;
            return;
        }
        long now = Util.getMillis();
        slide += (1 - slide) * 0.08f;
        int accent = ritual == Ritual.SANTUARIO ? 0xFFD9202F
                : ritual == Ritual.INFINITO ? 0xFF2FA8FF : 0xFF4B55D6;
        int x = (int) (-40 + 46 * slide);
        int top = g.guiHeight() / 2 - 56;

        for (int slot = 0; slot < 4; slot++) {
            int y = top + slot * 28;
            int index = slot < data.slots().size() ? data.slots().get(slot) : -1;
            float left = ClientState.cooldown(index);
            if (left > before[slot] + 0.5f) {
                usedAt[slot] = now;
            } else if (left == 0 && before[slot] > 0) {
                readyAt[slot] = now;
            }
            before[slot] = left;

            g.fill(x, y, x + 24, y + 24, 0xD008080B);
            if (index >= 0 && index < ritual.abilities().size()) {
                Ritual.Ability ability = ritual.abilities().get(index);
                if (ritual == Ritual.SANTUARIO && index == 0) {
                    g.blit(DISMANTLE, x + 1, y + 1, 22, 22, 0f, 0f, 64, 64, 64, 64);
                } else {
                    g.drawCenteredString(mc.font, ability.name().substring(0, 1), x + 12, y + 8, accent);
                }
                if (left > 0) {
                    int shade = (int) Math.ceil(22 * Math.min(1, left / ability.cooldown()));
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    g.fill(x + 1, y + 23 - shade, x + 23, y + 23, 0xB0000000);
                    g.drawCenteredString(mc.font, String.valueOf((int) Math.ceil(left)), x + 12, y + 8, 0xFFFFFFFF);
                    g.pose().popPose();
                }
                if (now - usedAt[slot] < 250) {
                    int grow = (int) ((now - usedAt[slot]) / 50);
                    g.renderOutline(x - grow, y - grow, 24 + grow * 2, 24 + grow * 2, 0xFFFFFFFF);
                } else if (now - readyAt[slot] < 500) {
                    g.renderOutline(x - 2, y - 2, 28, 28, 0xFFFFFFFF);
                }
            }
            g.renderOutline(x, y, 24, 24, left > 0 ? 0xFF55555C : accent);
            g.drawString(mc.font, keys[slot].getTranslatedKeyMessage(), x + 27, y + 14, 0xFFFFFFFF);
        }

        float max = Stats.maxEnergy(data);
        shownEnergy += (data.energy() - shownEnergy) * 0.08f;
        int height = 108;
        int filled = (int) (height * Math.max(0, Math.min(1, shownEnergy / max)));
        g.fill(x - 4, top, x - 1, top + height, 0xC0101014);
        g.fill(x - 4, top + height - filled, x - 1, top + height, accent);
        g.drawString(mc.font, (int) data.energy() + " EM", x, top + height + 6, accent);
    }
}
