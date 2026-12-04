package com.maliopt.gui;

import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.OcclusionCuller;
import net.minecraft.src.GuiButton;
import net.minecraft.src.GuiScreen;

/**
 * Multi-page in-game configuration screen for MaliOptBTW.
 * Accessible directly from Video Settings; saves immediately on every change.
 */
public class GuiMaliOptSettings extends GuiScreen {
    private static final int TOTAL_PAGES = 3;

    // Navigation & Footer IDs
    private static final int ID_PREV_PAGE = 900;
    private static final int ID_NEXT_PAGE = 901;
    private static final int ID_RESET = 902;
    private static final int ID_DONE = 903;

    // Page 1: Smart Animations, Cull Leaves & Shadows
    private static final int ID_SMART_ANIM = 100;
    private static final int ID_ANIM_INTERVAL = 101;
    private static final int ID_ANIM_WATER = 102;
    private static final int ID_ANIM_LAVA = 103;
    private static final int ID_ANIM_FIRE = 104;
    private static final int ID_ANIM_PORTAL = 105;
    private static final int ID_ANIM_CLOCK_COMPASS = 106;
    private static final int ID_ANIM_OTHER = 107;
    private static final int ID_CULL_LEAVES = 108;
    private static final int ID_ENTITY_SHADOWS = 109;

    // Page 2: Entity/TileEntity Limits, Chunk Budget & Occlusion
    private static final int ID_ENTITY_LIMIT = 200;
    private static final int ID_ENTITY_DIST = 201;
    private static final int ID_TE_LIMIT = 202;
    private static final int ID_TE_DIST = 203;
    private static final int ID_CHUNK_BUDGET_TOGGLE = 204;
    private static final int ID_CHUNK_BUDGET_VAL = 205;
    private static final int ID_ENTITY_OCCLUSION = 206;
    private static final int ID_TE_OCCLUSION = 207;
    private static final int ID_OCCLUSION_CACHE = 208;

    // Page 3: Particle Controls
    private static final int ID_PARTICLE_LIMIT = 300;
    private static final int ID_MAX_PARTICLES = 301;
    private static final int ID_DISABLE_RAIN_FX = 302;
    private static final int ID_DISABLE_BREAK_FX = 303;
    private static final int ID_DISABLE_SMOKE_FX = 304;

    private final GuiScreen parentScreen;
    private int currentPage = 0;

