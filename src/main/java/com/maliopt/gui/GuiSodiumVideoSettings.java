package com.maliopt.gui;

import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.LangHelper;
import com.maliopt.util.MaliOptRuntime;
import com.maliopt.util.OcclusionCuller;
import net.minecraft.src.EnumOptions;
import net.minecraft.src.FontRenderer;
import net.minecraft.src.GameSettings;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.GuiVideoSettings;
import net.minecraft.src.ScaledResolution;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * Sodium-inspired flat dark Video Settings screen for Minecraft 1.6.4 + BTW CE 3.1.1.
 * Built strictly on OpenGL 1.5/2.1 (GL4ES safe), with 4 tabs, pending changes (Undo/Apply/Done),
 * safe glScissor clipping, scrollbar + wheel scrolling, dynamic vi_VN/en_US localization,
 * and a Vanilla bypass button.
 */
public class GuiSodiumVideoSettings extends GuiScreen {
    /**
     * Static bypass flag read by MinecraftMixin.displayGuiScreen to allow opening
     * vanilla GuiVideoSettings without triggering an infinite interception loop.
     */
    public static boolean bypassCustomGui = false;

    // Sodium flat color palette (OpenGL 1.5/2.1 drawRect only, zero blur shaders)
    private static final int COLOR_BG_INGAME = 0x55000000;
    private static final int COLOR_BG_MENU = 0xCC101010;
    private static final int COLOR_CARD = 0xC0000000;
    private static final int COLOR_CARD_HOVER = 0xE01A1A1A;
    private static final int COLOR_BORDER_HOVER = 0x66FFFFFF;
    private static final int COLOR_BORDER_SUBTLE = 0x33FFFFFF;
    private static final int COLOR_ACCENT = 0xFF94E4D3;
    private static final int COLOR_ACCENT_DARK = 0xFF2B6B5E;
    private static final int COLOR_TEXT_MAIN = 0xFFFFFFFF;
    private static final int COLOR_TEXT_MUTED = 0xFFAAAAAA;
    private static final int COLOR_TEXT_DISABLED = 0xFF666666;
    private static final int COLOR_RELOAD_NOTE = 0xFFFFCC66;
    private static final int COLOR_SCROLL_TRACK = 0x55000000;
    private static final int COLOR_SCROLL_THUMB = 0xAA94E4D3;
    private static final int COLOR_BUTTON_DISABLED = 0x80101010;

    private static final int ROW_HEIGHT = 21;
    private static final int ROW_GAP = 1;
    private static final int GROUP_GAP = 7;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final int TAB_COUNT = 4;

    private static final String[] TAB_KEYS = new String[]{
            "maliopt.tab.general",
            "maliopt.tab.quality",
            "maliopt.tab.performance",
            "maliopt.tab.advanced"
    };

    private final GuiScreen parentScreen;
    private final GameSettings gameSettings;
    private final PendingState draft = new PendingState();

    private final List<List<List<SodiumOption>>> tabGroups = new ArrayList<List<List<SodiumOption>>>();
    private int activeTab = 0;

    // Scroll & interaction state
    private int scrollOffset = 0;
    private int maxScroll = 0;
    private boolean draggingScrollbar = false;
    private int scrollbarDragOffsetY = 0;
    private SodiumOption draggingSliderOption = null;
    private int draggingSliderLeft = 0;
    private int draggingSliderWidth = 1;
    private SodiumOption hoveredOption = null;
    private SodiumOption focusedOption = null;

    // Dynamic layout geometry (recomputed on initGui & resize)
    private int padX;
    private int topBarY;
    private int topBarH;
    private int listLeft;
    private int listTop;
    private int listRight;
    private int listBottom;
    private int listContentRight;
    private boolean narrowLayout;
    private int tooltipLeft;
    private int tooltipTop;
    private int tooltipRight;
    private int tooltipBottom;
    private int footerY;
    private int footerH;

    // Clickable rect bounds for top tabs, vanilla button, and footer buttons
    private final int[] tabX = new int[TAB_COUNT];
    private final int[] tabW = new int[TAB_COUNT];
    private int vanillaBtnX, vanillaBtnW;
    private int undoBtnX, undoBtnW;
    private int applyBtnX, applyBtnW;
    private int doneBtnX, doneBtnW;

    public GuiSodiumVideoSettings(GuiScreen parentScreen, GameSettings gameSettings) {
        this.parentScreen = parentScreen;
        this.gameSettings = gameSettings;
        MaliOptConfig.ensureLoaded();
        this.draft.captureFromLive(this.gameSettings);
        buildTabs();
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        computeLayout();
        recomputeMaxScroll();
    }

    private void computeLayout() {
        this.padX = Math.max(8, Math.min(18, this.width / 32));
        this.topBarY = 10;
        this.topBarH = 20;
        this.footerH = 20;
        this.footerY = this.height - this.footerH - 10;

        // Top bar: Vanilla button on far right, 4 tabs on the left
        String vanillaText = LangHelper.translate("maliopt.button.vanilla");
        int measuredVanilla = this.fontRenderer != null ? (this.fontRenderer.getStringWidth(vanillaText) + 14) : 78;
        this.vanillaBtnW = Math.max(66, Math.min(110, measuredVanilla));
        this.vanillaBtnX = this.width - this.padX - this.vanillaBtnW;

        int tabsAvailW = Math.max(120, this.vanillaBtnX - this.padX - 8);
        int tabGap = 4;
        int eachTabW = Math.max(36, (tabsAvailW - tabGap * (TAB_COUNT - 1)) / TAB_COUNT);
        int curX = this.padX;
        for (int i = 0; i < TAB_COUNT; i++) {
            this.tabX[i] = curX;
            this.tabW[i] = eachTabW;
            curX += eachTabW + tabGap;
        }

        int bodyTop = this.topBarY + this.topBarH + 8;
        int bodyBottom = this.footerY - 8;
        int totalBodyW = this.width - this.padX * 2;

        this.narrowLayout = this.width < 390;
        if (this.narrowLayout) {
            int tooltipH = Math.max(58, Math.min(76, (bodyBottom - bodyTop) / 3));
            this.listLeft = this.padX;
            this.listRight = this.width - this.padX;
            this.listTop = bodyTop;
            this.listBottom = Math.max(bodyTop + 44, bodyBottom - tooltipH - 6);

            this.tooltipLeft = this.padX;
            this.tooltipRight = this.width - this.padX;
            this.tooltipTop = this.listBottom + 6;
            this.tooltipBottom = bodyBottom;
        } else {
            int listW = Math.max(210, (int) (totalBodyW * 0.62F));
            if (totalBodyW - listW < 120) {
                listW = Math.max(180, totalBodyW - 120);
            }
            this.listLeft = this.padX;
            this.listRight = this.listLeft + listW;
            this.listTop = bodyTop;
            this.listBottom = bodyBottom;

            this.tooltipLeft = this.listRight + 10;
            this.tooltipRight = this.width - this.padX;
            this.tooltipTop = bodyTop;
            this.tooltipBottom = bodyBottom;
        }
        this.listContentRight = this.listRight - SCROLLBAR_WIDTH - 4;

        // Footer buttons (Undo, Apply, Done) aligned bottom-right
        int btnGap = 6;
        int btnW = Math.max(58, Math.min(82, (totalBodyW - 12) / 4));
        this.doneBtnW = btnW;
        this.applyBtnW = btnW;
        this.undoBtnW = btnW;
        this.doneBtnX = this.width - this.padX - this.doneBtnW;
        this.applyBtnX = this.doneBtnX - btnGap - this.applyBtnW;
        this.undoBtnX = this.applyBtnX - btnGap - this.undoBtnW;
    }

    private int computeTotalContentHeight() {
        List<List<SodiumOption>> groups = this.tabGroups.get(this.activeTab);
        int h = 0;
        for (int g = 0; g < groups.size(); g++) {
            List<SodiumOption> group = groups.get(g);
            if (g > 0) {
                h += GROUP_GAP;
            }
            for (int r = 0; r < group.size(); r++) {
                h += ROW_HEIGHT;
                if (r < group.size() - 1) {
                    h += ROW_GAP;
                }
            }
        }
        return h;
    }

