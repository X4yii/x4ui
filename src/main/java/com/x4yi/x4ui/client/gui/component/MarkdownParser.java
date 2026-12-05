package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.font.IFont;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class MarkdownParser {
    private static final Pattern IMG_PATTERN = Pattern.compile("^!\\[([^\\]\\r\\n]*)\\]\\(([^)\\r\\n]*)\\)");
    private static final Pattern DIMS_PATTERN = Pattern.compile("^\\d{1,4}x\\d{1,4}$");
    private static final Pattern SLUG_NON_ALNUM = Pattern.compile("[^a-z0-9]+");
    private static final Pattern SLUG_TRIM_DASH = Pattern.compile("^-|-$");

    static final class Segment {
        final String text;
        final boolean bold, italic, isCode, isLink;
        final String linkTarget;

        Segment(String t, boolean b, boolean i, boolean c, boolean l, String tgt) {
            this.text = t;
            this.bold = b;
            this.italic = i;
            this.isCode = c;
            this.isLink = l;
            this.linkTarget = tgt;
        }
    }

    static final class RenderWord {
        final int x, y, width;
        final String text;
        final int color;
        final boolean isLink;
        final String linkTarget;

        RenderWord(int x, int y, int width, String text, int color, boolean isLink, String tgt) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.text = text;
            this.color = color;
            this.isLink = isLink;
            this.linkTarget = tgt;
        }
    }

    interface Node {}

    static final class TextNode implements Node {
        final List<RenderWord> words = new ArrayList<>();
    }

    static final class SeparatorNode implements Node {
        final int x, y, w;
        SeparatorNode(int x, int y, int w) { this.x = x; this.y = y; this.w = w; }
    }

    static final class BlockquoteBarNode implements Node {
        final int x, y, w, h;
        BlockquoteBarNode(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; }
    }

    static final class BulletNode implements Node {
        final int x, y, indent;
        BulletNode(int x, int y, int indent) { this.x = x; this.y = y; this.indent = indent; }
    }

    static final class ImageNode implements Node {
        final int x, y, w, h;
        final ResourceLocation loc;

        ImageNode(int x, int y, ResourceLocation loc, String alt) {
            this.x = x;
            this.y = y;
            this.loc = loc;
            int iw = 64, ih = 64;
            if (alt != null && DIMS_PATTERN.matcher(alt).matches()) {
                try {
                    String[] dims = alt.split("x");
                    iw = Math.max(1, Math.min(2048, Integer.parseInt(dims[0])));
                    ih = Math.max(1, Math.min(2048, Integer.parseInt(dims[1])));
                } catch (NumberFormatException ignored) {
                }
            }
            this.w = iw;
            this.h = ih;
        }
    }

    static final class Palette {
        final int text, h1, h2, h3, link, code, quote;
        Palette(int text, int h1, int h2, int h3, int link, int code, int quote) {
            this.text = text; this.h1 = h1; this.h2 = h2; this.h3 = h3;
            this.link = link; this.code = code; this.quote = quote;
        }
    }

    private MarkdownParser() {}

    static int parse(String rawText, int width, IFont font, int lineHeight, int indentWidth, Palette palette,
                     List<Node> outNodes, Map<String, Integer> outAnchors) {
        if (rawText == null || rawText.isEmpty()) return 0;
        String[] lines = rawText.replace("\r", "").split("\n");
        int currentY = 0;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                currentY += 6;
                continue;
            }
            Matcher m = IMG_PATTERN.matcher(trimmed);
            if (m.find()) {
                String alt = m.group(1);
                String path = m.group(2);
                String[] parts = path.split(":", 2);
                ResourceLocation loc = parts.length == 2
                        ? new ResourceLocation(parts[0], parts[1])
                        : new ResourceLocation("minecraft", path);
                ImageNode inode = new ImageNode(0, currentY, loc, alt);
                outNodes.add(inode);
                currentY += inode.h + 4;
                continue;
            }
            if (trimmed.equals("---") || trimmed.equals("***") || trimmed.equals("___")) {
                outNodes.add(new SeparatorNode(0, currentY, width));
                currentY += lineHeight;
                continue;
            }
            if (line.startsWith("### ")) {
                String title = line.substring(4);
                outAnchors.put(slugify(title), currentY);
                currentY += addTextNode(font, title, 0, currentY, width, lineHeight, palette.h3, true, palette, outNodes) + 4;
                continue;
            }
            if (line.startsWith("## ")) {
                String title = line.substring(3);
                outAnchors.put(slugify(title), currentY);
                currentY += addTextNode(font, title, 0, currentY, width, lineHeight, palette.h2, true, palette, outNodes) + 4;
                continue;
            }
            if (line.startsWith("# ")) {
                String title = line.substring(2);
                outAnchors.put(slugify(title), currentY);
                currentY += addTextNode(font, title, 0, currentY, width, lineHeight, palette.h1, true, palette, outNodes) + 6;
                continue;
            }
            if (line.startsWith("> ")) {
                int startY = currentY;
                int h = addTextNode(font, line.substring(2), 8, currentY, width - 8, lineHeight, palette.quote, false, palette, outNodes);
                outNodes.add(new BlockquoteBarNode(0, startY, 4, h));
                currentY += h + 2;
                continue;
            }
            int indent = 0;
            String rest = line;
            while (rest.startsWith("  ")) {
                indent++;
                rest = rest.substring(2);
            }
            if (rest.startsWith("- ") || rest.startsWith("* ")) {
                rest = rest.substring(2);
                int bx = indent * indentWidth;
                outNodes.add(new BulletNode(bx, currentY, indent));
                currentY += addTextNode(font, rest, bx + 12, currentY, width - bx - 12, lineHeight, palette.text, false, palette, outNodes) + 2;
                continue;
            }
            currentY += addTextNode(font, line, 0, currentY, width, lineHeight, palette.text, false, palette, outNodes) + 2;
        }
        return currentY;
    }

    private static String slugify(String title) {
        String s = SLUG_NON_ALNUM.matcher(title.toLowerCase(Locale.ROOT)).replaceAll("-");
        return SLUG_TRIM_DASH.matcher(s).replaceAll("");
    }

    private static int addTextNode(IFont font, String text, int startX, int startY, int maxW, int lineHeight,
                                   int baseColor, boolean isHeading, Palette palette, List<Node> outNodes) {
        TextNode tnode = new TextNode();
        int currX = startX;
        int currY = startY;
        StringBuilder runText = new StringBuilder();
        int runStartX = startX;
        int runY = startY;
        int runWidth = 0;
        int runColor = baseColor;
        boolean runIsLink = false;
        String runLinkTarget = null;
        String runFormat = "";

        List<Segment> segments = parseInlineStyles(text);
        for (Segment seg : segments) {
            String mcFormat = "";
            if (isHeading || seg.bold) mcFormat += TextFormatting.BOLD;
            if (seg.italic) mcFormat += TextFormatting.ITALIC;
            int color = baseColor;
            if (seg.isLink) color = palette.link;
            if (seg.isCode) color = palette.code;

            int idx = 0;
            int len = seg.text.length();
            while (idx < len) {
                int end;
                if (seg.text.charAt(idx) == ' ') {
                    end = idx + 1;
                } else {
                    int sp = seg.text.indexOf(' ', idx);
                    end = sp == -1 ? len : sp;
                }
                String token = seg.text.substring(idx, end);
                idx = end;
                if (token.isEmpty()) continue;
                int w = font.getWidth(mcFormat + token);
                boolean wrapped = false;
                if (!token.trim().isEmpty() && maxW > 0 && currX > startX && currX + w > startX + maxW) {
                    currX = startX;
                    currY += lineHeight;
                    wrapped = true;
                }
                boolean sameRun = !wrapped && runText.length() > 0 && runY == currY && runColor == color
                        && runIsLink == seg.isLink && runFormat.equals(mcFormat)
                        && (runLinkTarget == null ? seg.linkTarget == null : runLinkTarget.equals(seg.linkTarget));
                if (!sameRun) {
                    if (runText.length() > 0) {
                        tnode.words.add(new RenderWord(runStartX, runY, runWidth, runFormat + runText.toString(), runColor, runIsLink, runLinkTarget));
                        runText.setLength(0);
                    }
                    runStartX = currX;
                    runY = currY;
                    runWidth = 0;
                    runColor = color;
                    runIsLink = seg.isLink;
                    runLinkTarget = seg.linkTarget;
                    runFormat = mcFormat;
                }
                runText.append(token);
                runWidth += w;
                currX += w;
            }
        }
        if (runText.length() > 0) {
            tnode.words.add(new RenderWord(runStartX, runY, runWidth, runFormat + runText.toString(), runColor, runIsLink, runLinkTarget));
        }
        outNodes.add(tnode);
        return (currY - startY) + lineHeight;
    }

    private static List<Segment> parseInlineStyles(String text) {
        List<Segment> result = new ArrayList<>();
        boolean bold = false, italic = false, code = false;
        StringBuilder current = new StringBuilder();
        int i = 0;
        int len = text.length();
        while (i < len) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < len) {
                current.append(text.charAt(i + 1));
                i += 2;
                continue;
            }
            if (c == '`') {
                flush(result, current, bold, italic, code);
                code = !code;
                i++;
                continue;
            }
            if (code) {
                current.append(c);
                i++;
                continue;
            }
            if ((c == '*' || c == '_') && i + 1 < len && text.charAt(i + 1) == c) {
                flush(result, current, bold, italic, false);
                bold = !bold;
                i += 2;
            } else if (c == '*' || (c == '_' && isWordBoundary(text, i))) {
                flush(result, current, bold, italic, false);
                italic = !italic;
                i++;
            } else if (c == '[') {
                int endBracket = text.indexOf(']', i);
                if (endBracket != -1 && endBracket + 1 < len && text.charAt(endBracket + 1) == '(') {
                    int endParen = text.indexOf(')', endBracket);
                    if (endParen != -1) {
                        flush(result, current, bold, italic, false);
                        result.add(new Segment(text.substring(i + 1, endBracket), bold, italic, false, true, text.substring(endBracket + 2, endParen)));
                        i = endParen + 1;
                        continue;
                    }
                }
                current.append(c);
                i++;
            } else {
                current.append(c);
                i++;
            }
        }
        flush(result, current, bold, italic, code);
        return result;
    }

    private static boolean isWordBoundary(String text, int index) {
        boolean prevWord = index > 0 && Character.isLetterOrDigit(text.charAt(index - 1));
        boolean nextWord = index + 1 < text.length() && Character.isLetterOrDigit(text.charAt(index + 1));
        return !(prevWord && nextWord);
    }

    private static void flush(List<Segment> result, StringBuilder current, boolean b, boolean i, boolean c) {
        if (current.length() > 0) {
            result.add(new Segment(current.toString(), b, i, c, false, null));
            current.setLength(0);
        }
    }
}
