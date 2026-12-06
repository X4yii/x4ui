package com.x4yi.x4ui.client.gui.utils;

import com.x4yi.x4ui.client.gui.ScreenRegistry;
import com.x4yi.x4ui.client.gui.base.GuiBaseContainer;
import com.x4yi.x4ui.client.gui.base.GuiBaseScreen;
import com.x4yi.x4ui.client.gui.component.GuiButton;
import com.x4yi.x4ui.client.gui.component.GuiLabel;
import com.x4yi.x4ui.client.gui.component.GuiPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.inventory.Container;
import net.minecraft.nbt.NBTTagCompound;

import java.io.IOException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class GuiBuilder {
    @FunctionalInterface
    public interface KeyPressHandler {
        boolean onKeyPress(GuiBaseScreen screen, char typedChar, int keyCode);
    }

    @FunctionalInterface
    public interface MouseClickHandler {
        boolean onMouseClick(GuiBaseScreen screen, int mouseX, int mouseY, int mouseButton);
    }

    private GuiBuilder() {}

    public static ScreenBuilder screen(String title) {
        return new ScreenBuilder(title);
    }

    public static ScreenBuilder classicScreen(String title) {
        return new ScreenBuilder(title).theme(ClassicTheme.INSTANCE).backdrop(ScreenBackdrop.VANILLA_GRADIENT);
    }

    public static ContainerBuilder container(Container container, String title) {
        return new ContainerBuilder(container, title);
    }

    public static ContainerBuilder classicContainer(Container container, String title) {
        return new ContainerBuilder(container, title).theme(ClassicTheme.INSTANCE).backdrop(ScreenBackdrop.VANILLA_GRADIENT);
    }

    public static void register(String screenId, Function<NBTTagCompound, GuiBaseScreen> factory) {
        if (screenId == null || factory == null) return;
        ScreenRegistry.registerScreen(screenId, factory);
    }

    public static GuiBaseScreen modal(String title, int maxWidth, int maxHeight, Consumer<GuiPanel> bodyBuilder) {
        return screen(title)
                .window(maxWidth, maxHeight)
                .onInit((s, root) -> {
                    int textColor = root.getTheme() != null ? root.getTheme().getTextColor() : 0xFFFFFFFF;
                    GuiPanel header = GuiPanel.row(UIConstants.WINDOW_CARD_GAP);
                    header.add(GuiLabel.of(title != null ? title : "", textColor));
                    header.add(GuiPanel.spacer());
                    header.add(GuiButton.of(20, 20, "X", s::closeScreen));
                    root.addChild(header);
                    if (bodyBuilder != null) {
                        bodyBuilder.accept(root);
                    }
                })
                .open();
    }

    public static void open(GuiBaseScreen screen) {
        if (screen == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null) {
            mc.displayGuiScreen(screen);
        }
    }

    public static void close() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null) {
            if (mc.currentScreen instanceof GuiBaseScreen) {
                ((GuiBaseScreen) mc.currentScreen).closeScreen();
            } else {
                mc.displayGuiScreen(null);
            }
        }
    }

    public static final class ScreenBuilder {
        private final String title;
        private GuiScreen parentScreen;
        private boolean hasExplicitParent = false;
        private int windowMaxWidth = 0;
        private int windowMaxHeight = 0;
        private boolean dimBackground = true;
        private Integer dimColor = null;
        private ScreenBackdrop backdrop = ScreenBackdrop.THEME_DEFAULT;
        private boolean animateOpen = false;
        private boolean escCloses = true;
        private boolean pauseGame = false;
        private String channelId = null;
        private ITheme theme;
        private BiConsumer<GuiBaseScreen, GuiPanel> onInit;
        private Consumer<GuiBaseScreen> onTick;
        private BiConsumer<Integer, Integer> onResize;
        private KeyPressHandler onKeyPress;
        private MouseClickHandler onMouseClick;
        private Runnable onClose;

        private ScreenBuilder(String title) {
            this.title = title != null ? title : "";
        }

        public ScreenBuilder parent(GuiBaseScreen parentScreen) {
            this.parentScreen = parentScreen;
            this.hasExplicitParent = true;
            return this;
        }

        public ScreenBuilder noParent() {
            this.parentScreen = null;
            this.hasExplicitParent = true;
            return this;
        }

        public ScreenBuilder window(int maxWidth, int maxHeight) {
            this.windowMaxWidth = maxWidth;
            this.windowMaxHeight = maxHeight;
            return this;
        }

        public ScreenBuilder dimBackground(boolean dimBackground) {
            this.dimBackground = dimBackground;
            return this;
        }

        public ScreenBuilder dimColor(int argb) {
            this.dimColor = argb;
            return this;
        }

        public ScreenBuilder backdrop(ScreenBackdrop backdrop) {
            this.backdrop = backdrop != null ? backdrop : ScreenBackdrop.THEME_DEFAULT;
            return this;
        }

        public ScreenBuilder animateOpen(boolean animateOpen) {
            this.animateOpen = animateOpen;
            return this;
        }

        public ScreenBuilder escCloses(boolean escCloses) {
            this.escCloses = escCloses;
            return this;
        }

        public ScreenBuilder pauseGame(boolean pauseGame) {
            this.pauseGame = pauseGame;
            return this;
        }

        public ScreenBuilder bindChannel(String channelId) {
            this.channelId = channelId;
            return this;
        }

        public ScreenBuilder theme(ITheme theme) {
            this.theme = theme;
            return this;
        }

        public ScreenBuilder onInit(BiConsumer<GuiBaseScreen, GuiPanel> onInit) {
            this.onInit = onInit;
            return this;
        }

        public ScreenBuilder onTick(Consumer<GuiBaseScreen> onTick) {
            this.onTick = onTick;
            return this;
        }

        public ScreenBuilder onResize(BiConsumer<Integer, Integer> onResize) {
            this.onResize = onResize;
            return this;
        }

        public ScreenBuilder onKeyPress(KeyPressHandler onKeyPress) {
            this.onKeyPress = onKeyPress;
            return this;
        }

        public ScreenBuilder onMouseClick(MouseClickHandler onMouseClick) {
            this.onMouseClick = onMouseClick;
            return this;
        }

        public ScreenBuilder onClose(Runnable onClose) {
            this.onClose = onClose;
            return this;
        }

        public GuiBaseScreen build() {
            final GuiScreen resolvedParent = parentScreen;
            final int wMax = windowMaxWidth;
            final int hMax = windowMaxHeight;
            final boolean dim = dimBackground;
            final Integer customDimColor = dimColor;
            final ScreenBackdrop selectedBackdrop = backdrop;
            final boolean anim = animateOpen;
            final boolean allowEsc = escCloses;
            final boolean pauses = pauseGame;
            final String ch = channelId;
            final ITheme customTheme = theme;
            final BiConsumer<GuiBaseScreen, GuiPanel> initCb = onInit;
            final Consumer<GuiBaseScreen> tickCb = onTick;
            final BiConsumer<Integer, Integer> resizeCb = onResize;
            final KeyPressHandler keyCb = onKeyPress;
            final MouseClickHandler mouseCb = onMouseClick;
            final Runnable closeCb = onClose;

            GuiBaseScreen screen = new GuiBaseScreen(resolvedParent, title) {
                @Override
                protected void initComponents() {
                    if (customTheme != null) setTheme(customTheme);
                    if (ch != null && !ch.isEmpty()) bindChannel(ch);
                    GuiPanel container = wMax > 0 ? createCenteredWindow(wMax, hMax) : getRootPanel();
                    if (initCb != null) initCb.accept(this, container);
                }

                @Override
                protected void onScreenTick() {
                    if (tickCb != null) tickCb.accept(this);
                }

                @Override
                protected void onScreenResize(int newWidth, int newHeight) {
                    super.onScreenResize(newWidth, newHeight);
                    if (resizeCb != null) resizeCb.accept(newWidth, newHeight);
                }

                @Override
                protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
                    if (mouseCb != null && mouseCb.onMouseClick(this, mouseX, mouseY, mouseButton)) return;
                    super.mouseClicked(mouseX, mouseY, mouseButton);
                }

                @Override
                protected void keyTyped(char typedChar, int keyCode) throws IOException {
                    if (keyCb != null && keyCb.onKeyPress(this, typedChar, keyCode)) return;
                    super.keyTyped(typedChar, keyCode);
                }

                @Override public boolean doesGuiPauseGame() { return pauses; }

                @Override
                public void onGuiClosed() {
                    super.onGuiClosed();
                    if (closeCb != null) closeCb.run();
                }
            };
            screen.setDimBackground(dim);
            if (customDimColor != null) screen.setDimColor(customDimColor);
            screen.setBackdrop(selectedBackdrop);
            screen.setEscCloses(allowEsc);
            screen.setAnimateOpen(anim);
            return screen;
        }

        public GuiBaseScreen open() {
            GuiBaseScreen screen = build();
            if (!hasExplicitParent) {
                Minecraft mc = Minecraft.getMinecraft();
                if (mc != null) screen.setParentScreen(mc.currentScreen);
            }
            GuiBuilder.open(screen);
            return screen;
        }
    }

    public static final class ContainerBuilder {
        private final Container container;
        private final String title;
        private int xSize = 176;
        private int ySize = 166;
        private boolean dimBackground = true;
        private Integer dimColor = null;
        private ScreenBackdrop backdrop = ScreenBackdrop.THEME_DEFAULT;
        private boolean animateOpen = false;
        private String channelId = null;
        private ITheme theme;
        private BiConsumer<GuiBaseContainer, GuiPanel> onInit;
        private Consumer<GuiBaseContainer> onTick;
        private BiConsumer<Integer, Integer> onResize;
        private Runnable onClose;

        private ContainerBuilder(Container container, String title) {
            this.container = container;
            this.title = title != null ? title : "";
        }

        public ContainerBuilder size(int xSize, int ySize) {
            this.xSize = Math.max(1, xSize);
            this.ySize = Math.max(1, ySize);
            return this;
        }

        public ContainerBuilder dimBackground(boolean dimBackground) { this.dimBackground = dimBackground; return this; }
        public ContainerBuilder dimColor(int argb) { this.dimColor = argb; return this; }
        public ContainerBuilder backdrop(ScreenBackdrop backdrop) { this.backdrop = backdrop != null ? backdrop : ScreenBackdrop.THEME_DEFAULT; return this; }
        public ContainerBuilder animateOpen(boolean animateOpen) { this.animateOpen = animateOpen; return this; }
        public ContainerBuilder bindChannel(String channelId) { this.channelId = channelId; return this; }
        public ContainerBuilder theme(ITheme theme) { this.theme = theme; return this; }
        public ContainerBuilder onInit(BiConsumer<GuiBaseContainer, GuiPanel> onInit) { this.onInit = onInit; return this; }
        public ContainerBuilder onTick(Consumer<GuiBaseContainer> onTick) { this.onTick = onTick; return this; }
        public ContainerBuilder onResize(BiConsumer<Integer, Integer> onResize) { this.onResize = onResize; return this; }
        public ContainerBuilder onClose(Runnable onClose) { this.onClose = onClose; return this; }

        public GuiBaseContainer build() {
            final int w = xSize;
            final int h = ySize;
            final boolean dim = dimBackground;
            final Integer customDimColor = dimColor;
            final ScreenBackdrop selectedBackdrop = backdrop;
            final boolean anim = animateOpen;
            final String ch = channelId;
            final ITheme customTheme = theme;
            final BiConsumer<GuiBaseContainer, GuiPanel> initCb = onInit;
            final Consumer<GuiBaseContainer> tickCb = onTick;
            final BiConsumer<Integer, Integer> resizeCb = onResize;
            final Runnable closeCb = onClose;

            GuiBaseContainer gui = new GuiBaseContainer(container) {
                private GuiPanel windowPanel;

                {
                    this.xSize = w;
                    this.ySize = h;
                }

                @Override
                protected void initComponents() {
                    if (customTheme != null) setTheme(customTheme);
                    if (ch != null && !ch.isEmpty()) bindChannel(ch);
                    if (rootPanel != null) {
                        rootPanel.setBackgroundColor(0);
                    }
                    windowPanel = new GuiPanel(this.guiLeft, this.guiTop, this.xSize, this.ySize);
                    windowPanel.withThemedCard(true);
                    if (customTheme != null) windowPanel.setTheme(customTheme);
                    if (!title.isEmpty()) {
                        int titleColor = windowPanel.getTheme() != null ? windowPanel.getTheme().getTextColor() : 0xFF404040;
                        windowPanel.addChild(new GuiLabel(8, 6, title, titleColor));
                    }
                    addComponent(windowPanel);
                    if (initCb != null) initCb.accept(this, windowPanel);
                }

                @Override
                protected void onScreenTick() {
                    if (tickCb != null) tickCb.accept(this);
                }

                @Override
                protected void onScreenResize(int newWidth, int newHeight) {
                    super.onScreenResize(newWidth, newHeight);
                    if (windowPanel != null) {
                        windowPanel.setX(this.guiLeft);
                        windowPanel.setY(this.guiTop);
                    }
                    if (resizeCb != null) resizeCb.accept(newWidth, newHeight);
                }

                @Override
                protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
                    if (windowPanel != null && (windowPanel.getX() != this.guiLeft || windowPanel.getY() != this.guiTop)) {
                        windowPanel.setX(this.guiLeft);
                        windowPanel.setY(this.guiTop);
                    }
                    super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
                }

                @Override
                public void onGuiClosed() {
                    super.onGuiClosed();
                    if (closeCb != null) closeCb.run();
                }
            };
            gui.setDimBackground(dim);
            if (customDimColor != null) gui.setDimColor(customDimColor);
            gui.setBackdrop(selectedBackdrop);
            gui.setAnimateOpen(anim);
            return gui;
        }
    }
}
