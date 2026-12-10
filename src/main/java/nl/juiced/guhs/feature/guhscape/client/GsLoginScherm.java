package nl.juiced.guhs.feature.guhscape.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;

/**
 * The retro guh-pc's login screen (placeholder): a dark old monitor with the big "Guhscape" logo, a line of text and "Inloggen".
 * (The real one gets its own logo art and tune later.)
 */
public class GsLoginScherm extends Screen {
    private static final int W = 260, H = 150;
    private static final int RAND = 0xFF8A7A5A, SCHERM = 0xFF101418, GOUD = 0xFFF2C14E, ROZE = 0xFFE58FB5, GROEN = 0xFF6FE08A;

    public GsLoginScherm() {
        super(Component.translatable("gui.guhs.guhscape.login.titel"));
    }

    @Override
    protected void init() {
        int left = (width - W) / 2, top = (height - H) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.guhs.guhscape.login.inloggen"), b -> {
            if (nl.juiced.guhs.feature.guhscape.poppetje.client.GsPoppetjeClient.eersteKeer()) {
                return;   // (the first time: "Maak je guh!" first, its "Klaar!" logs in)
            }
            ClientPacketDistributor.sendToServer(new GsPayloads.Inloggen());
            onClose();
        }).bounds(left + W / 2 - 60, top + H - 50, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.guhs.guhscape.login.annuleren"), b -> onClose())
                .bounds(left + W / 2 - 60, top + H - 26, 120, 18).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int left = (width - W) / 2, top = (height - H) / 2;
        g.fill(left - 6, top - 6, left + W + 6, top + H + 6, RAND);
        g.fill(left - 3, top - 3, left + W + 3, top + H + 3, 0xFF5A4E38);
        g.fill(left, top, left + W, top + H, SCHERM);
        for (int y = top; y < top + H; y += 2) {
            g.fill(left, y, left + W, y + 1, 0x18FFFFFF);   // (scan lines)
        }
        // guh ears on the monitor
        g.fill(left + 20, top - 14, left + 40, top - 6, RAND);
        g.fill(left + 24, top - 11, left + 36, top - 6, ROZE);
        g.fill(left + W - 40, top - 14, left + W - 20, top - 6, RAND);
        g.fill(left + W - 36, top - 11, left + W - 24, top - 6, ROZE);
        // the logo
        Component logo = Component.translatable("gui.guhs.guhscape.login.logo").withStyle(ChatFormatting.BOLD);
        g.pose().pushMatrix();
        g.pose().translate(left + W / 2f, top + 16);
        g.pose().scale(3f, 3f);
        g.text(font, logo, -font.width(logo) / 2 + 1, 1, 0xFF6A3A10, false);
        g.text(font, logo, -font.width(logo) / 2, 0, GOUD, false);
        g.pose().popMatrix();
        Component onder = Component.translatable("gui.guhs.guhscape.login.onder");
        g.text(font, onder, left + (W - font.width(onder)) / 2, top + 50, GROEN, false);
        Component klein = Component.translatable("gui.guhs.guhscape.login.klein");
        g.text(font, klein, left + (W - font.width(klein)) / 2, top + 64, 0xFF9AA4A0, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