    private void recomputeMaxScroll() {
        int contentH = computeTotalContentHeight();
        int viewH = Math.max(1, this.listBottom - this.listTop);
        this.maxScroll = Math.max(0, contentH - viewH);
        if (this.scrollOffset > this.maxScroll) {
            this.scrollOffset = this.maxScroll;
        }
        if (this.scrollOffset < 0) {
            this.scrollOffset = 0;
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        try {
            int wheel = Mouse.getEventDWheel();
            if (wheel != 0 && this.maxScroll > 0) {
                int delta = wheel > 0 ? -20 : 20;
                this.scrollOffset = clamp(this.scrollOffset + delta, 0, this.maxScroll);
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("GuiSodiumVideoSettings.handleMouseInput", t);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) { // ESC
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);

        // 1. Top tabs
        for (int i = 0; i < TAB_COUNT; i++) {
            if (hit(mouseX, mouseY, this.tabX[i], this.topBarY, this.tabW[i], this.topBarH)) {
                if (this.activeTab != i) {
                    this.activeTab = i;
                    this.scrollOffset = 0;
                    this.focusedOption = null;
                    recomputeMaxScroll();
                }
                playClickSound();
                return;
            }
        }

        // 2. Vanilla button
        if (hit(mouseX, mouseY, this.vanillaBtnX, this.topBarY, this.vanillaBtnW, this.topBarH)) {
            playClickSound();
            bypassCustomGui = true;
            this.mc.displayGuiScreen(new GuiVideoSettings(this.parentScreen, this.gameSettings));
            return;
        }

        // 3. Footer buttons
        boolean hasChanges = this.draft.hasChanges(this.gameSettings);
        if (hasChanges && hit(mouseX, mouseY, this.undoBtnX, this.footerY, this.undoBtnW, this.footerH)) {
            playClickSound();
            this.draft.captureFromLive(this.gameSettings);
            return;
        }
        if (hasChanges && hit(mouseX, mouseY, this.applyBtnX, this.footerY, this.applyBtnW, this.footerH)) {
            playClickSound();
            applyPendingChanges();
            return;
        }
        if (hit(mouseX, mouseY, this.doneBtnX, this.footerY, this.doneBtnW, this.footerH)) {
            playClickSound();
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }

        // 4. Scrollbar click/drag
        if (this.maxScroll > 0) {
            int sbLeft = this.listRight - SCROLLBAR_WIDTH;
            if (hit(mouseX, mouseY, sbLeft - 2, this.listTop, SCROLLBAR_WIDTH + 4, this.listBottom - this.listTop)) {
                int viewH = Math.max(1, this.listBottom - this.listTop);
                int totalH = Math.max(viewH + 1, computeTotalContentHeight());
                int thumbH = Math.max(20, (int) ((long) viewH * viewH / totalH));
                int thumbTravel = Math.max(1, viewH - thumbH);
                int thumbY = this.listTop + (int) ((long) this.scrollOffset * thumbTravel / this.maxScroll);

                if (mouseY >= thumbY && mouseY <= thumbY + thumbH) {
                    this.scrollbarDragOffsetY = mouseY - thumbY;
                } else {
                    this.scrollbarDragOffsetY = thumbH / 2;
                    updateScrollFromMouseY(mouseY, viewH, thumbH);
                }
                this.draggingScrollbar = true;
                return;
            }
        }

        // 5. Option rows inside clipped list area
        if (hit(mouseX, mouseY, this.listLeft, this.listTop, this.listContentRight - this.listLeft, this.listBottom - this.listTop)) {
            List<List<SodiumOption>> groups = this.tabGroups.get(this.activeTab);
            int y = this.listTop - this.scrollOffset;
            for (int g = 0; g < groups.size(); g++) {
                if (g > 0) {
                    y += GROUP_GAP;
                }
                List<SodiumOption> group = groups.get(g);
                for (int r = 0; r < group.size(); r++) {
                    SodiumOption opt = group.get(r);
                    if (mouseY >= y && mouseY < y + ROW_HEIGHT) {
                        this.focusedOption = opt;
                        if (opt.getControlType() == SodiumOption.ControlType.SLIDER && mouseButton == 0) {
                            int sliderW = getSliderTrackWidth();
                            int sliderRight = this.listContentRight - 6;
                            int sliderLeft = sliderRight - sliderW;
                            // Clicking anywhere on the right half or track activates immediate slider jump & drag
                            if (mouseX >= sliderLeft - 4) {
                                this.draggingSliderOption = opt;
                                this.draggingSliderLeft = sliderLeft;
                                this.draggingSliderWidth = sliderW;
                                updateSliderFromMouseX(mouseX);
                                playClickSound();
                                return;
                            }
                        }
                        opt.onClick(mouseButton);
                        playClickSound();
                        return;
                    }
                    y += ROW_HEIGHT;
                    if (r < group.size() - 1) {
                        y += ROW_GAP;
                    }
                }
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        if (this.draggingScrollbar && this.maxScroll > 0) {
            int viewH = Math.max(1, this.listBottom - this.listTop);
            int totalH = Math.max(viewH + 1, computeTotalContentHeight());
            int thumbH = Math.max(20, (int) ((long) viewH * viewH / totalH));
            updateScrollFromMouseY(mouseY, viewH, thumbH);
        } else if (this.draggingSliderOption != null) {
            updateSliderFromMouseX(mouseX);
        }
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int which) {
        super.mouseMovedOrUp(mouseX, mouseY, which);
        if (which != -1) {
            this.draggingScrollbar = false;
            this.draggingSliderOption = null;
        }
    }

    @Override
    public void onGuiClosed() {
        this.draggingScrollbar = false;
        this.draggingSliderOption = null;
        super.onGuiClosed();
    }

    private void updateScrollFromMouseY(int mouseY, int viewH, int thumbH) {
        int thumbTravel = Math.max(1, viewH - thumbH);
        int relY = clamp(mouseY - this.listTop - this.scrollbarDragOffsetY, 0, thumbTravel);
        this.scrollOffset = (int) ((long) relY * this.maxScroll / thumbTravel);
    }

    private void updateSliderFromMouseX(int mouseX) {
        if (this.draggingSliderOption == null) {
            return;
        }
        float frac = (float) (mouseX - this.draggingSliderLeft) / (float) Math.max(1, this.draggingSliderWidth);
        if (frac < 0.0F) frac = 0.0F;
        if (frac > 1.0F) frac = 1.0F;
        this.draggingSliderOption.setSliderFraction(frac);
    }

    private int getSliderTrackWidth() {
        int rowW = this.listContentRight - this.listLeft;
        return Math.max(56, Math.min(82, rowW / 3));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // Re-evaluate layout in case language changed dynamically
        computeLayout();
        recomputeMaxScroll();

        // 1. Flat semi-transparent dark backdrop (zero blur shader)
        int bgColor = (this.mc != null && this.mc.theWorld != null) ? COLOR_BG_INGAME : COLOR_BG_MENU;
        drawRect(0, 0, this.width, this.height, bgColor);

        // 2. Top bar: 4 Tabs + Vanilla button
        drawTopBar(mouseX, mouseY);

        // 3. Scrollable Option List with safe GL11.glScissor
        this.hoveredOption = null;
        drawOptionList(mouseX, mouseY);

        // 4. Scrollbar
        drawScrollbar(mouseX, mouseY);

        // 5. Tooltip panel (right side or docked bottom on narrow screens)
        drawTooltipPanel();

        // 6. Bottom action bar (Pending Changes + Undo / Apply / Done)
        drawFooterBar(mouseX, mouseY);

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawTopBar(int mouseX, int mouseY) {
        for (int i = 0; i < TAB_COUNT; i++) {
            int x = this.tabX[i];
            int y = this.topBarY;
            int w = this.tabW[i];
            int h = this.topBarH;
            boolean active = (i == this.activeTab);
            boolean hovered = hit(mouseX, mouseY, x, y, w, h);

            drawRect(x, y, x + w, y + h, hovered ? COLOR_CARD_HOVER : COLOR_CARD);
            drawOutline(x, y, w, h, hovered ? COLOR_BORDER_HOVER : COLOR_BORDER_SUBTLE);
            if (active) {
                drawRect(x, y + h - 2, x + w, y + h, COLOR_ACCENT);
            }

            String title = trimWithEllipsis(this.fontRenderer, LangHelper.translate(TAB_KEYS[i]), w - 8);
            int tw = this.fontRenderer.getStringWidth(title);
            int tx = x + (w - tw) / 2;
            int ty = y + (h - this.fontRenderer.FONT_HEIGHT) / 2;
            this.fontRenderer.drawStringWithShadow(title, tx, ty, active ? COLOR_ACCENT : (hovered ? COLOR_TEXT_MAIN : COLOR_TEXT_MUTED));
        }

        // Vanilla Video Settings button
        boolean vHover = hit(mouseX, mouseY, this.vanillaBtnX, this.topBarY, this.vanillaBtnW, this.topBarH);
        drawRect(this.vanillaBtnX, this.topBarY, this.vanillaBtnX + this.vanillaBtnW, this.topBarY + this.topBarH,
                vHover ? COLOR_CARD_HOVER : COLOR_CARD);
        drawOutline(this.vanillaBtnX, this.topBarY, this.vanillaBtnW, this.topBarH,
                vHover ? COLOR_BORDER_HOVER : COLOR_BORDER_SUBTLE);
        String vLabel = trimWithEllipsis(this.fontRenderer, LangHelper.translate("maliopt.button.vanilla"), this.vanillaBtnW - 8);
        int vw = this.fontRenderer.getStringWidth(vLabel);
        this.fontRenderer.drawStringWithShadow(vLabel,
                this.vanillaBtnX + (this.vanillaBtnW - vw) / 2,
                this.topBarY + (this.topBarH - this.fontRenderer.FONT_HEIGHT) / 2,
                vHover ? COLOR_TEXT_MAIN : COLOR_TEXT_MUTED);
    }

    private void drawOptionList(int mouseX, int mouseY) {
        int scale = 1;
        if (this.mc != null && this.mc.gameSettings != null) {
            ScaledResolution sr = new ScaledResolution(this.mc.gameSettings, this.mc.displayWidth, this.mc.displayHeight);
            scale = Math.max(1, sr.getScaleFactor());
        }

        int scissorX = Math.max(0, this.listLeft * scale);
        int scissorY = Math.max(0, (this.mc != null ? this.mc.displayHeight : this.height) - (this.listBottom * scale));
        int scissorW = Math.max(0, (this.listContentRight - this.listLeft) * scale);
        int scissorH = Math.max(0, (this.listBottom - this.listTop) * scale);

        boolean pointerInList = hit(mouseX, mouseY, this.listLeft, this.listTop,
                this.listContentRight - this.listLeft, this.listBottom - this.listTop);

        try {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(scissorX, scissorY, scissorW, scissorH);

            List<List<SodiumOption>> groups = this.tabGroups.get(this.activeTab);
            int y = this.listTop - this.scrollOffset;
            int rowW = this.listContentRight - this.listLeft;

            for (int g = 0; g < groups.size(); g++) {
                if (g > 0) {
                    y += GROUP_GAP;
                }
                List<SodiumOption> group = groups.get(g);
                for (int r = 0; r < group.size(); r++) {
                    SodiumOption opt = group.get(r);
                    if (y + ROW_HEIGHT >= this.listTop && y <= this.listBottom) {
                        boolean rowHover = pointerInList && mouseY >= y && mouseY < y + ROW_HEIGHT;
                        if (rowHover) {
                            this.hoveredOption = opt;
                        }
                        drawOptionRow(opt, this.listLeft, y, rowW, ROW_HEIGHT, rowHover);
                    }
                    y += ROW_HEIGHT;
                    if (r < group.size() - 1) {
                        y += ROW_GAP;
                    }
                }
            }
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private void drawOptionRow(SodiumOption opt, int x, int y, int w, int h, boolean hovered) {
        boolean modified = opt.isModified();
        drawRect(x, y, x + w, y + h, hovered ? COLOR_CARD_HOVER : COLOR_CARD);
        if (hovered) {
            drawOutline(x, y, w, h, modified ? COLOR_ACCENT : COLOR_BORDER_HOVER);
        } else if (modified) {
            drawRect(x, y, x + 2, y + h, COLOR_ACCENT);
        }

        int controlReservedW = drawControlAndGetWidth(opt, x, y, w, h, hovered);
        int maxLabelW = Math.max(24, w - controlReservedW - 14);
        String label = trimWithEllipsis(this.fontRenderer, opt.getTitle(), maxLabelW);
        int textY = y + (h - this.fontRenderer.FONT_HEIGHT) / 2;
        int labelColor = modified ? COLOR_ACCENT : COLOR_TEXT_MAIN;
        this.fontRenderer.drawStringWithShadow(label, x + 7, textY, labelColor);
    }

    private int drawControlAndGetWidth(SodiumOption opt, int x, int y, int w, int h, boolean hovered) {
        int rightEdge = x + w - 6;
        int textY = y + (h - this.fontRenderer.FONT_HEIGHT) / 2;
        SodiumOption.ControlType type = opt.getControlType();

        if (type == SodiumOption.ControlType.TOGGLE) {
            boolean on = opt.getToggleState();
            int swW = 28;
            int swH = 11;
            int swX = rightEdge - swW;
            int swY = y + (h - swH) / 2;

            drawRect(swX, swY, swX + swW, swY + swH, on ? COLOR_ACCENT_DARK : 0xFF2B2B2B);
            drawOutline(swX, swY, swW, swH, on ? COLOR_ACCENT : 0xFF606060);

            int knobW = 11;
            int knobX = on ? (swX + swW - knobW - 1) : (swX + 1);
            drawRect(knobX, swY + 1, knobX + knobW, swY + swH - 1, on ? COLOR_ACCENT : 0xFFBBBBBB);

            String stateText = opt.getValueText();
            int stateW = this.fontRenderer.getStringWidth(stateText);
            this.fontRenderer.drawStringWithShadow(stateText, swX - stateW - 5, textY, on ? COLOR_ACCENT : COLOR_TEXT_MUTED);
            return swW + stateW + 12;
        }

        if (type == SodiumOption.ControlType.SLIDER) {
            int trackW = getSliderTrackWidth();
            int trackH = 4;
            int trackX = rightEdge - trackW;
            int trackY = y + (h - trackH) / 2;

            float frac = opt.getSliderFraction();
            if (frac < 0.0F) frac = 0.0F;
            if (frac > 1.0F) frac = 1.0F;

            drawRect(trackX, trackY, trackX + trackW, trackY + trackH, 0xFF333333);
            int fillW = Math.round(frac * (float) trackW);
            drawRect(trackX, trackY, trackX + fillW, trackY + trackH, COLOR_ACCENT);

            int thumbW = 6;
            int thumbH = 12;
            int thumbX = trackX + Math.round(frac * (float) (trackW - thumbW));
            int thumbY = y + (h - thumbH) / 2;
            drawRect(thumbX, thumbY, thumbX + thumbW, thumbY + thumbH, hovered || this.draggingSliderOption == opt ? 0xFFFFFFFF : COLOR_ACCENT);

            String valText = opt.getValueText();
            int valW = this.fontRenderer.getStringWidth(valText);
            this.fontRenderer.drawStringWithShadow(valText, trackX - valW - 6, textY,
                    opt.isModified() ? COLOR_ACCENT : COLOR_TEXT_MAIN);
            return trackW + valW + 14;
        }

        if (type == SodiumOption.ControlType.ACTION) {
            String valText = opt.getValueText();
            int pillW = Math.max(46, this.fontRenderer.getStringWidth(valText) + 12);
            int pillH = h - 6;
            int pillX = rightEdge - pillW;
            int pillY = y + 3;
            drawRect(pillX, pillY, pillX + pillW, pillY + pillH, hovered ? COLOR_ACCENT_DARK : 0xFF262626);
            drawOutline(pillX, pillY, pillW, pillH, hovered ? COLOR_ACCENT : 0xFF666666);
            int vw = this.fontRenderer.getStringWidth(valText);
            this.fontRenderer.drawStringWithShadow(valText, pillX + (pillW - vw) / 2,
                    pillY + (pillH - this.fontRenderer.FONT_HEIGHT) / 2, COLOR_TEXT_MAIN);
            return pillW + 8;
        }

        // CYCLE control: "< Value >"
        String valText = opt.getValueText();
        int maxValW = Math.max(44, w / 3);
        String trimmedVal = trimWithEllipsis(this.fontRenderer, valText, maxValW);
        int valW = this.fontRenderer.getStringWidth(trimmedVal);
        int arrowColor = hovered ? COLOR_ACCENT : COLOR_TEXT_MUTED;
        int arrowW = this.fontRenderer.getStringWidth("< ");
        int rightArrowW = this.fontRenderer.getStringWidth(" >");
        int totalW = arrowW + valW + rightArrowW;
        int startX = rightEdge - totalW;

        this.fontRenderer.drawStringWithShadow("< ", startX, textY, arrowColor);
        this.fontRenderer.drawStringWithShadow(trimmedVal, startX + arrowW, textY,
                opt.isModified() ? COLOR_ACCENT : COLOR_TEXT_MAIN);
        this.fontRenderer.drawStringWithShadow(" >", startX + arrowW + valW, textY, arrowColor);
        return totalW + 8;
    }

    private void drawScrollbar(int mouseX, int mouseY) {
        if (this.maxScroll <= 0) {
            return;
        }
        int sbX = this.listRight - SCROLLBAR_WIDTH;
        int viewH = Math.max(1, this.listBottom - this.listTop);
        int totalH = Math.max(viewH + 1, computeTotalContentHeight());
        int thumbH = Math.max(20, (int) ((long) viewH * viewH / totalH));
        int thumbTravel = Math.max(1, viewH - thumbH);
        int thumbY = this.listTop + (int) ((long) this.scrollOffset * thumbTravel / this.maxScroll);

        drawRect(sbX, this.listTop, sbX + SCROLLBAR_WIDTH, this.listBottom, COLOR_SCROLL_TRACK);
        boolean hoverThumb = this.draggingScrollbar || hit(mouseX, mouseY, sbX - 1, thumbY, SCROLLBAR_WIDTH + 2, thumbH);
        drawRect(sbX, thumbY, sbX + SCROLLBAR_WIDTH, thumbY + thumbH, hoverThumb ? COLOR_ACCENT : COLOR_SCROLL_THUMB);
    }

    @SuppressWarnings("unchecked")
    private void drawTooltipPanel() {
        int x = this.tooltipLeft;
        int y = this.tooltipTop;
        int w = this.tooltipRight - this.tooltipLeft;
        int h = this.tooltipBottom - this.tooltipTop;
        if (w < 60 || h < 36) {
            return;
        }

        drawRect(x, y, x + w, y + h, COLOR_CARD);
        drawOutline(x, y, w, h, COLOR_BORDER_SUBTLE);

        int innerX = x + 7;
        int innerW = Math.max(20, w - 14);
        int curY = y + 7;
        int maxY = y + h - 6;

        SodiumOption target = this.hoveredOption != null ? this.hoveredOption : this.focusedOption;
        if (target == null) {
            String hint = LangHelper.translate("maliopt.tooltip.hint");
            List lines = this.fontRenderer.listFormattedStringToWidth(hint, innerW);
            for (int i = 0; i < lines.size() && curY + this.fontRenderer.FONT_HEIGHT <= maxY; i++) {
                this.fontRenderer.drawStringWithShadow(String.valueOf(lines.get(i)), innerX, curY, COLOR_TEXT_MUTED);
                curY += this.fontRenderer.FONT_HEIGHT + 2;
            }
            return;
        }

        // Title
        String title = trimWithEllipsis(this.fontRenderer, target.getTitle(), innerW);
        this.fontRenderer.drawStringWithShadow(title, innerX, curY, COLOR_ACCENT);
        curY += this.fontRenderer.FONT_HEIGHT + 4;
        drawRect(innerX, curY - 2, x + w - 7, curY - 1, 0x3394E4D3);
        curY += 2;

        // Reserve bottom space for Performance Impact + optional chunk reload note
        int footerLines = target.requiresChunkReload() ? 2 : 1;
        int reservedBottom = footerLines * (this.fontRenderer.FONT_HEIGHT + 2) + 4;
        int descMaxY = maxY - reservedBottom;

        // Wrapped Description
        List descLines = this.fontRenderer.listFormattedStringToWidth(target.getDescription(), innerW);
        for (int i = 0; i < descLines.size() && curY + this.fontRenderer.FONT_HEIGHT <= descMaxY; i++) {
            this.fontRenderer.drawStringWithShadow(String.valueOf(descLines.get(i)), innerX, curY, 0xFFE0E0E0);
            curY += this.fontRenderer.FONT_HEIGHT + 2;
        }

        // Bottom metadata lines: Performance Impact (color-coded) + Reload note
        int metaY = maxY - (footerLines * (this.fontRenderer.FONT_HEIGHT + 2)) + 1;
        SodiumOption.Impact impact = target.getImpact();
        String impactLevel = LangHelper.translate(impact.langKey);
        String impactPrefix = LangHelper.translate("maliopt.tooltip.impact", "");
        if (impactPrefix.endsWith(" ")) {
            String fullCheck = impactPrefix + impactLevel;
            if (this.fontRenderer.getStringWidth(fullCheck) <= innerW) {
                this.fontRenderer.drawStringWithShadow(impactPrefix, innerX, metaY, COLOR_TEXT_MUTED);
                int pw = this.fontRenderer.getStringWidth(impactPrefix);
                this.fontRenderer.drawStringWithShadow(impactLevel, innerX + pw, metaY, impact.color);
            } else {
                String trimmed = trimWithEllipsis(this.fontRenderer, fullCheck, innerW);
                this.fontRenderer.drawStringWithShadow(trimmed, innerX, metaY, impact.color);
            }
        } else {
            String impactText = trimWithEllipsis(this.fontRenderer,
                    LangHelper.translate("maliopt.tooltip.impact", impactLevel), innerW);
            this.fontRenderer.drawStringWithShadow(impactText, innerX, metaY, impact.color);
        }

        if (target.requiresChunkReload()) {
            metaY += this.fontRenderer.FONT_HEIGHT + 2;
            String reloadNote = trimWithEllipsis(this.fontRenderer,
                    LangHelper.translate("maliopt.tooltip.requires_reload"), innerW);
            this.fontRenderer.drawStringWithShadow(reloadNote, innerX, metaY, COLOR_RELOAD_NOTE);
        }
    }

    private void drawFooterBar(int mouseX, int mouseY) {
        boolean hasChanges = this.draft.hasChanges(this.gameSettings);
        if (hasChanges) {
            int maxStatusW = Math.max(20, this.undoBtnX - this.padX - 8);
            String pendingText = trimWithEllipsis(this.fontRenderer,
                    LangHelper.translate("maliopt.tooltip.pending_changes"), maxStatusW);
            int ty = this.footerY + (this.footerH - this.fontRenderer.FONT_HEIGHT) / 2;
            this.fontRenderer.drawStringWithShadow(pendingText, this.padX, ty, COLOR_ACCENT);
        }

        drawActionButton(this.undoBtnX, this.footerY, this.undoBtnW, this.footerH,
                LangHelper.translate("maliopt.button.undo"), hasChanges, false, mouseX, mouseY);
        drawActionButton(this.applyBtnX, this.footerY, this.applyBtnW, this.footerH,
                LangHelper.translate("maliopt.button.apply"), hasChanges, true, mouseX, mouseY);
        drawActionButton(this.doneBtnX, this.footerY, this.doneBtnW, this.footerH,
                LangHelper.translate("maliopt.button.done"), true, false, mouseX, mouseY);
    }

    private void drawActionButton(int x, int y, int w, int h, String label,
                                  boolean enabled, boolean accentStyle, int mouseX, int mouseY) {
        boolean hovered = enabled && hit(mouseX, mouseY, x, y, w, h);
        int bg;
        int border;
        int textColor;

        if (!enabled) {
            bg = COLOR_BUTTON_DISABLED;
            border = 0x22FFFFFF;
            textColor = COLOR_TEXT_DISABLED;
        } else if (accentStyle) {
            bg = hovered ? 0xFF347C6D : COLOR_ACCENT_DARK;
            border = COLOR_ACCENT;
            textColor = COLOR_TEXT_MAIN;
        } else {
            bg = hovered ? COLOR_CARD_HOVER : COLOR_CARD;
            border = hovered ? COLOR_BORDER_HOVER : COLOR_BORDER_SUBTLE;
            textColor = COLOR_TEXT_MAIN;
        }

        drawRect(x, y, x + w, y + h, bg);
        drawOutline(x, y, w, h, border);
        String trimmed = trimWithEllipsis(this.fontRenderer, label, w - 8);
        int tw = this.fontRenderer.getStringWidth(trimmed);
        this.fontRenderer.drawStringWithShadow(trimmed, x + (w - tw) / 2,
                y + (h - this.fontRenderer.FONT_HEIGHT) / 2, textColor);
    }

    private void applyPendingChanges() {
        boolean needsChunkReload =
                this.draft.renderDistance != this.gameSettings.renderDistance
                        || this.draft.fancyGraphics != this.gameSettings.fancyGraphics
                        || this.draft.ambientOcclusion != this.gameSettings.ambientOcclusion
                        || this.draft.cullLeavesEnabled != MaliOptConfig.cullLeavesEnabled
                        || (this.draft.masterOptimizationEnabled != MaliOptConfig.masterOptimizationEnabled
                        && (this.draft.cullLeavesEnabled || MaliOptConfig.cullLeavesEnabled));

        boolean guiScaleChanged = this.draft.guiScale != this.gameSettings.guiScale;
        boolean vsyncChanged = this.draft.enableVsync != this.gameSettings.enableVsync;
        boolean fullscreenChanged = this.draft.fullScreen != this.gameSettings.fullScreen;

        // 1. Apply vanilla GameSettings (strictly respecting BTW 3.1.1 gamma 0..1 ceiling)
        this.gameSettings.renderDistance = clamp(this.draft.renderDistance, 0, 3);
        float clampedGamma = Math.max(0.0F, Math.min(1.0F, this.draft.gammaSetting));
        this.gameSettings.setOptionFloatValue(EnumOptions.GAMMA, clampedGamma);
        this.gameSettings.limitFramerate = clamp(this.draft.limitFramerate, 0, 2);
        this.gameSettings.enableVsync = this.draft.enableVsync;
        this.gameSettings.guiScale = clamp(this.draft.guiScale, 0, 3);
        this.gameSettings.viewBobbing = this.draft.viewBobbing;
        this.gameSettings.fullScreen = this.draft.fullScreen;
        this.gameSettings.fancyGraphics = this.draft.fancyGraphics;
        this.gameSettings.ambientOcclusion = clamp(this.draft.ambientOcclusion, 0, 2);
        this.gameSettings.clouds = this.draft.clouds;
        this.gameSettings.particleSetting = clamp(this.draft.particleSetting, 0, 2);
        this.gameSettings.saveOptions();

        if (vsyncChanged) {
            try {
                Display.setVSyncEnabled(this.gameSettings.enableVsync);
            } catch (Throwable t) {
                MaliOptRuntime.logOnceError("GuiSodiumVideoSettings.setVSync", t);
            }
        }
        if (fullscreenChanged && this.mc != null) {
            try {
                if (this.mc.isFullScreen() != this.gameSettings.fullScreen) {
                    this.mc.toggleFullscreen();
                }
            } catch (Throwable t) {
                MaliOptRuntime.logOnceError("GuiSodiumVideoSettings.toggleFullscreen", t);
            }
        }

        // 2. Apply MaliOptConfig
        MaliOptConfig.masterOptimizationEnabled = this.draft.masterOptimizationEnabled;
        MaliOptConfig.showFpsOverlay = this.draft.showFpsOverlay;

        MaliOptConfig.smartAnimationsEnabled = this.draft.smartAnimationsEnabled;
        MaliOptConfig.animIntervalTicks = MaliOptConfig.snapAnimInterval(this.draft.animIntervalTicks);
        MaliOptConfig.animWater = this.draft.animWater;
        MaliOptConfig.animLava = this.draft.animLava;
        MaliOptConfig.animFire = this.draft.animFire;
        MaliOptConfig.animPortal = this.draft.animPortal;
        MaliOptConfig.animClockCompass = this.draft.animClockCompass;
        MaliOptConfig.animOther = this.draft.animOther;

        MaliOptConfig.entityLimitEnabled = this.draft.entityLimitEnabled;
        MaliOptConfig.entityRenderDistance = clamp(this.draft.entityRenderDistance, 16, 128);
        MaliOptConfig.tileEntityLimitEnabled = this.draft.tileEntityLimitEnabled;
        MaliOptConfig.tileEntityRenderDistance = clamp(this.draft.tileEntityRenderDistance, 16, 128);

        MaliOptConfig.particleLimitEnabled = this.draft.particleLimitEnabled;
        MaliOptConfig.maxParticles = clamp(this.draft.maxParticles, 50, 2000);
        MaliOptConfig.disableRainParticles = this.draft.disableRainParticles;
        MaliOptConfig.disableBlockBreakParticles = this.draft.disableBlockBreakParticles;
        MaliOptConfig.disableSmokeFireParticles = this.draft.disableSmokeFireParticles;

        MaliOptConfig.entityShadowsEnabled = this.draft.entityShadowsEnabled;

        MaliOptConfig.chunkBudgetEnabled = this.draft.chunkBudgetEnabled;
        MaliOptConfig.chunkUpdateBudget = clamp(this.draft.chunkUpdateBudget, 0, 8);

        MaliOptConfig.cullLeavesEnabled = this.draft.cullLeavesEnabled;

        MaliOptConfig.entityOcclusionEnabled = this.draft.entityOcclusionEnabled;
        MaliOptConfig.tileEntityOcclusionEnabled = this.draft.tileEntityOcclusionEnabled;
        MaliOptConfig.occlusionCacheTicks = clamp(this.draft.occlusionCacheTicks, 2, 4);

        OcclusionCuller.clearCaches();
        MaliOptConfig.save();

        // 3. Reload chunk renderers AT MOST ONCE if any geometry/chunk option changed
        if (needsChunkReload && this.mc != null && this.mc.renderGlobal != null && this.mc.theWorld != null) {
            try {
                this.mc.renderGlobal.loadRenderers();
            } catch (Throwable t) {
                MaliOptRuntime.logOnceError("GuiSodiumVideoSettings.loadRenderers", t);
            }
        }

        // 4. Recalculate ScaledResolution immediately if GUI Scale changed
        if (guiScaleChanged && this.mc != null) {
            ScaledResolution sr = new ScaledResolution(this.mc.gameSettings, this.mc.displayWidth, this.mc.displayHeight);
            this.setWorldAndResolution(this.mc, sr.getScaledWidth(), sr.getScaledHeight());
        }

        this.draft.captureFromLive(this.gameSettings);
    }

    private void buildTabs() {
        this.tabGroups.clear();

        // ============================================================
        // TAB 1: GENERAL
        // ============================================================
        List<List<SodiumOption>> general = new ArrayList<List<SodiumOption>>();
        List<SodiumOption> genGroup1 = new ArrayList<SodiumOption>();
        genGroup1.add(new SodiumOption("maliopt.option.render_distance.name", "maliopt.option.render_distance.desc",
                SodiumOption.ControlType.CYCLE, SodiumOption.Impact.VERY_HIGH, true) {
            @Override
            public boolean isModified() {
                return draft.renderDistance != gameSettings.renderDistance;
            }

            @Override
            public String getValueText() {
                switch (draft.renderDistance) {
                    case 0: return LangHelper.translate("maliopt.value.render_dist.far");
                    case 1: return LangHelper.translate("maliopt.value.render_dist.normal");
                    case 2: return LangHelper.translate("maliopt.value.render_dist.short");
                    default: return LangHelper.translate("maliopt.value.render_dist.tiny");
                }
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -1 : 1;
                draft.renderDistance = (draft.renderDistance + step + 4) & 3;
            }
        });

        genGroup1.add(new SodiumOption("maliopt.option.brightness.name", "maliopt.option.brightness.desc",
                SodiumOption.ControlType.SLIDER, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return Math.abs(draft.gammaSetting - gameSettings.gammaSetting) > 0.005F;
            }

            @Override
            public String getValueText() {
                int pct = Math.round(draft.gammaSetting * 100.0F);
                if (pct <= 0) return LangHelper.translate("maliopt.value.gamma.min");
                if (pct >= 100) return LangHelper.translate("maliopt.value.gamma.max");
                return LangHelper.translate("maliopt.value.percent", Integer.valueOf(pct));
            }

            @Override
            public float getSliderFraction() {
                return Math.max(0.0F, Math.min(1.0F, draft.gammaSetting));
            }

            @Override
            public void setSliderFraction(float frac) {
                draft.gammaSetting = Math.round(frac * 20.0F) / 20.0F;
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -1 : 1;
                int pct = Math.round(draft.gammaSetting * 100.0F) + step * 10;
                if (pct > 100) pct = 0;
                if (pct < 0) pct = 100;
                draft.gammaSetting = pct / 100.0F;
            }
        });

        genGroup1.add(new SodiumOption("maliopt.option.max_fps.name", "maliopt.option.max_fps.desc",
                SodiumOption.ControlType.CYCLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.limitFramerate != gameSettings.limitFramerate;
            }

            @Override
            public String getValueText() {
                switch (draft.limitFramerate) {
                    case 0: return LangHelper.translate("maliopt.value.fps.max");
                    case 1: return LangHelper.translate("maliopt.value.fps.balanced");
                    default: return LangHelper.translate("maliopt.value.fps.powersaver");
                }
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -1 : 1;
                draft.limitFramerate = (draft.limitFramerate + step + 3) % 3;
            }
        });

        genGroup1.add(new SodiumOption("maliopt.option.vsync.name", "maliopt.option.vsync.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.enableVsync != gameSettings.enableVsync;
            }

            @Override
            public boolean getToggleState() {
                return draft.enableVsync;
            }

            @Override
            public String getValueText() {
                return onOff(draft.enableVsync);
            }

            @Override
            public void onClick(int btn) {
                draft.enableVsync = !draft.enableVsync;
            }
        });
        general.add(genGroup1);

        List<SodiumOption> genGroup2 = new ArrayList<SodiumOption>();
        genGroup2.add(new SodiumOption("maliopt.option.gui_scale.name", "maliopt.option.gui_scale.desc",
                SodiumOption.ControlType.CYCLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.guiScale != gameSettings.guiScale;
            }

            @Override
            public String getValueText() {
                switch (draft.guiScale) {
                    case 0: return LangHelper.translate("maliopt.value.gui_scale.auto");
                    case 1: return LangHelper.translate("maliopt.value.gui_scale.small");
                    case 2: return LangHelper.translate("maliopt.value.gui_scale.normal");
                    default: return LangHelper.translate("maliopt.value.gui_scale.large");
                }
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -1 : 1;
                draft.guiScale = (draft.guiScale + step + 4) & 3;
            }
        });

        genGroup2.add(new SodiumOption("maliopt.option.view_bobbing.name", "maliopt.option.view_bobbing.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.viewBobbing != gameSettings.viewBobbing;
            }

            @Override
            public boolean getToggleState() {
                return draft.viewBobbing;
            }

            @Override
            public String getValueText() {
                return onOff(draft.viewBobbing);
            }

            @Override
            public void onClick(int btn) {
                draft.viewBobbing = !draft.viewBobbing;
            }
        });

        genGroup2.add(new SodiumOption("maliopt.option.fullscreen.name", "maliopt.option.fullscreen.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.fullScreen != gameSettings.fullScreen;
            }

            @Override
            public boolean getToggleState() {
                return draft.fullScreen;
            }

            @Override
            public String getValueText() {
                return onOff(draft.fullScreen);
            }

            @Override
            public void onClick(int btn) {
                draft.fullScreen = !draft.fullScreen;
            }
        });
        general.add(genGroup2);
        this.tabGroups.add(general);

        // ============================================================
        // TAB 2: QUALITY
        // ============================================================
        List<List<SodiumOption>> quality = new ArrayList<List<SodiumOption>>();
        List<SodiumOption> qualGroup1 = new ArrayList<SodiumOption>();
        qualGroup1.add(new SodiumOption("maliopt.option.graphics.name", "maliopt.option.graphics.desc",
                SodiumOption.ControlType.CYCLE, SodiumOption.Impact.HIGH, true) {
            @Override
            public boolean isModified() {
                return draft.fancyGraphics != gameSettings.fancyGraphics;
            }

            @Override
            public String getValueText() {
                return LangHelper.translate(draft.fancyGraphics ? "maliopt.value.graphics.fancy" : "maliopt.value.graphics.fast");
            }

            @Override
            public void onClick(int btn) {
                draft.fancyGraphics = !draft.fancyGraphics;
            }
        });

        qualGroup1.add(new SodiumOption("maliopt.option.smooth_lighting.name", "maliopt.option.smooth_lighting.desc",
                SodiumOption.ControlType.CYCLE, SodiumOption.Impact.MEDIUM, true) {
            @Override
            public boolean isModified() {
                return draft.ambientOcclusion != gameSettings.ambientOcclusion;
            }

            @Override
            public String getValueText() {
                switch (draft.ambientOcclusion) {
                    case 0: return LangHelper.translate("maliopt.value.ao.off");
                    case 1: return LangHelper.translate("maliopt.value.ao.min");
                    default: return LangHelper.translate("maliopt.value.ao.max");
                }
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -1 : 1;
                draft.ambientOcclusion = (draft.ambientOcclusion + step + 3) % 3;
            }
        });

        qualGroup1.add(new SodiumOption("maliopt.option.clouds.name", "maliopt.option.clouds.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.clouds != gameSettings.clouds;
            }

            @Override
            public boolean getToggleState() {
                return draft.clouds;
            }

            @Override
            public String getValueText() {
                return onOff(draft.clouds);
            }

            @Override
            public void onClick(int btn) {
                draft.clouds = !draft.clouds;
            }
        });

        qualGroup1.add(new SodiumOption("maliopt.option.vanilla_particles.name", "maliopt.option.vanilla_particles.desc",
                SodiumOption.ControlType.CYCLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.particleSetting != gameSettings.particleSetting;
            }

            @Override
            public String getValueText() {
                switch (draft.particleSetting) {
                    case 0: return LangHelper.translate("maliopt.value.particles.all");
                    case 1: return LangHelper.translate("maliopt.value.particles.decreased");
                    default: return LangHelper.translate("maliopt.value.particles.minimal");
                }
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -1 : 1;
                draft.particleSetting = (draft.particleSetting + step + 3) % 3;
            }
        });

