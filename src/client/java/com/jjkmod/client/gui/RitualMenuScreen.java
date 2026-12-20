package com.jjkmod.client.gui;

import com.jjkmod.client.ClientState;
import com.jjkmod.combat.Stats;
import com.jjkmod.data.PlayerData;
import com.jjkmod.jujutsu.JujutsuTechnique;
import com.jjkmod.networking.ActionPayload;
import com.jjkmod.networking.MenuActionPayload;
import com.jjkmod.progression.Grade;
import com.jjkmod.progression.Progression;
import com.jjkmod.ritual.Ritual;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menú del hechicero. El color y el fondo cambian según el ritual. */
public class RitualMenuScreen extends Screen {
    private static final String[] TABS = {"Perfil", "Estadísticas", "Habilidades", "Progreso", "Técnicas de Jujutsu"};
    private static final int WHITE = 0xFFF2F2F2;
    private static final int GREY = 0xFF77777F;

    private PlayerData data;
    private final Ritual ritual;
    private final int accent;
    private int tab;
    private int left, top, w, h;

    public RitualMenuScreen(PlayerData data) {
        super(Component.literal("Menú de hechicero"));
        this.data = data;
        this.ritual = Ritual.byId(data.ritual());
        this.accent = ritual == Ritual.SANTUARIO ? 0xFFD9202F
                : ritual == Ritual.INFINITO ? 0xFF2FA8FF : 0xFF4B55D6;
    }