    public GuiMaliOptSettings(GuiScreen parentScreen) {
        this.parentScreen = parentScreen;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void initGui() {
        MaliOptConfig.ensureLoaded();
        this.buttonList.clear();

        int leftX = this.width / 2 - 155;
        int rightX = this.width / 2 + 5;
        int startY = 36;
        int rowStep = 24;

        if (this.currentPage == 0) {
            this.buttonList.add(new GuiButton(ID_SMART_ANIM, leftX, startY, 150, 20,
                    labelToggle("Smart Animations", MaliOptConfig.smartAnimationsEnabled)));
            this.buttonList.add(new GuiButton(ID_ANIM_INTERVAL, rightX, startY, 150, 20,
                    "Anim Interval: " + MaliOptConfig.animIntervalTicks + "t"));

            this.buttonList.add(new GuiButton(ID_ANIM_WATER, leftX, startY + rowStep, 150, 20,
                    labelToggle("Anim: Water", MaliOptConfig.animWater)));
            this.buttonList.add(new GuiButton(ID_ANIM_LAVA, rightX, startY + rowStep, 150, 20,
                    labelToggle("Anim: Lava", MaliOptConfig.animLava)));

            this.buttonList.add(new GuiButton(ID_ANIM_FIRE, leftX, startY + rowStep * 2, 150, 20,
                    labelToggle("Anim: Fire/Campfire", MaliOptConfig.animFire)));
            this.buttonList.add(new GuiButton(ID_ANIM_PORTAL, rightX, startY + rowStep * 2, 150, 20,
                    labelToggle("Anim: Portal", MaliOptConfig.animPortal)));

            this.buttonList.add(new GuiButton(ID_ANIM_CLOCK_COMPASS, leftX, startY + rowStep * 3, 150, 20,
                    labelToggle("Anim: Clock/Compass", MaliOptConfig.animClockCompass)));
            this.buttonList.add(new GuiButton(ID_ANIM_OTHER, rightX, startY + rowStep * 3, 150, 20,
                    labelToggle("Anim: Other (BTW)", MaliOptConfig.animOther)));

            this.buttonList.add(new GuiButton(ID_CULL_LEAVES, leftX, startY + rowStep * 4, 150, 20,
                    labelToggle("Cull Leaves", MaliOptConfig.cullLeavesEnabled)));
            this.buttonList.add(new GuiButton(ID_ENTITY_SHADOWS, rightX, startY + rowStep * 4, 150, 20,
                    labelToggle("Entity Shadows", MaliOptConfig.entityShadowsEnabled)));
        } else if (this.currentPage == 1) {
            this.buttonList.add(new GuiButton(ID_ENTITY_LIMIT, leftX, startY, 150, 20,
                    labelToggle("Entity Dist Limit", MaliOptConfig.entityLimitEnabled)));
            this.buttonList.add(new GuiMaliOptSlider(ID_ENTITY_DIST, rightX, startY, 150, 20,
                    16, 128, 8, MaliOptConfig.entityRenderDistance, new GuiMaliOptSlider.ValueCallback() {
                @Override
                public void onValueChanged(int value) {
                    MaliOptConfig.entityRenderDistance = value;
                    MaliOptConfig.save();
                }

                @Override
                public String formatLabel(int value) {
                    return "Entity Dist: " + value + " blk";
                }
            }));

            this.buttonList.add(new GuiButton(ID_TE_LIMIT, leftX, startY + rowStep, 150, 20,
                    labelToggle("TileEntity Limit", MaliOptConfig.tileEntityLimitEnabled)));
            this.buttonList.add(new GuiMaliOptSlider(ID_TE_DIST, rightX, startY + rowStep, 150, 20,
                    16, 128, 8, MaliOptConfig.tileEntityRenderDistance, new GuiMaliOptSlider.ValueCallback() {
                @Override
                public void onValueChanged(int value) {
                    MaliOptConfig.tileEntityRenderDistance = value;
                    MaliOptConfig.save();
                }

                @Override
                public String formatLabel(int value) {
                    return "TileEntity Dist: " + value + " blk";
                }
            }));

            this.buttonList.add(new GuiButton(ID_CHUNK_BUDGET_TOGGLE, leftX, startY + rowStep * 2, 150, 20,
                    labelToggle("Chunk Budget", MaliOptConfig.chunkBudgetEnabled)));
            this.buttonList.add(new GuiMaliOptSlider(ID_CHUNK_BUDGET_VAL, rightX, startY + rowStep * 2, 150, 20,
                    0, 8, 1, MaliOptConfig.chunkUpdateBudget, new GuiMaliOptSlider.ValueCallback() {
                @Override
                public void onValueChanged(int value) {
                    MaliOptConfig.chunkUpdateBudget = value;
                    MaliOptConfig.save();
                }

                @Override
                public String formatLabel(int value) {
                    return value == 0 ? "Chunks/Frame: Unlim" : "Chunks/Frame: " + value;
                }
            }));

            this.buttonList.add(new GuiButton(ID_ENTITY_OCCLUSION, leftX, startY + rowStep * 3, 150, 20,
                    labelToggle("Entity Occlusion", MaliOptConfig.entityOcclusionEnabled)));
            this.buttonList.add(new GuiButton(ID_TE_OCCLUSION, rightX, startY + rowStep * 3, 150, 20,
                    labelToggle("TileEntity Occlusion", MaliOptConfig.tileEntityOcclusionEnabled)));

            this.buttonList.add(new GuiMaliOptSlider(ID_OCCLUSION_CACHE, leftX, startY + rowStep * 4, 310, 20,
                    2, 4, 1, MaliOptConfig.occlusionCacheTicks, new GuiMaliOptSlider.ValueCallback() {
                @Override
                public void onValueChanged(int value) {
                    MaliOptConfig.occlusionCacheTicks = value;
                    MaliOptConfig.save();
                }

                @Override
                public String formatLabel(int value) {
                    return "Occlusion Cache TTL: " + value + " ticks";
                }
            }));
        } else {
            this.buttonList.add(new GuiButton(ID_PARTICLE_LIMIT, leftX, startY, 150, 20,
                    labelToggle("Particle Control", MaliOptConfig.particleLimitEnabled)));
            this.buttonList.add(new GuiMaliOptSlider(ID_MAX_PARTICLES, rightX, startY, 150, 20,
                    50, 2000, 50, MaliOptConfig.maxParticles, new GuiMaliOptSlider.ValueCallback() {
                @Override
                public void onValueChanged(int value) {
                    MaliOptConfig.maxParticles = value;
                    MaliOptConfig.save();
                }

                @Override
                public String formatLabel(int value) {
                    return "Max Particles: " + value;
                }
            }));

            this.buttonList.add(new GuiButton(ID_DISABLE_RAIN_FX, leftX, startY + rowStep, 150, 20,
                    labelToggle("No Rain Splash", MaliOptConfig.disableRainParticles)));
            this.buttonList.add(new GuiButton(ID_DISABLE_BREAK_FX, rightX, startY + rowStep, 150, 20,
                    labelToggle("No Block Break FX", MaliOptConfig.disableBlockBreakParticles)));

            this.buttonList.add(new GuiButton(ID_DISABLE_SMOKE_FX, leftX, startY + rowStep * 2, 310, 20,
                    labelToggle("No Smoke / Torch Flame FX", MaliOptConfig.disableSmokeFireParticles)));
        }

        // Pagination row
        int navY = this.height - 52;
        GuiButton prevBtn = new GuiButton(ID_PREV_PAGE, leftX, navY, 100, 20, "< Prev Page");
        prevBtn.enabled = this.currentPage > 0;
        this.buttonList.add(prevBtn);

        GuiButton nextBtn = new GuiButton(ID_NEXT_PAGE, rightX + 50, navY, 100, 20, "Next Page >");
        nextBtn.enabled = this.currentPage < TOTAL_PAGES - 1;
        this.buttonList.add(nextBtn);

        // Footer row: Reset Defaults + Done
        int footerY = this.height - 28;
        this.buttonList.add(new GuiButton(ID_RESET, leftX, footerY, 150, 20, "Reset Defaults"));
        this.buttonList.add(new GuiButton(ID_DONE, rightX, footerY, 150, 20, "Done"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!button.enabled) {
            return;
        }
        switch (button.id) {
            case ID_PREV_PAGE:
                if (this.currentPage > 0) {
                    this.currentPage--;
                    this.initGui();
                }
                break;
            case ID_NEXT_PAGE:
                if (this.currentPage < TOTAL_PAGES - 1) {
                    this.currentPage++;
                    this.initGui();
                }
                break;
            case ID_RESET: {
                boolean prevCullLeaves = MaliOptConfig.cullLeavesEnabled;
                MaliOptConfig.resetDefaults();
                if (prevCullLeaves != MaliOptConfig.cullLeavesEnabled) {
                    reloadChunkRenderers();
                }
                this.initGui();
                break;
            }
            case ID_DONE:
                MaliOptConfig.save();
                this.mc.displayGuiScreen(this.parentScreen);
                break;

            // Page 1
            case ID_SMART_ANIM:
                MaliOptConfig.smartAnimationsEnabled = !MaliOptConfig.smartAnimationsEnabled;
                MaliOptConfig.save();
                button.displayString = labelToggle("Smart Animations", MaliOptConfig.smartAnimationsEnabled);
                break;
            case ID_ANIM_INTERVAL:
                MaliOptConfig.cycleAnimInterval();
                button.displayString = "Anim Interval: " + MaliOptConfig.animIntervalTicks + "t";
                break;
            case ID_ANIM_WATER:
                MaliOptConfig.animWater = !MaliOptConfig.animWater;
                MaliOptConfig.save();
                button.displayString = labelToggle("Anim: Water", MaliOptConfig.animWater);
                break;
            case ID_ANIM_LAVA:
                MaliOptConfig.animLava = !MaliOptConfig.animLava;
                MaliOptConfig.save();
                button.displayString = labelToggle("Anim: Lava", MaliOptConfig.animLava);
                break;
            case ID_ANIM_FIRE:
                MaliOptConfig.animFire = !MaliOptConfig.animFire;
                MaliOptConfig.save();
                button.displayString = labelToggle("Anim: Fire/Campfire", MaliOptConfig.animFire);
                break;
            case ID_ANIM_PORTAL:
                MaliOptConfig.animPortal = !MaliOptConfig.animPortal;
                MaliOptConfig.save();
                button.displayString = labelToggle("Anim: Portal", MaliOptConfig.animPortal);
                break;
            case ID_ANIM_CLOCK_COMPASS:
                MaliOptConfig.animClockCompass = !MaliOptConfig.animClockCompass;
                MaliOptConfig.save();
                button.displayString = labelToggle("Anim: Clock/Compass", MaliOptConfig.animClockCompass);
                break;
            case ID_ANIM_OTHER:
                MaliOptConfig.animOther = !MaliOptConfig.animOther;
                MaliOptConfig.save();
                button.displayString = labelToggle("Anim: Other (BTW)", MaliOptConfig.animOther);
                break;
            case ID_CULL_LEAVES:
                MaliOptConfig.cullLeavesEnabled = !MaliOptConfig.cullLeavesEnabled;
                MaliOptConfig.save();
                button.displayString = labelToggle("Cull Leaves", MaliOptConfig.cullLeavesEnabled);
                reloadChunkRenderers();
                break;
            case ID_ENTITY_SHADOWS:
                MaliOptConfig.entityShadowsEnabled = !MaliOptConfig.entityShadowsEnabled;
                MaliOptConfig.save();
                button.displayString = labelToggle("Entity Shadows", MaliOptConfig.entityShadowsEnabled);
                break;

            // Page 2
            case ID_ENTITY_LIMIT:
                MaliOptConfig.entityLimitEnabled = !MaliOptConfig.entityLimitEnabled;
                MaliOptConfig.save();
                button.displayString = labelToggle("Entity Dist Limit", MaliOptConfig.entityLimitEnabled);
                break;
            case ID_TE_LIMIT:
                MaliOptConfig.tileEntityLimitEnabled = !MaliOptConfig.tileEntityLimitEnabled;
                MaliOptConfig.save();
                button.displayString = labelToggle("TileEntity Limit", MaliOptConfig.tileEntityLimitEnabled);
                break;
            case ID_CHUNK_BUDGET_TOGGLE:
                MaliOptConfig.chunkBudgetEnabled = !MaliOptConfig.chunkBudgetEnabled;
                MaliOptConfig.save();
                button.displayString = labelToggle("Chunk Budget", MaliOptConfig.chunkBudgetEnabled);
                break;
            case ID_ENTITY_OCCLUSION:
                MaliOptConfig.entityOcclusionEnabled = !MaliOptConfig.entityOcclusionEnabled;
                OcclusionCuller.clearCaches();
                MaliOptConfig.save();
                button.displayString = labelToggle("Entity Occlusion", MaliOptConfig.entityOcclusionEnabled);
                break;
            case ID_TE_OCCLUSION:
                MaliOptConfig.tileEntityOcclusionEnabled = !MaliOptConfig.tileEntityOcclusionEnabled;
                OcclusionCuller.clearCaches();
                MaliOptConfig.save();
                button.displayString = labelToggle("TileEntity Occlusion", MaliOptConfig.tileEntityOcclusionEnabled);
                break;

            // Page 3
            case ID_PARTICLE_LIMIT:
                MaliOptConfig.particleLimitEnabled = !MaliOptConfig.particleLimitEnabled;
                MaliOptConfig.save();
                button.displayString = labelToggle("Particle Control", MaliOptConfig.particleLimitEnabled);
                break;
            case ID_DISABLE_RAIN_FX:
                MaliOptConfig.disableRainParticles = !MaliOptConfig.disableRainParticles;
                MaliOptConfig.save();
                button.displayString = labelToggle("No Rain Splash", MaliOptConfig.disableRainParticles);
                break;
            case ID_DISABLE_BREAK_FX:
                MaliOptConfig.disableBlockBreakParticles = !MaliOptConfig.disableBlockBreakParticles;
                MaliOptConfig.save();
                button.displayString = labelToggle("No Block Break FX", MaliOptConfig.disableBlockBreakParticles);
                break;
            case ID_DISABLE_SMOKE_FX:
                MaliOptConfig.disableSmokeFireParticles = !MaliOptConfig.disableSmokeFireParticles;
                MaliOptConfig.save();
                button.displayString = labelToggle("No Smoke / Torch Flame FX", MaliOptConfig.disableSmokeFireParticles);
                break;
            default:
                break;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) {
            MaliOptConfig.save();
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();

        String subtitle;
        if (this.currentPage == 0) {
            subtitle = "MaliOptBTW - Smart Animations & Leaves (1/3)";
        } else if (this.currentPage == 1) {
            subtitle = "MaliOptBTW - Render Limits, Chunks & Occlusion (2/3)";
        } else {
            subtitle = "MaliOptBTW - Particle Controls (3/3)";
        }

        this.drawCenteredString(this.fontRenderer, subtitle, this.width / 2, 14, 0xFFFFFF);
        this.drawCenteredString(this.fontRenderer,
                "Page " + (this.currentPage + 1) + " / " + TOTAL_PAGES,
                this.width / 2, this.height - 46, 0xA0A0A0);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void reloadChunkRenderers() {
        try {
            if (this.mc != null && this.mc.renderGlobal != null && this.mc.theWorld != null) {
                this.mc.renderGlobal.loadRenderers();
            }
        } catch (Throwable t) {
            System.err.println("[MaliOptBTW] Failed to reload renderers: " + t.getMessage());
        }
    }

    private static String labelToggle(String name, boolean enabled) {
        return name + ": " + (enabled ? "ON" : "OFF");
    }
}
