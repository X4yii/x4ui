package com.x4yi.x4ui.client.gui.component;

import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.math.MathHelper;

final class TextEditBuffer {
    String text = "";
    int maxLength = 256;
    int cursorPosition = 0;
    int selectionEnd = 0;

    boolean hasSelection() {
        return cursorPosition != selectionEnd;
    }

    String getSelectedText() {
        if (!hasSelection()) return "";
        int min = Math.min(cursorPosition, selectionEnd);
        int max = Math.max(cursorPosition, selectionEnd);
        return text.substring(min, max);
    }

    boolean setText(String newText) {
        String safe = newText != null ? newText : "";
        if (safe.length() > maxLength) {
            safe = safe.substring(0, maxLength);
        }
        boolean changed = !safe.equals(this.text);
        this.text = safe;
        setCursor(this.text.length(), false);
        return changed;
    }

    boolean setMaxLength(int max) {
        this.maxLength = Math.max(0, max);
        if (this.text.length() > this.maxLength) {
            return setText(this.text.substring(0, this.maxLength));
        }
        return false;
    }

    void setCursor(int pos, boolean keepSelection) {
        this.cursorPosition = MathHelper.clamp(pos, 0, this.text.length());
        if (!keepSelection) {
            this.selectionEnd = this.cursorPosition;
        }
    }

    void selectAll() {
        this.cursorPosition = this.text.length();
        this.selectionEnd = 0;
    }

    void moveCursorCodePoint(int dir, boolean keepSelection) {
        if (dir < 0 && cursorPosition > 0) {
            cursorPosition = Character.offsetByCodePoints(text, cursorPosition, -1);
        } else if (dir > 0 && cursorPosition < text.length()) {
            cursorPosition = Character.offsetByCodePoints(text, cursorPosition, 1);
        }
        if (!keepSelection) {
            selectionEnd = cursorPosition;
        }
    }

    void moveCursorWord(int dir, boolean keepSelection) {
        cursorPosition = getNthWordFromCursor(dir);
        if (!keepSelection) {
            selectionEnd = cursorPosition;
        }
    }

    boolean writeText(String input) {
        String safeInput = input != null ? input : "";
        String sanitized = ChatAllowedCharacters.filterAllowedCharacters(safeInput);
        int min = Math.min(cursorPosition, selectionEnd);
        int max = Math.max(cursorPosition, selectionEnd);
        int spaceLeft = maxLength - (text.length() - (max - min));
        if (spaceLeft <= 0 && min == max) {
            return false;
        }
        if (sanitized.length() > Math.max(0, spaceLeft)) {
            sanitized = sanitized.substring(0, Math.max(0, spaceLeft));
        }
        String next = text.substring(0, min) + sanitized + text.substring(max);
        boolean changed = !next.equals(text);
        text = next;
        cursorPosition = min + sanitized.length();
        selectionEnd = cursorPosition;
        return changed;
    }

    boolean deleteFromCursor(int dir) {
        if (hasSelection()) {
            return writeText("");
        }
        if (dir < 0 && cursorPosition > 0) {
            int prev = Character.offsetByCodePoints(text, cursorPosition, -1);
            text = text.substring(0, prev) + text.substring(cursorPosition);
            cursorPosition = prev;
            selectionEnd = cursorPosition;
            return true;
        } else if (dir > 0 && cursorPosition < text.length()) {
            int next = Character.offsetByCodePoints(text, cursorPosition, 1);
            text = text.substring(0, cursorPosition) + text.substring(next);
            return true;
        }
        return false;
    }

    boolean deleteWords(int dir) {
        if (hasSelection()) {
            return writeText("");
        }
        int wordBoundary = getNthWordFromCursor(dir);
        if (wordBoundary != cursorPosition) {
            int min = Math.min(cursorPosition, wordBoundary);
            int max = Math.max(cursorPosition, wordBoundary);
            text = text.substring(0, min) + text.substring(max);
            cursorPosition = min;
            selectionEnd = cursorPosition;
            return true;
        }
        return false;
    }

    int getNthWordFromCursor(int dir) {
        int pos = cursorPosition;
        if (dir < 0) {
            while (pos > 0 && Character.isWhitespace(text.charAt(pos - 1))) pos--;
            while (pos > 0 && !Character.isWhitespace(text.charAt(pos - 1))) pos--;
        } else {
            int len = text.length();
            while (pos < len && !Character.isWhitespace(text.charAt(pos))) pos++;
            while (pos < len && Character.isWhitespace(text.charAt(pos))) pos++;
        }
        return pos;
    }
}