        qualGroup1.add(new SodiumOption("maliopt.option.cull_leaves.name", "maliopt.option.cull_leaves.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.HIGH, true) {
            @Override
            public boolean isModified() {
                return draft.cullLeavesEnabled != MaliOptConfig.cullLeavesEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.cullLeavesEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.cullLeavesEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.cullLeavesEnabled = !draft.cullLeavesEnabled;
            }
        });

        qualGroup1.add(new SodiumOption("maliopt.option.entity_shadows.name", "maliopt.option.entity_shadows.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.entityShadowsEnabled != MaliOptConfig.entityShadowsEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.entityShadowsEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.entityShadowsEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.entityShadowsEnabled = !draft.entityShadowsEnabled;
            }
        });
        quality.add(qualGroup1);

        List<SodiumOption> qualGroup2 = new ArrayList<SodiumOption>();
        qualGroup2.add(new SodiumOption("maliopt.option.smart_animations.name", "maliopt.option.smart_animations.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.HIGH, false) {
            @Override
            public boolean isModified() {
                return draft.smartAnimationsEnabled != MaliOptConfig.smartAnimationsEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.smartAnimationsEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.smartAnimationsEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.smartAnimationsEnabled = !draft.smartAnimationsEnabled;
            }
        });

        qualGroup2.add(new SodiumOption("maliopt.option.anim_water.name", "maliopt.option.anim_water.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.animWater != MaliOptConfig.animWater;
            }

            @Override
            public boolean getToggleState() {
                return draft.animWater;
            }

            @Override
            public String getValueText() {
                return onOff(draft.animWater);
            }

            @Override
            public void onClick(int btn) {
                draft.animWater = !draft.animWater;
            }
        });

        qualGroup2.add(new SodiumOption("maliopt.option.anim_lava.name", "maliopt.option.anim_lava.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.animLava != MaliOptConfig.animLava;
            }

            @Override
            public boolean getToggleState() {
                return draft.animLava;
            }

            @Override
            public String getValueText() {
                return onOff(draft.animLava);
            }

            @Override
            public void onClick(int btn) {
                draft.animLava = !draft.animLava;
            }
        });

        qualGroup2.add(new SodiumOption("maliopt.option.anim_fire.name", "maliopt.option.anim_fire.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.animFire != MaliOptConfig.animFire;
            }

            @Override
            public boolean getToggleState() {
                return draft.animFire;
            }

            @Override
            public String getValueText() {
                return onOff(draft.animFire);
            }

            @Override
            public void onClick(int btn) {
                draft.animFire = !draft.animFire;
            }
        });

        qualGroup2.add(new SodiumOption("maliopt.option.anim_portal.name", "maliopt.option.anim_portal.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.animPortal != MaliOptConfig.animPortal;
            }

            @Override
            public boolean getToggleState() {
                return draft.animPortal;
            }

            @Override
            public String getValueText() {
                return onOff(draft.animPortal);
            }

            @Override
            public void onClick(int btn) {
                draft.animPortal = !draft.animPortal;
            }
        });

        qualGroup2.add(new SodiumOption("maliopt.option.anim_clock_compass.name", "maliopt.option.anim_clock_compass.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.animClockCompass != MaliOptConfig.animClockCompass;
            }

            @Override
            public boolean getToggleState() {
                return draft.animClockCompass;
            }

            @Override
            public String getValueText() {
                return onOff(draft.animClockCompass);
            }

            @Override
            public void onClick(int btn) {
                draft.animClockCompass = !draft.animClockCompass;
            }
        });

        qualGroup2.add(new SodiumOption("maliopt.option.anim_other.name", "maliopt.option.anim_other.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.animOther != MaliOptConfig.animOther;
            }

            @Override
            public boolean getToggleState() {
                return draft.animOther;
            }

            @Override
            public String getValueText() {
                return onOff(draft.animOther);
            }

            @Override
            public void onClick(int btn) {
                draft.animOther = !draft.animOther;
            }
        });
        quality.add(qualGroup2);
        this.tabGroups.add(quality);

        // ============================================================
        // TAB 3: PERFORMANCE
        // ============================================================
        List<List<SodiumOption>> perf = new ArrayList<List<SodiumOption>>();

        List<SodiumOption> perfGroup1 = new ArrayList<SodiumOption>();
        perfGroup1.add(new SodiumOption("maliopt.option.anim_interval.name", "maliopt.option.anim_interval.desc",
                SodiumOption.ControlType.SLIDER, SodiumOption.Impact.HIGH, false) {
            @Override
            public boolean isModified() {
                return draft.animIntervalTicks != MaliOptConfig.animIntervalTicks;
            }

            @Override
            public String getValueText() {
                return LangHelper.translate("maliopt.value.ticks", Integer.valueOf(draft.animIntervalTicks));
            }

            @Override
            public float getSliderFraction() {
                int idx = indexOfAnimInterval(draft.animIntervalTicks);
                return (float) idx / (float) (MaliOptConfig.ANIM_INTERVAL_VALUES.length - 1);
            }

            @Override
            public void setSliderFraction(float frac) {
                int idx = clamp(Math.round(frac * (float) (MaliOptConfig.ANIM_INTERVAL_VALUES.length - 1)),
                        0, MaliOptConfig.ANIM_INTERVAL_VALUES.length - 1);
                draft.animIntervalTicks = MaliOptConfig.ANIM_INTERVAL_VALUES[idx];
            }

            @Override
            public void onClick(int btn) {
                int len = MaliOptConfig.ANIM_INTERVAL_VALUES.length;
                int step = (btn == 1) ? -1 : 1;
                int nextIdx = (indexOfAnimInterval(draft.animIntervalTicks) + step + len) % len;
                draft.animIntervalTicks = MaliOptConfig.ANIM_INTERVAL_VALUES[nextIdx];
            }
        });

        perfGroup1.add(new SodiumOption("maliopt.option.chunk_budget_enabled.name", "maliopt.option.chunk_budget_enabled.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.HIGH, false) {
            @Override
            public boolean isModified() {
                return draft.chunkBudgetEnabled != MaliOptConfig.chunkBudgetEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.chunkBudgetEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.chunkBudgetEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.chunkBudgetEnabled = !draft.chunkBudgetEnabled;
            }
        });

        perfGroup1.add(new SodiumOption("maliopt.option.chunk_update_budget.name", "maliopt.option.chunk_update_budget.desc",
                SodiumOption.ControlType.SLIDER, SodiumOption.Impact.HIGH, false) {
            @Override
            public boolean isModified() {
                return draft.chunkUpdateBudget != MaliOptConfig.chunkUpdateBudget;
            }

            @Override
            public String getValueText() {
                if (draft.chunkUpdateBudget <= 0) {
                    return LangHelper.translate("maliopt.value.unlimited");
                }
                return LangHelper.translate("maliopt.value.chunks", Integer.valueOf(draft.chunkUpdateBudget));
            }

            @Override
            public float getSliderFraction() {
                return (float) clamp(draft.chunkUpdateBudget, 0, 8) / 8.0F;
            }

            @Override
            public void setSliderFraction(float frac) {
                draft.chunkUpdateBudget = clamp(Math.round(frac * 8.0F), 0, 8);
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -1 : 1;
                draft.chunkUpdateBudget = (draft.chunkUpdateBudget + step + 9) % 9;
            }
        });
        perf.add(perfGroup1);

        List<SodiumOption> perfGroup2 = new ArrayList<SodiumOption>();
        perfGroup2.add(new SodiumOption("maliopt.option.entity_limit_enabled.name", "maliopt.option.entity_limit_enabled.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.HIGH, false) {
            @Override
            public boolean isModified() {
                return draft.entityLimitEnabled != MaliOptConfig.entityLimitEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.entityLimitEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.entityLimitEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.entityLimitEnabled = !draft.entityLimitEnabled;
            }
        });

        perfGroup2.add(new SodiumOption("maliopt.option.entity_render_distance.name", "maliopt.option.entity_render_distance.desc",
                SodiumOption.ControlType.SLIDER, SodiumOption.Impact.HIGH, false) {
            @Override
            public boolean isModified() {
                return draft.entityRenderDistance != MaliOptConfig.entityRenderDistance;
            }

            @Override
            public String getValueText() {
                return LangHelper.translate("maliopt.value.blocks", Integer.valueOf(draft.entityRenderDistance));
            }

            @Override
            public float getSliderFraction() {
                return (float) (draft.entityRenderDistance - 16) / (float) (128 - 16);
            }

            @Override
            public void setSliderFraction(float frac) {
                int raw = 16 + Math.round(frac * 112.0F);
                draft.entityRenderDistance = clamp(16 + Math.round((raw - 16) / 8.0F) * 8, 16, 128);
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -8 : 8;
                int next = draft.entityRenderDistance + step;
                if (next > 128) next = 16;
                if (next < 16) next = 128;
                draft.entityRenderDistance = next;
            }
        });

        perfGroup2.add(new SodiumOption("maliopt.option.tile_entity_limit_enabled.name", "maliopt.option.tile_entity_limit_enabled.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.tileEntityLimitEnabled != MaliOptConfig.tileEntityLimitEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.tileEntityLimitEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.tileEntityLimitEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.tileEntityLimitEnabled = !draft.tileEntityLimitEnabled;
            }
        });

        perfGroup2.add(new SodiumOption("maliopt.option.tile_entity_render_distance.name", "maliopt.option.tile_entity_render_distance.desc",
                SodiumOption.ControlType.SLIDER, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.tileEntityRenderDistance != MaliOptConfig.tileEntityRenderDistance;
            }

            @Override
            public String getValueText() {
                return LangHelper.translate("maliopt.value.blocks", Integer.valueOf(draft.tileEntityRenderDistance));
            }

            @Override
            public float getSliderFraction() {
                return (float) (draft.tileEntityRenderDistance - 16) / (float) (128 - 16);
            }

            @Override
            public void setSliderFraction(float frac) {
                int raw = 16 + Math.round(frac * 112.0F);
                draft.tileEntityRenderDistance = clamp(16 + Math.round((raw - 16) / 8.0F) * 8, 16, 128);
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -8 : 8;
                int next = draft.tileEntityRenderDistance + step;
                if (next > 128) next = 16;
                if (next < 16) next = 128;
                draft.tileEntityRenderDistance = next;
            }
        });
        perf.add(perfGroup2);

        List<SodiumOption> perfGroup3 = new ArrayList<SodiumOption>();
        perfGroup3.add(new SodiumOption("maliopt.option.entity_occlusion.name", "maliopt.option.entity_occlusion.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.HIGH, false) {
            @Override
            public boolean isModified() {
                return draft.entityOcclusionEnabled != MaliOptConfig.entityOcclusionEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.entityOcclusionEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.entityOcclusionEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.entityOcclusionEnabled = !draft.entityOcclusionEnabled;
            }
        });

        perfGroup3.add(new SodiumOption("maliopt.option.tile_entity_occlusion.name", "maliopt.option.tile_entity_occlusion.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.tileEntityOcclusionEnabled != MaliOptConfig.tileEntityOcclusionEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.tileEntityOcclusionEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.tileEntityOcclusionEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.tileEntityOcclusionEnabled = !draft.tileEntityOcclusionEnabled;
            }
        });

        perfGroup3.add(new SodiumOption("maliopt.option.occlusion_cache_ticks.name", "maliopt.option.occlusion_cache_ticks.desc",
                SodiumOption.ControlType.SLIDER, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.occlusionCacheTicks != MaliOptConfig.occlusionCacheTicks;
            }

            @Override
            public String getValueText() {
                return LangHelper.translate("maliopt.value.ticks", Integer.valueOf(draft.occlusionCacheTicks));
            }

            @Override
            public float getSliderFraction() {
                return (float) (draft.occlusionCacheTicks - 2) / 2.0F;
            }

            @Override
            public void setSliderFraction(float frac) {
                draft.occlusionCacheTicks = clamp(2 + Math.round(frac * 2.0F), 2, 4);
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -1 : 1;
                int next = draft.occlusionCacheTicks + step;
                if (next > 4) next = 2;
                if (next < 2) next = 4;
                draft.occlusionCacheTicks = next;
            }
        });
        perf.add(perfGroup3);

        List<SodiumOption> perfGroup4 = new ArrayList<SodiumOption>();
        perfGroup4.add(new SodiumOption("maliopt.option.particle_limit_enabled.name", "maliopt.option.particle_limit_enabled.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.particleLimitEnabled != MaliOptConfig.particleLimitEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.particleLimitEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.particleLimitEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.particleLimitEnabled = !draft.particleLimitEnabled;
            }
        });

        perfGroup4.add(new SodiumOption("maliopt.option.max_particles.name", "maliopt.option.max_particles.desc",
                SodiumOption.ControlType.SLIDER, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.maxParticles != MaliOptConfig.maxParticles;
            }

            @Override
            public String getValueText() {
                return String.valueOf(draft.maxParticles);
            }

            @Override
            public float getSliderFraction() {
                return (float) (draft.maxParticles - 50) / (float) (2000 - 50);
            }

            @Override
            public void setSliderFraction(float frac) {
                int raw = 50 + Math.round(frac * 1950.0F);
                draft.maxParticles = clamp(50 + Math.round((raw - 50) / 50.0F) * 50, 50, 2000);
            }

            @Override
            public void onClick(int btn) {
                int step = (btn == 1) ? -50 : 50;
                int next = draft.maxParticles + step;
                if (next > 2000) next = 50;
                if (next < 50) next = 2000;
                draft.maxParticles = next;
            }
        });

        perfGroup4.add(new SodiumOption("maliopt.option.disable_rain_particles.name", "maliopt.option.disable_rain_particles.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.disableRainParticles != MaliOptConfig.disableRainParticles;
            }

            @Override
            public boolean getToggleState() {
                return draft.disableRainParticles;
            }

            @Override
            public String getValueText() {
                return onOff(draft.disableRainParticles);
            }

            @Override
            public void onClick(int btn) {
                draft.disableRainParticles = !draft.disableRainParticles;
            }
        });

        perfGroup4.add(new SodiumOption("maliopt.option.disable_block_break_particles.name", "maliopt.option.disable_block_break_particles.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.disableBlockBreakParticles != MaliOptConfig.disableBlockBreakParticles;
            }

            @Override
            public boolean getToggleState() {
                return draft.disableBlockBreakParticles;
            }

            @Override
            public String getValueText() {
                return onOff(draft.disableBlockBreakParticles);
            }

            @Override
            public void onClick(int btn) {
                draft.disableBlockBreakParticles = !draft.disableBlockBreakParticles;
            }
        });

        perfGroup4.add(new SodiumOption("maliopt.option.disable_smoke_fire_particles.name", "maliopt.option.disable_smoke_fire_particles.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.MEDIUM, false) {
            @Override
            public boolean isModified() {
                return draft.disableSmokeFireParticles != MaliOptConfig.disableSmokeFireParticles;
            }

            @Override
            public boolean getToggleState() {
                return draft.disableSmokeFireParticles;
            }

            @Override
            public String getValueText() {
                return onOff(draft.disableSmokeFireParticles);
            }

            @Override
            public void onClick(int btn) {
                draft.disableSmokeFireParticles = !draft.disableSmokeFireParticles;
            }
        });
        perf.add(perfGroup4);
        this.tabGroups.add(perf);

        // ============================================================
        // TAB 4: ADVANCED
        // ============================================================
        List<List<SodiumOption>> advanced = new ArrayList<List<SodiumOption>>();

        List<SodiumOption> advGroup1 = new ArrayList<SodiumOption>();
        advGroup1.add(new SodiumOption("maliopt.option.show_fps_overlay.name", "maliopt.option.show_fps_overlay.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.LOW, false) {
            @Override
            public boolean isModified() {
                return draft.showFpsOverlay != MaliOptConfig.showFpsOverlay;
            }

            @Override
            public boolean getToggleState() {
                return draft.showFpsOverlay;
            }

            @Override
            public String getValueText() {
                return onOff(draft.showFpsOverlay);
            }

            @Override
            public void onClick(int btn) {
                draft.showFpsOverlay = !draft.showFpsOverlay;
            }
        });
        advanced.add(advGroup1);

        List<SodiumOption> advGroup2 = new ArrayList<SodiumOption>();
        advGroup2.add(new SodiumOption("maliopt.option.master_optimization.name", "maliopt.option.master_optimization.desc",
                SodiumOption.ControlType.TOGGLE, SodiumOption.Impact.VERY_HIGH, true) {
            @Override
            public boolean isModified() {
                return draft.masterOptimizationEnabled != MaliOptConfig.masterOptimizationEnabled;
            }

            @Override
            public boolean getToggleState() {
                return draft.masterOptimizationEnabled;
            }

            @Override
            public String getValueText() {
                return onOff(draft.masterOptimizationEnabled);
            }

            @Override
            public void onClick(int btn) {
                draft.masterOptimizationEnabled = !draft.masterOptimizationEnabled;
            }
        });

        advGroup2.add(new SodiumOption("maliopt.option.reset_defaults.name", "maliopt.option.reset_defaults.desc",
                SodiumOption.ControlType.ACTION, SodiumOption.Impact.LOW, true) {
            @Override
            public boolean isModified() {
                return false;
            }

            @Override
            public String getValueText() {
                return LangHelper.translate("maliopt.button.reset_action");
            }

            @Override
            public void onClick(int btn) {
                draft.loadModDefaults();
            }
        });
        advanced.add(advGroup2);
        this.tabGroups.add(advanced);
    }

    private void playClickSound() {
        try {
            if (this.mc != null && this.mc.sndManager != null) {
                this.mc.sndManager.playSoundFX("random.click", 1.0F, 1.0F);
            }
        } catch (Throwable ignored) {
            // Audio device optional
        }
    }

    private static void drawOutline(int x, int y, int w, int h, int color) {
        drawRect(x, y, x + w, y + 1, color);
        drawRect(x, y + h - 1, x + w, y + h, color);
        drawRect(x, y + 1, x + 1, y + h - 1, color);
        drawRect(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private static boolean hit(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int clamp(int v, int min, int max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    private static String onOff(boolean value) {
        return LangHelper.translate(value ? "maliopt.value.on" : "maliopt.value.off");
    }

    private static int indexOfAnimInterval(int val) {
        for (int i = 0; i < MaliOptConfig.ANIM_INTERVAL_VALUES.length; i++) {
            if (MaliOptConfig.ANIM_INTERVAL_VALUES[i] == val) {
                return i;
            }
        }
        return 2; // 3 ticks
    }

    /**
     * Measures text with FontRenderer.getStringWidth and truncates with "..." if it exceeds maxWidth
     * so longer Vietnamese labels never collide with controls.
     */
    private static String trimWithEllipsis(FontRenderer fr, String text, int maxWidth) {
        if (text == null || fr == null || maxWidth <= 0) {
            return "";
        }
        if (fr.getStringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellW = fr.getStringWidth(ellipsis);
        if (maxWidth <= ellW) {
            return fr.trimStringToWidth(text, maxWidth);
        }
        return fr.trimStringToWidth(text, maxWidth - ellW) + ellipsis;
    }

    /**
     * Mutable snapshot of pending changes before the user clicks Apply.
     */
    private static final class PendingState {
        // Vanilla GameSettings
        int renderDistance;
        float gammaSetting;
        int limitFramerate;
        boolean enableVsync;
        int guiScale;
        boolean viewBobbing;
        boolean fullScreen;
        boolean fancyGraphics;
        int ambientOcclusion;
        boolean clouds;
        int particleSetting;

        // MaliOptConfig
        boolean masterOptimizationEnabled;
        boolean showFpsOverlay;
        boolean smartAnimationsEnabled;
        int animIntervalTicks;
        boolean animWater;
        boolean animLava;
        boolean animFire;
        boolean animPortal;
        boolean animClockCompass;
        boolean animOther;
        boolean entityLimitEnabled;
        int entityRenderDistance;
        boolean tileEntityLimitEnabled;
        int tileEntityRenderDistance;
        boolean particleLimitEnabled;
        int maxParticles;
        boolean disableRainParticles;
        boolean disableBlockBreakParticles;
        boolean disableSmokeFireParticles;
        boolean entityShadowsEnabled;
        boolean chunkBudgetEnabled;
        int chunkUpdateBudget;
        boolean cullLeavesEnabled;
        boolean entityOcclusionEnabled;
        boolean tileEntityOcclusionEnabled;
        int occlusionCacheTicks;

        void captureFromLive(GameSettings gs) {
            this.renderDistance = gs.renderDistance;
            this.gammaSetting = Math.max(0.0F, Math.min(1.0F, gs.gammaSetting));
            this.limitFramerate = gs.limitFramerate;
            this.enableVsync = gs.enableVsync;
            this.guiScale = gs.guiScale;
            this.viewBobbing = gs.viewBobbing;
            this.fullScreen = gs.fullScreen;
            this.fancyGraphics = gs.fancyGraphics;
            this.ambientOcclusion = gs.ambientOcclusion;
            this.clouds = gs.clouds;
            this.particleSetting = gs.particleSetting;

            this.masterOptimizationEnabled = MaliOptConfig.masterOptimizationEnabled;
            this.showFpsOverlay = MaliOptConfig.showFpsOverlay;
            this.smartAnimationsEnabled = MaliOptConfig.smartAnimationsEnabled;
            this.animIntervalTicks = MaliOptConfig.animIntervalTicks;
            this.animWater = MaliOptConfig.animWater;
            this.animLava = MaliOptConfig.animLava;
            this.animFire = MaliOptConfig.animFire;
            this.animPortal = MaliOptConfig.animPortal;
            this.animClockCompass = MaliOptConfig.animClockCompass;
            this.animOther = MaliOptConfig.animOther;
            this.entityLimitEnabled = MaliOptConfig.entityLimitEnabled;
            this.entityRenderDistance = MaliOptConfig.entityRenderDistance;
            this.tileEntityLimitEnabled = MaliOptConfig.tileEntityLimitEnabled;
            this.tileEntityRenderDistance = MaliOptConfig.tileEntityRenderDistance;
            this.particleLimitEnabled = MaliOptConfig.particleLimitEnabled;
            this.maxParticles = MaliOptConfig.maxParticles;
            this.disableRainParticles = MaliOptConfig.disableRainParticles;
            this.disableBlockBreakParticles = MaliOptConfig.disableBlockBreakParticles;
            this.disableSmokeFireParticles = MaliOptConfig.disableSmokeFireParticles;
            this.entityShadowsEnabled = MaliOptConfig.entityShadowsEnabled;
            this.chunkBudgetEnabled = MaliOptConfig.chunkBudgetEnabled;
            this.chunkUpdateBudget = MaliOptConfig.chunkUpdateBudget;
            this.cullLeavesEnabled = MaliOptConfig.cullLeavesEnabled;
            this.entityOcclusionEnabled = MaliOptConfig.entityOcclusionEnabled;
            this.tileEntityOcclusionEnabled = MaliOptConfig.tileEntityOcclusionEnabled;
            this.occlusionCacheTicks = MaliOptConfig.occlusionCacheTicks;
        }

        void loadModDefaults() {
            this.masterOptimizationEnabled = true;
            this.showFpsOverlay = false;
            this.smartAnimationsEnabled = true;
            this.animIntervalTicks = 3;
            this.animWater = true;
            this.animLava = true;
            this.animFire = true;
            this.animPortal = true;
            this.animClockCompass = true;
            this.animOther = true;
            this.entityLimitEnabled = true;
            this.entityRenderDistance = 48;
            this.tileEntityLimitEnabled = true;
            this.tileEntityRenderDistance = 48;
            this.particleLimitEnabled = true;
            this.maxParticles = 300;
            this.disableRainParticles = true;
            this.disableBlockBreakParticles = false;
            this.disableSmokeFireParticles = false;
            this.entityShadowsEnabled = false;
            this.chunkBudgetEnabled = true;
            this.chunkUpdateBudget = 2;
            this.cullLeavesEnabled = true;
            this.entityOcclusionEnabled = true;
            this.tileEntityOcclusionEnabled = true;
            this.occlusionCacheTicks = 3;
        }

        boolean hasChanges(GameSettings gs) {
            return this.renderDistance != gs.renderDistance
                    || Math.abs(this.gammaSetting - gs.gammaSetting) > 0.005F
                    || this.limitFramerate != gs.limitFramerate
                    || this.enableVsync != gs.enableVsync
                    || this.guiScale != gs.guiScale
                    || this.viewBobbing != gs.viewBobbing
                    || this.fullScreen != gs.fullScreen
                    || this.fancyGraphics != gs.fancyGraphics
                    || this.ambientOcclusion != gs.ambientOcclusion
                    || this.clouds != gs.clouds
                    || this.particleSetting != gs.particleSetting
                    || this.masterOptimizationEnabled != MaliOptConfig.masterOptimizationEnabled
                    || this.showFpsOverlay != MaliOptConfig.showFpsOverlay
                    || this.smartAnimationsEnabled != MaliOptConfig.smartAnimationsEnabled
                    || this.animIntervalTicks != MaliOptConfig.animIntervalTicks
                    || this.animWater != MaliOptConfig.animWater
                    || this.animLava != MaliOptConfig.animLava
                    || this.animFire != MaliOptConfig.animFire
                    || this.animPortal != MaliOptConfig.animPortal
                    || this.animClockCompass != MaliOptConfig.animClockCompass
                    || this.animOther != MaliOptConfig.animOther
                    || this.entityLimitEnabled != MaliOptConfig.entityLimitEnabled
                    || this.entityRenderDistance != MaliOptConfig.entityRenderDistance
                    || this.tileEntityLimitEnabled != MaliOptConfig.tileEntityLimitEnabled
                    || this.tileEntityRenderDistance != MaliOptConfig.tileEntityRenderDistance
                    || this.particleLimitEnabled != MaliOptConfig.particleLimitEnabled
                    || this.maxParticles != MaliOptConfig.maxParticles
                    || this.disableRainParticles != MaliOptConfig.disableRainParticles
                    || this.disableBlockBreakParticles != MaliOptConfig.disableBlockBreakParticles
                    || this.disableSmokeFireParticles != MaliOptConfig.disableSmokeFireParticles
                    || this.entityShadowsEnabled != MaliOptConfig.entityShadowsEnabled
                    || this.chunkBudgetEnabled != MaliOptConfig.chunkBudgetEnabled
                    || this.chunkUpdateBudget != MaliOptConfig.chunkUpdateBudget
                    || this.cullLeavesEnabled != MaliOptConfig.cullLeavesEnabled
                    || this.entityOcclusionEnabled != MaliOptConfig.entityOcclusionEnabled
                    || this.tileEntityOcclusionEnabled != MaliOptConfig.tileEntityOcclusionEnabled
                    || this.occlusionCacheTicks != MaliOptConfig.occlusionCacheTicks;
        }
    }
}
