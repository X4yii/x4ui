package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.api.client.gui.IGraphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class GuiMarkdown extends GuiComponent {
    public Consumer<String> onLinkClicked;
    private final Map<String, Integer> anchors = new HashMap<>();
    private final List<MarkdownParser.Node> nodes = new ArrayList<>();
    private String rawText;
    public int textColor = 0xFFE0E0E6;
    public int colorH1 = 0xFF00E5FF;
    public int colorH2 = 0xFF00E676;
    public int colorH3 = 0xFFFFD600;
    private int colorLink = 0xFF29B6F6;
    private int colorCode = 0xFFFFAB40;
    private int colorQuote = 0xFFAAAAAA;
    private int colorSep = 0xFF444450;
    private int lineHeight = 10;
    private int indentWidth = 10;
    private int lastParsedWidth = -1;

    public GuiMarkdown(int x, int y, int width, String text) {
        super(x, y, width, 0);
        this.rawText = text;
        parseAndLayout();
        if (width > 0) {
            parseAndLayout();
        }
    }

    public static GuiMarkdown of(String text) {
        GuiMarkdown md = new GuiMarkdown(0, 0, 0, text);
        md.withPercentWidth(1.0f);
        return md;
    }

    public void setText(String text) {
        this.rawText = text;
        parseAndLayout();
    }

    @Override
    protected void onBoundsChanged() {
        super.onBoundsChanged();
        if (this.width != lastParsedWidth) {
            parseAndLayout();
        }
    }

    public String getRawText() { return this.rawText; }

    @Override
    public GuiMarkdown withFont(IFont font) {
        super.withFont(font);
        parseAndLayout();
        return this;
    }

    @Override
    public GuiMarkdown withFont(String fontName) {
        super.withFont(fontName);
        parseAndLayout();
        return this;
    }

    public int getAnchorY(String id) {
        return anchors.getOrDefault(id, 0);
    }

    private void parseAndLayout() {
        this.lastParsedWidth = this.width;
        nodes.clear();
        anchors.clear();
        IFont font = getFont();
        this.lineHeight = Math.max(10, font.getHeight() + 2);
        MarkdownParser.Palette palette = new MarkdownParser.Palette(textColor, colorH1, colorH2, colorH3, colorLink, colorCode, colorQuote);
        int totalH = MarkdownParser.parse(rawText, width, font, lineHeight, indentWidth, palette, nodes, anchors);
        setHeight(totalH);
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled || !isMouseOver(mouseX, mouseY)) return false;
        if (super.onMouseClick(mouseX, mouseY, mouseButton)) return true;
        if (mouseButton == 0) {
            int absX = getAbsoluteX();
            int absY = getAbsoluteY();
            int fontH = getFont().getHeight();
            for (int i = 0; i < nodes.size(); i++) {
                MarkdownParser.Node node = nodes.get(i);
                if (node instanceof MarkdownParser.TextNode) {
                    List<MarkdownParser.RenderWord> words = ((MarkdownParser.TextNode) node).words;
                    for (int j = 0; j < words.size(); j++) {
                        MarkdownParser.RenderWord w = words.get(j);
                        if (w.isLink) {
                            int tx = absX + w.x;
                            int ty = absY + w.y;
                            if (mouseX >= tx && mouseX < tx + w.width && mouseY >= ty && mouseY < ty + fontH) {
                                if (onLinkClicked != null && w.linkTarget != null) {
                                    onLinkClicked.accept(w.linkTarget);
                                }
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        int fontH = gfx.getFontHeight();
        for (int i = 0; i < nodes.size(); i++) {
            MarkdownParser.Node node = nodes.get(i);
            if (node instanceof MarkdownParser.TextNode) {
                List<MarkdownParser.RenderWord> words = ((MarkdownParser.TextNode) node).words;
                for (int j = 0; j < words.size(); j++) {
                    MarkdownParser.RenderWord w = words.get(j);
                    if (gfx.isClipped(absX + w.x, absY + w.y, w.width, fontH + 2)) continue;
                    gfx.drawString(w.text, absX + w.x, absY + w.y, w.color, false);
                    if (w.isLink) {
                        gfx.drawRect(absX + w.x, absY + w.y + fontH, w.width, 1, w.color);
                    }
                }
            } else if (node instanceof MarkdownParser.SeparatorNode) {
                MarkdownParser.SeparatorNode s = (MarkdownParser.SeparatorNode) node;
                if (!gfx.isClipped(absX + s.x, absY + s.y + 4, s.w, 1)) {
                    gfx.drawRect(absX + s.x, absY + s.y + 4, s.w, 1, colorSep);
                }
            } else if (node instanceof MarkdownParser.BlockquoteBarNode) {
                MarkdownParser.BlockquoteBarNode b = (MarkdownParser.BlockquoteBarNode) node;
                if (!gfx.isClipped(absX + b.x, absY + b.y, b.w, b.h)) {
                    gfx.drawRect(absX + b.x, absY + b.y, b.w, b.h, colorQuote);
                }
            } else if (node instanceof MarkdownParser.BulletNode) {
                MarkdownParser.BulletNode bn = (MarkdownParser.BulletNode) node;
                if (!gfx.isClipped(absX + bn.x, absY + bn.y + 3, 4, 4)) {
                    int color = bn.indent == 0 ? 0xFF00C853 : (bn.indent == 1 ? 0xFF888892 : 0xFF555560);
                    if (bn.indent == 0) gfx.drawRect(absX + bn.x, absY + bn.y + 3, 4, 4, color);
                    else gfx.drawRect(absX + bn.x + 1, absY + bn.y + 4, 2, 2, color);
                }
            } else if (node instanceof MarkdownParser.ImageNode) {
                MarkdownParser.ImageNode im = (MarkdownParser.ImageNode) node;
                if (!gfx.isClipped(absX + im.x, absY + im.y, im.w, im.h)) {
                    gfx.drawTexture(im.loc, absX + im.x, absY + im.y, im.w, im.h);
                }
            }
        }
    }
}