    @Override
    protected void init() {
        w = Math.min(380, width - 16);
        h = Math.min(200, height - 16);
        left = (width - w) / 2;
        top = (height - h) / 2;
        int tabWidth = (w - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            addRenderableWidget(new Tab(i, left + 8 + i * tabWidth, top + 40, tabWidth - 2));
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xB0000000);
        g.fill(left, top, left + w, top + h, 0xF508080B);
        g.enableScissor(left, top, left + w, top + h);
        if (ritual == Ritual.SANTUARIO) {
            for (int cut = 0; cut < 3; cut++) {
                for (int y = 0; y < h; y++) {
                    int x = left + w - 30 - cut * 34 - y / 2;
                    g.fill(x, top + y, x + 2, top + y + 1, 0x55D9202F);
                }
            }
        } else if (ritual == Ritual.INFINITO) {
            for (int r = 8; r < 120; r += r / 4 + 3) {
                g.renderOutline(left + w - 60 - r, top + h / 2 - r, r * 2, r * 2, 0x502FA8FF);
            }
        } else {
            for (int x = 0; x < w; x += 6) {
                int rise = 12 + (x * 37 % 41);
                g.fillGradient(left + x, top + h - rise, left + x + 5, top + h, 0x004B55D6, 0x884B55D6);
            }
        }
        g.disableScissor();
        g.renderOutline(left, top, w, h, accent);
        g.fill(left, top, left + 5, top + 36, accent);
        g.fill(left + 5, top + 35, left + w * 2 / 3, top + 36, accent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        if (ClientState.data != null) {
            data = ClientState.data;
        }
        String kanji = ritual == Ritual.SANTUARIO ? "斬" : ritual == Ritual.INFINITO ? "無" : "影";
        big(g, kanji, left + w - 36, top + 6, 3f, accent);
        big(g, ritual == null ? "Sin ritual" : ritual.displayName(), left + 14, top + 11, 1.8f, WHITE);

        int x = left + 14;
        int y = top + 68;
        switch (tab) {
            case 0 -> {
                lines(g, x, y, "Nombre: " + minecraft.player.getName().getString(),
                        "Grado: " + data.grade().displayName(),
                        "Nivel: " + data.level() + " / " + Progression.maxLevel(data.grade()),
                        "Puntos por repartir: " + data.availablePoints());
                xpBar(g, x, y + 76);
            }
            case 1 -> renderStats(g, x, y, mouseX, mouseY);
            case 2 -> renderAbilities(g, x, y);
            case 3 -> renderProgress(g, x, y);
            default -> renderJujutsu(g, x, y, mouseX, mouseY);
        }
    }

    // ---------- Estadísticas ----------

    private int statRowY(int row) {
        return top + 82 + row * 15;
    }

    private boolean inPlus(double mx, double my, int row) {
        int bx = left + w - 36;
        return mx >= bx && mx < bx + 16 && my >= statRowY(row) - 2 && my < statRowY(row) + 11;
    }

    private void renderStats(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int available = data.availablePoints();
        g.drawString(font, "Puntos por repartir: " + available + (available > 0 ? "  (Shift: de 5 en 5)" : "  (5 por cada nivel que subas)"), x, y, available > 0 ? accent : GREY);
        String[] values = {
                (int) (20 + Stats.extraHealth(data)) + " PV",
                (int) data.energy() + " / " + (int) Stats.maxEnergy(data),
                "+" + String.format("%.1f", Stats.physicalBonus(data)),
                "x" + String.format("%.2f", Stats.techniqueMultiplier(data)),
                "+" + String.format("%.1f", Stats.extraDefense(data))};
        for (int i = 0; i < Stats.COUNT; i++) {
            int ry = statRowY(i);
            int spent = data.points().get(i);
            g.drawString(font, Stats.NAMES[i], x, ry, WHITE);
            g.drawString(font, values[i], x + 128, ry, WHITE);
            g.drawString(font, "(" + spent + " pts)", x + 200, ry, GREY);
            int bx = left + w - 36;
            boolean hover = inPlus(mouseX, mouseY, i);
            g.fill(bx, ry - 2, bx + 16, ry + 10, available > 0 ? (hover ? accent : 0xFF1B1B22) : 0xFF101014);
            g.renderOutline(bx, ry - 2, 16, 12, available > 0 ? accent : GREY);
            g.drawCenteredString(font, "+", bx + 8, ry, available > 0 ? WHITE : GREY);
        }
        int by = top + h - 22;
        g.fill(left + 14, by, left + 114, by + 14, 0xFF1B1B22);
        g.renderOutline(left + 14, by, 100, 14, GREY);
        g.drawCenteredString(font, "Reiniciar puntos", left + 64, by + 3, GREY);
        g.drawString(font, "Maldiciones: " + data.cursesDefeated() + "  Misiones: " + data.missionsCompleted(),
                left + 124, by + 3, GREY);
    }

    // ---------- Habilidades ----------

    private void renderAbilities(GuiGraphics g, int x, int y) {
        if (ritual == null) {
            return;
        }
        for (Ritual.Ability ability : ritual.abilities()) {
            boolean open = data.grade().ordinal() >= ability.grade().ordinal();
            g.fill(x - 4, y, x - 2, y + 20, open ? accent : GREY);
            g.drawString(font, ability.name(), x + 2, y + 1, open ? WHITE : GREY);
            int slot = data.slots().indexOf(ritual.abilities().indexOf(ability));
            String state = !open ? ability.grade().displayName() : slot >= 0 ? "Ranura " + (slot + 1) : "Clic para equipar";
            g.drawString(font, state, left + w - 14 - font.width(state), y + 1, open ? accent : GREY);
            g.drawString(font, ability.cost() + " EM · " + ability.cooldown() + " s", x + 2, y + 11, GREY);
            y += Math.min(30, (h - 72) / 4);
        }
    }

    // ---------- Progreso ----------

    private void renderProgress(GuiGraphics g, int x, int y) {
        Progression.Requirement req = Progression.requirementFor(data.grade());
        if (req == null) {
            lines(g, x, y, "Grado actual: " + data.grade().displayName(), "Alcanzaste el grado máximo.");
            return;
        }
        Grade next = Grade.values()[data.grade().ordinal() + 1];
        g.drawString(font, data.grade().displayName() + "  >  " + next.displayName(), x, y, WHITE);
        need(g, x, y + 16, "Nivel " + req.minLevel(), data.level(), req.minLevel());
        need(g, x, y + 30, "Derrotas", data.cursesDefeated(), req.kills());
        if (req.trialId() != null) {
            need(g, x, y + 44, req.trialName(), Progression.trialProgress(data), req.trialCount());
        }
        xpBar(g, x, y + 64);
        boolean ready = Progression.canPromote(data);
        int bx = left + w - 110;
        int by = top + h - 30;
        g.fill(bx, by, bx + 96, by + 18, ready ? accent : 0xFF1B1B22);
        g.drawCenteredString(font, "Ascender", bx + 48, by + 5, ready ? WHITE : GREY);
    }

    // ---------- Técnicas de jujutsu ----------

    private int jujutsuRowY(int row) {
        return top + 68 + row * 36;
    }

    private boolean inLearn(double mx, double my, int row) {
        int bx = left + w - 90;
        return mx >= bx && mx < bx + 76 && my >= jujutsuRowY(row) && my < jujutsuRowY(row) + 14;
    }

    private void renderJujutsu(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        JujutsuTechnique[] all = JujutsuTechnique.values();
        for (int i = 0; i < all.length; i++) {
            JujutsuTechnique t = all[i];
            int ry = jujutsuRowY(i);
            boolean learned = data.unlockedAbilities().contains(t.key());
            boolean can = data.grade().ordinal() >= t.minGrade().ordinal();
            g.fill(x - 4, ry, x - 2, ry + 28, learned ? accent : GREY);
            g.drawString(font, t.displayName(), x + 2, ry + 1, learned || can ? WHITE : GREY);
            g.drawString(font, t.cost() + " EM · " + t.cooldown() + " s · tecla H (configurable)", x + 2, ry + 11, GREY);
            g.drawString(font, t.description(), x + 2, ry + 21, GREY);
            int bx = left + w - 90;
            if (learned) {
                g.drawString(font, "Aprendida", left + w - 14 - font.width("Aprendida"), ry + 3, accent);
            } else if (can) {
                g.fill(bx, ry, bx + 76, ry + 14, inLearn(mouseX, mouseY, i) ? accent : 0xFF1B1B22);
                g.renderOutline(bx, ry, 76, 14, accent);
                g.drawCenteredString(font, "Aprender", bx + 38, ry + 3, WHITE);
            } else {
                String need = "Requiere " + t.minGrade().displayName();
                g.drawString(font, need, left + w - 14 - font.width(need), ry + 3, GREY);
            }
        }
    }

    // ---------- utilidades ----------

    private void need(GuiGraphics g, int x, int y, String label, int have, int want) {
        boolean met = have >= want;
        g.drawString(font, (met ? "+ " : "- ") + label + ": " + Math.min(have, want) + " / " + want,
                x, y, met ? accent : WHITE);
    }

    private void xpBar(GuiGraphics g, int x, int y) {
        int needed = Progression.xpForNext(data.level());
        int width = w - 28;
        g.fill(x, y, x + width, y + 7, 0xFF15151A);
        g.fill(x, y, x + (int) (width * Math.min(1f, data.xp() / (float) needed)), y + 7, accent);
        g.renderOutline(x, y, width, 7, GREY);
        boolean capped = data.level() >= Progression.maxLevel(data.grade());
        g.drawString(font, "XP " + data.xp() + " / " + needed + (capped ? "  (nivel máximo del grado)" : ""),
                x, y + 10, GREY);
    }

    private void lines(GuiGraphics g, int x, int y, String... text) {
        for (String line : text) {
            g.drawString(font, line, x, y, WHITE);
            y += 18;
        }
    }

    private void big(GuiGraphics g, String text, int x, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color);
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button != 0) {
            return false;
        }
        if (tab == 1) {
            for (int i = 0; i < Stats.COUNT; i++) {
                if (inPlus(mouseX, mouseY, i)) {
                    int times = hasShiftDown() ? 5 : 1;
                    for (int k = 0; k < times; k++) {
                        ClientPlayNetworking.send(new MenuActionPayload(ActionPayload.ALLOCATE, i));
                    }
                    return true;
                }
            }
            if (mouseX >= left + 14 && mouseX < left + 114 && mouseY >= top + h - 22 && mouseY < top + h - 8) {
                ClientPlayNetworking.send(new MenuActionPayload(ActionPayload.RESET_POINTS, 0));
                return true;
            }
        } else if (tab == 3 && Progression.canPromote(data)
                && mouseX >= left + w - 110 && mouseX < left + w - 14
                && mouseY >= top + h - 30 && mouseY < top + h - 12) {
            ClientPlayNetworking.send(new ActionPayload(ActionPayload.PROMOTE, 0));
            return true;
        } else if (tab == 2 && ritual != null) {
            int step = Math.min(30, (h - 72) / 4);
            int row = (int) Math.floor((mouseY - top - 68) / step);
            if (row >= 0 && row < 4 && mouseX >= left + 8 && mouseX < left + w - 8) {
                ClientPlayNetworking.send(new ActionPayload(ActionPayload.EQUIP, row));
                return true;
            }
        } else if (tab == 4) {
            JujutsuTechnique[] all = JujutsuTechnique.values();
            for (int i = 0; i < all.length; i++) {
                if (inLearn(mouseX, mouseY, i) && !data.unlockedAbilities().contains(all[i].key())
                        && data.grade().ordinal() >= all[i].minGrade().ordinal()) {
                    ClientPlayNetworking.send(new MenuActionPayload(ActionPayload.LEARN, i));
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private class Tab extends AbstractButton {
        private final int index;

        Tab(int index, int x, int y, int width) {
            super(x, y, width, 18, Component.literal(TABS[index]));
            this.index = index;
        }

        @Override
        public void onPress() {
            tab = index;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
            boolean selected = tab == index;
            g.fill(getX(), getY(), getX() + width, getY() + height, selected ? 0xFF1B1B22 : 0xCC101014);
            if (selected) {
                g.fill(getX(), getY() + height - 2, getX() + width, getY() + height, accent);
            }
            if (isHoveredOrFocused()) {
                g.renderOutline(getX(), getY(), width, height, WHITE);
            }
            String label = TABS[index];
            float scale = Math.min(1f, (width - 4) / (float) font.width(label));
            g.pose().pushPose();
            g.pose().translate(getX() + width / 2f, getY() + 9 - 4 * scale, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, label, -font.width(label) / 2, 0, selected ? WHITE : GREY);
            g.pose().popPose();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
