package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.input.KeyCodes;
import com.x4yi.x4ui.client.gui.input.UIInput;
import com.x4yi.x4ui.client.gui.utils.ITheme;
import com.x4yi.x4ui.client.gui.utils.UIConstants;
import com.x4yi.x4ui.common.State;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.math.MathHelper;

import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class GuiTextInput extends GuiComponent {
    private final TextEditBuffer buffer = new TextEditBuffer();
    protected String placeholder = "";
    protected int lineScrollOffset = 0;
    private int lastClampedWidth = -1;
    protected float cursorBlinkTimer = 0.0f;
    protected boolean draggingSelection = false;
    protected State<String> boundState = null;
    private Runnable stateUnbinder = null;
    protected int submitKeyCode = KeyCodes.ENTER;
    protected Runnable onSubmit = null;
    protected Consumer<String> onTextChanged = null;
    protected BiFunction<Character, Integer, Boolean> keyInterceptor = null;
    protected boolean borderless = false;
    protected int customBackgroundColor = 0x80000000;
    protected Predicate<String> validator = null;
    protected boolean passwordMode = false;
    protected char passwordChar = '*';

    public GuiTextInput(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public GuiTextInput(int x, int y, int width, int height, State<String> state) {
        super(x, y, width, height);
        bindState(state);
    }

    public static GuiTextInput of(State<String> state) {
        GuiTextInput input = new GuiTextInput(0, 0, 140, UIConstants.DEFAULT_BUTTON_HEIGHT, state);
        input.withPercentWidth(1.0f);
        return input;
    }

    public GuiTextInput bindState(State<String> state) {
        if (stateUnbinder != null) {
            stateUnbinder.run();
            stateUnbinder = null;
        }
        this.boundState = state;
        if (state != null) {
            Consumer<String> listener = val -> {
                net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getMinecraft();
                Runnable apply = () -> {
                    String normalized = val != null ? val : "";
                    if (!normalized.equals(buffer.text)) {
                        setTextInternal(normalized, false);
                    }
                };
                if (client == null || client.isCallingFromMinecraftThread()) {
                    apply.run();
                } else {
                    client.addScheduledTask(apply);
                }
            };
            stateUnbinder = state.addListenerWithUnbinder(listener);
            addUnbinder(() -> {
                if (stateUnbinder != null) {
                    stateUnbinder.run();
                    stateUnbinder = null;
                }
            });
            listener.accept(state.get());
        }
        return this;
    }

    public GuiTextInput setSubmitKey(int keyCode) { this.submitKeyCode = keyCode; return this; }
    public GuiTextInput onEnter(Runnable onSubmit) { this.onSubmit = onSubmit; return this; }
    public GuiTextInput setOnTextChanged(Consumer<String> onTextChanged) { this.onTextChanged = onTextChanged; return this; }
    public GuiTextInput onKeyIntercept(BiFunction<Character, Integer, Boolean> interceptor) { this.keyInterceptor = interceptor; return this; }
    public GuiTextInput withBorderless(boolean borderless) { this.borderless = borderless; return this; }
    public GuiTextInput withCustomBackgroundColor(int argb) { this.customBackgroundColor = argb; return this; }
    public GuiTextInput withValidator(Predicate<String> validator) { this.validator = validator; return this; }
    public GuiTextInput withPasswordMode(boolean passwordMode) { this.passwordMode = passwordMode; return this; }
    public GuiTextInput withPasswordChar(char maskChar) { this.passwordChar = maskChar; return this; }
    public boolean isPasswordMode() { return passwordMode; }

    @Override
    public boolean wantsKeyRepeat() {
        return true;
    }

    @Override public GuiTextInput withPercentWidth(float percentWidth) { super.withPercentWidth(percentWidth); return this; }
    @Override public GuiTextInput withSize(int width, int height) { super.withSize(width, height); return this; }

    public void setText(String text) { setTextInternal(text, true); }

    private void setTextInternal(String text, boolean propagateToState) {
        String candidate = text != null ? text : "";
        if (validator != null && !validator.test(candidate)) {
            return;
        }
        buffer.setText(candidate);
        clampScrollOffset();
        notifyTextChanged(propagateToState);
    }

    private boolean applyValidatedEdit(java.util.function.BooleanSupplier editAction) {
        String prevText = buffer.text;
        int prevCursor = buffer.cursorPosition;
        int prevSelection = buffer.selectionEnd;
        if (!editAction.getAsBoolean()) {
            return false;
        }
        if (validator != null && !validator.test(buffer.text)) {
            buffer.text = prevText;
            buffer.cursorPosition = prevCursor;
            buffer.selectionEnd = prevSelection;
            return false;
        }
        return true;
    }

    private String getDisplayText() {
        if (!passwordMode || buffer.text.isEmpty()) return buffer.text;
        char[] masked = new char[buffer.text.length()];
        java.util.Arrays.fill(masked, passwordChar);
        return new String(masked);
    }

    private void notifyTextChanged(boolean propagateToState) {
        if (propagateToState && this.boundState != null) {
            this.boundState.set(buffer.text);
        }
        if (this.onTextChanged != null) {
            this.onTextChanged.accept(buffer.text);
        }
    }

    public String getText() { return buffer.text; }
    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String placeholder) { this.placeholder = placeholder != null ? placeholder : ""; }
    public GuiTextInput withPlaceholder(String placeholder) { setPlaceholder(placeholder); return this; }

    public void setMaxLength(int max) {
        if (buffer.setMaxLength(max)) {
            clampScrollOffset();
            notifyTextChanged(true);
        }
    }

    public void setCursorPosition(int pos) {
        buffer.setCursor(pos, false);
        clampScrollOffset();
    }

    public int getCursorPosition() { return buffer.cursorPosition; }
    public int getSelectionEnd() { return buffer.selectionEnd; }
    public int getLineScrollOffset() { return lineScrollOffset; }
    public float getCursorBlinkTimer() { return cursorBlinkTimer; }

    private void clampScrollOffset() {
        this.lastClampedWidth = this.width;
        if (this.lineScrollOffset > buffer.text.length()) {
            this.lineScrollOffset = buffer.text.length();
        }
        if (this.lineScrollOffset < 0) this.lineScrollOffset = 0;
        int innerWidth = Math.max(1, this.width - UIConstants.TEXT_INPUT_INNER_MARGIN);
        if (buffer.cursorPosition < this.lineScrollOffset) {
            this.lineScrollOffset = buffer.cursorPosition;
        }
        if (buffer.cursorPosition <= this.lineScrollOffset) return;
        IFont font = getFont();
        String visible = font.trimStringToWidth(buffer.text.substring(this.lineScrollOffset), innerWidth);
        if (buffer.cursorPosition <= this.lineScrollOffset + visible.length()) return;
        int lo = this.lineScrollOffset + 1;
        int hi = buffer.cursorPosition;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            String vis = font.trimStringToWidth(buffer.text.substring(mid), innerWidth);
            if (buffer.cursorPosition <= mid + vis.length()) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        this.lineScrollOffset = lo;
    }

    @Override protected void onFocusGained() { cursorBlinkTimer = 0.0f; }

    @Override
    protected void onFocusLost() {
        draggingSelection = false;
        releaseDrag();
    }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        if (isFocused()) {
            cursorBlinkTimer = (cursorBlinkTimer + Math.max(0.0f, deltaTime)) % 1.0f;
        }
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (this.width != lastClampedWidth) {
            clampScrollOffset();
        }
        boolean focused = isFocused();
        boolean cursorVisible = focused && cursorBlinkTimer < 0.5f;
        String displayText = getDisplayText();
        if (borderless) {
            renderBorderless(gfx, displayText, focused, cursorVisible);
            return;
        }
        getTheme().drawTextInput(gfx, getAbsoluteX(), getAbsoluteY(), width, height,
                displayText, placeholder, lineScrollOffset, buffer.cursorPosition, buffer.selectionEnd, focused, cursorVisible);
    }

    private void renderBorderless(IGraphics gfx, String displayText, boolean focused, boolean cursorVisible) {
        int ax = getAbsoluteX();
        int ay = getAbsoluteY();
        if (customBackgroundColor != 0) {
            gfx.drawRect(ax, ay, width, height, customBackgroundColor);
        }
        int fontHeight = gfx.getFontHeight();
        int textY = ay + (height - fontHeight) / 2;
        int textX = ax + UIConstants.TEXT_INPUT_PADDING_X;
        int innerWidth = Math.max(1, width - UIConstants.TEXT_INPUT_INNER_MARGIN);
        ITheme theme = getTheme();
        int textColor = theme.getTextInputTextColor();
        if (displayText.isEmpty() && !focused && !placeholder.isEmpty()) {
            gfx.drawString(gfx.trimStringToWidth(placeholder, innerWidth), textX, textY, theme.getDisabledTextColor(), true);
            return;
        }
        int scroll = MathHelper.clamp(lineScrollOffset, 0, displayText.length());
        String visibleText = gfx.trimStringToWidth(displayText.substring(scroll), innerWidth);
        int cursorRel = buffer.cursorPosition - scroll;
        int selEndRel = buffer.selectionEnd - scroll;
        if (buffer.selectionEnd != buffer.cursorPosition) {
            int selStart = MathHelper.clamp(Math.min(cursorRel, selEndRel), 0, visibleText.length());
            int selEnd = MathHelper.clamp(Math.max(cursorRel, selEndRel), 0, visibleText.length());
            if (selStart != selEnd) {
                int startX = textX + gfx.getStringWidth(visibleText.substring(0, selStart));
                int endX = textX + gfx.getStringWidth(visibleText.substring(0, selEnd));
                int selColor = (theme.getPrimaryColor() & 0x00FFFFFF) | 0x80000000;
                gfx.drawRect(startX, textY - 1, endX - startX, fontHeight + 2, selColor);
            }
        }
        gfx.drawString(visibleText, textX, textY, textColor, true);
        if (cursorVisible && cursorRel >= 0 && cursorRel <= visibleText.length()) {
            int cursorX = textX + gfx.getStringWidth(visibleText.substring(0, cursorRel));
            if (buffer.cursorPosition < displayText.length()) {
                gfx.drawRect(cursorX, textY - 1, 1, fontHeight + 2, textColor);
            } else {
                gfx.drawString("_", cursorX, textY, textColor, true);
            }
        }
    }

    private int getCharIndexAtMouseX(int mouseX) {
        int textX = getAbsoluteX() + UIConstants.TEXT_INPUT_PADDING_X;
        int clickedRelX = Math.max(0, mouseX - textX);
        String visibleText = getFont().trimStringToWidth(buffer.text.substring(lineScrollOffset), Math.max(1, width - UIConstants.TEXT_INPUT_INNER_MARGIN));
        int clickedCharOffset = getFont().trimStringToWidth(visibleText, clickedRelX).length();
        return MathHelper.clamp(lineScrollOffset + clickedCharOffset, 0, buffer.text.length());
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled) {
            if (isFocused()) clearFocus();
            return false;
        }
        if (super.onMouseClick(mouseX, mouseY, mouseButton)) return true;
        if (isMouseOver(mouseX, mouseY) && mouseButton == 0) {
            requestFocus();
            int idx = getCharIndexAtMouseX(mouseX);
            buffer.setCursor(idx, UIInput.isShiftDown());
            clampScrollOffset();
            draggingSelection = true;
            captureDrag();
            cursorBlinkTimer = 0.0f;
            return true;
        }
        return false;
    }

    @Override
    public boolean onMouseDrag(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (draggingSelection && clickedMouseButton == 0 && isFocused() && enabled) {
            buffer.setCursor(getCharIndexAtMouseX(mouseX), true);
            clampScrollOffset();
            return true;
        }
        return super.onMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    public boolean onMouseRelease(int mouseX, int mouseY, int state) {
        if (draggingSelection && state == 0) {
            draggingSelection = false;
            releaseDrag();
            return true;
        }
        return super.onMouseRelease(mouseX, mouseY, state);
    }

    @Override
    public boolean onKeyPress(char typedChar, int keyCode) {
        if (!isFocused() || !enabled) return false;
        if (keyInterceptor != null && Boolean.TRUE.equals(keyInterceptor.apply(typedChar, keyCode))) {
            return true;
        }
        if (keyCode == KeyCodes.ESCAPE) {
            clearFocus();
            return true;
        }
        if (UIInput.isKeyComboCtrlA(keyCode)) {
            buffer.selectAll();
            clampScrollOffset();
            return true;
        } else if (UIInput.isKeyComboCtrlC(keyCode)) {
            if (!passwordMode && buffer.hasSelection()) UIInput.setClipboardString(buffer.getSelectedText());
            return true;
        } else if (UIInput.isKeyComboCtrlV(keyCode)) {
            String clip = UIInput.getClipboardString();
            if (applyValidatedEdit(() -> buffer.writeText(clip))) {
                clampScrollOffset();
                notifyTextChanged(true);
            }
            return true;
        } else if (UIInput.isKeyComboCtrlX(keyCode)) {
            if (buffer.hasSelection()) {
                if (!passwordMode) UIInput.setClipboardString(buffer.getSelectedText());
                if (applyValidatedEdit(() -> buffer.writeText(""))) {
                    clampScrollOffset();
                    notifyTextChanged(true);
                }
            }
            return true;
        }
        if (keyCode == submitKeyCode || (submitKeyCode == KeyCodes.ENTER && keyCode == KeyCodes.NUMPAD_ENTER)) {
            if (onSubmit != null) {
                onSubmit.run();
                return true;
            }
        }
        switch (keyCode) {
            case KeyCodes.BACKSPACE:
                if (applyValidatedEdit(() -> UIInput.isCtrlDown() ? buffer.deleteWords(-1) : buffer.deleteFromCursor(-1))) {
                    clampScrollOffset();
                    notifyTextChanged(true);
                }
                return true;
            case KeyCodes.DELETE:
                if (applyValidatedEdit(() -> UIInput.isCtrlDown() ? buffer.deleteWords(1) : buffer.deleteFromCursor(1))) {
                    clampScrollOffset();
                    notifyTextChanged(true);
                }
                return true;
            case KeyCodes.LEFT:
                if (UIInput.isCtrlDown()) buffer.moveCursorWord(-1, UIInput.isShiftDown());
                else buffer.moveCursorCodePoint(-1, UIInput.isShiftDown());
                cursorBlinkTimer = 0.0f;
                clampScrollOffset();
                return true;
            case KeyCodes.RIGHT:
                if (UIInput.isCtrlDown()) buffer.moveCursorWord(1, UIInput.isShiftDown());
                else buffer.moveCursorCodePoint(1, UIInput.isShiftDown());
                cursorBlinkTimer = 0.0f;
                clampScrollOffset();
                return true;
            case KeyCodes.HOME:
                buffer.setCursor(0, UIInput.isShiftDown());
                clampScrollOffset();
                return true;
            case KeyCodes.END:
                buffer.setCursor(buffer.text.length(), UIInput.isShiftDown());
                clampScrollOffset();
                return true;
            default:
                if (ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
                    String ch = Character.toString(typedChar);
                    if (applyValidatedEdit(() -> buffer.writeText(ch))) {
                        clampScrollOffset();
                        notifyTextChanged(true);
                    }
                    return true;
                }
                return false;
        }
    }
}
