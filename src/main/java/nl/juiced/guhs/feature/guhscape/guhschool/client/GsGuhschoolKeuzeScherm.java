package nl.juiced.guhs.feature.guhscape.guhschool.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschoolPayloads;

/**
 * The first arrival on the Guhschool-eiland: a wooden board "Welkom op de Guhschool!" with two choices, "Rondleiding volgen" (stay,
 * Juf Wijsvinger says hello) and "Overslaan" (straight to Knabbelstede). Closing it with Escape = staying.
 */
public class GsGuhschoolKeuzeScherm extends Screen {
    private static final int W = 280, H = 140;
    private static final int RAND = 0xFF6B4A2B, HOUT = 0xFFA77B4F, HOUT_DONKER = 0xFF8A6238, ROZE = 0xFFE58FB5, INKT = 0xFF3A2614;
    private boolean gekozen;

    public GsGuhschoolKeuzeScherm() {
        super(Component.translatable("gui.guhs.guhscape.guhschool.keuze.titel"));
    }

    @Override
    protected void init() {
        int left = (width - W) / 2, top = (height - H) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.guhs.guhscape.guhschool.keuze.rondleiding"), b -> kies(false))
                .bounds(left + 16, top + H - 32, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.guhs.guhscape.guhschool.keuze.overslaan"), b -> kies(true))
                .bounds(left + W - 136, top + H - 32, 120, 20).build());
    }

    private void kies(boolean overslaan) {
        gekozen = true;
        ClientPacketDistributor.sendToServer(new GsGuhschoolPayloads.Kies(overslaan));
        onClose();
    }

    @Override
    public void onClose() {
        if (!gekozen) {
            gekozen = true;
            ClientPacketDistributor.sendToServer(new GsGuhschoolPayloads.Kies(false));
        }
        super.onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int left = (width - W) / 2, top = (height - H) / 2;
        // a wooden sign with two guh ears
        g.fill(left + 24, top - 12, left + 44, top, RAND);
        g.fill(left + 28, top - 9, left + 40, top, ROZE);
        g.fill(left + W - 44, top - 12, left + W - 24, top, RAND);
        g.fill(left + W - 40, top - 9, left + W - 28, top, ROZE);
        g.fill(left - 4, top - 4, left + W + 4, top + H + 4, RAND);
        g.fill(left, top, left + W, top + H, HOUT);
        for (int y = top + 12; y < top + H; y += 16) {
            g.fill(left, y, left + W, y + 1, HOUT_DONKER);   // (planks)
        }
        Component titel = Component.translatable("gui.guhs.guhscape.guhschool.keuze.titel").withStyle(ChatFormatting.BOLD);
        g.pose().pushMatrix();
        g.pose().translate(left + W / 2f, top + 12);
        g.pose().scale(1.6f, 1.6f);
        g.text(font, titel, -font.width(titel) / 2, 0, INKT, false);
        g.pose().popMatrix();
        int y = top + 38;
        for (String k : new String[] {"regel1", "regel2", "regel3"}) {
            Component r = Component.translatable("gui.guhs.guhscape.guhschool.keuze." + k);
            g.text(font, r, left + (W - font.width(r)) / 2, y, INKT, false);
            y += 13;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
