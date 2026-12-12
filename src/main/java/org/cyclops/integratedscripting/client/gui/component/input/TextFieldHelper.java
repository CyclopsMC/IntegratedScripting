package org.cyclops.integratedscripting.client.gui.component.input;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.util.Util;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Cursor, selection and clipboard handling for a text value that is stored elsewhere.
 * Replaces the vanilla class of the same name, which was removed in Minecraft 26.4.
 * @author rubensworks
 */
public class TextFieldHelper {

    private final Supplier<String> getMessageFn;
    private final Consumer<String> setMessageFn;
    private final Supplier<String> getClipboardFn;
    private final Consumer<String> setClipboardFn;
    private final Predicate<String> stringValidator;
    private int cursorPos;
    private int selectionPos;

    public TextFieldHelper(Supplier<String> getMessageFn, Consumer<String> setMessageFn,
                           Supplier<String> getClipboardFn, Consumer<String> setClipboardFn,
                           Predicate<String> stringValidator) {
        this.getMessageFn = getMessageFn;
        this.setMessageFn = setMessageFn;
        this.getClipboardFn = getClipboardFn;
        this.setClipboardFn = setClipboardFn;
        this.stringValidator = stringValidator;
        this.setCursorToEnd();
    }

    public static String getClipboardContents(Minecraft minecraft) {
        return ChatFormatting.stripFormatting(minecraft.keyboardHandler.getClipboard().replaceAll("\\r", ""));
    }

    public static void setClipboardContents(Minecraft minecraft, String text) {
        minecraft.keyboardHandler.setClipboard(text);
    }

    private int clampToMessageLength(int pos) {
        return Math.clamp(pos, 0, this.getMessageFn.get().length());
    }

    public void insertText(String text) {
        String message = this.getMessageFn.get();
        if (this.selectionPos != this.cursorPos) {
            message = this.deleteSelection(message);
        }
        this.cursorPos = Math.clamp(this.cursorPos, 0, message.length());
        String newMessage = new StringBuilder(message).insert(this.cursorPos, text).toString();
        if (this.stringValidator.test(newMessage)) {
            this.setMessageFn.accept(newMessage);
            this.cursorPos = Math.min(newMessage.length(), this.cursorPos + text.length());
            this.selectionPos = this.cursorPos;
        }
    }

    private void resetSelectionIfNeeded(boolean keepSelection) {
        if (!keepSelection) {
            this.selectionPos = this.cursorPos;
        }
    }

    public void moveBy(int direction, boolean keepSelection, CursorStep cursorStep) {
        String message = this.getMessageFn.get();
        this.cursorPos = switch (cursorStep) {
            case CHARACTER -> Util.offsetByCodepoints(message, this.cursorPos, direction);
            case WORD -> StringSplitter.getWordPosition(message, direction, this.cursorPos, true);
        };
        this.resetSelectionIfNeeded(keepSelection);
    }

    public void removeFromCursor(int direction, CursorStep cursorStep) {
        String message = this.getMessageFn.get();
        if (message.isEmpty()) {
            return;
        }
        if (this.selectionPos != this.cursorPos) {
            this.setMessageFn.accept(this.deleteSelection(message));
            return;
        }
        int target = switch (cursorStep) {
            case CHARACTER -> Util.offsetByCodepoints(message, this.cursorPos, direction);
            case WORD -> StringSplitter.getWordPosition(message, direction, this.cursorPos, true);
        };
        int start = Math.min(target, this.cursorPos);
        int end = Math.max(target, this.cursorPos);
        if (direction < 0) {
            this.selectionPos = this.cursorPos = start;
        }
        this.setMessageFn.accept(new StringBuilder(message).delete(start, end).toString());
    }

    public void cut() {
        String message = this.getMessageFn.get();
        this.setClipboardFn.accept(this.getSelected(message));
        this.setMessageFn.accept(this.deleteSelection(message));
    }

    public void paste() {
        this.insertText(this.getClipboardFn.get());
        this.selectionPos = this.cursorPos;
    }

    public void copy() {
        this.setClipboardFn.accept(this.getSelected(this.getMessageFn.get()));
    }

    public void selectAll() {
        this.selectionPos = 0;
        this.cursorPos = this.getMessageFn.get().length();
    }

    private String getSelected(String message) {
        int start = Math.min(this.cursorPos, this.selectionPos);
        int end = Math.max(this.cursorPos, this.selectionPos);
        return message.substring(start, end);
    }

    private String deleteSelection(String message) {
        if (this.selectionPos == this.cursorPos) {
            return message;
        }
        int start = Math.min(this.cursorPos, this.selectionPos);
        int end = Math.max(this.cursorPos, this.selectionPos);
        this.selectionPos = this.cursorPos = start;
        return message.substring(0, start) + message.substring(end);
    }

    public void setCursorToStart() {
        this.setCursorToStart(false);
    }

    public void setCursorToStart(boolean keepSelection) {
        this.cursorPos = 0;
        this.resetSelectionIfNeeded(keepSelection);
    }

    public void setCursorToEnd() {
        this.setCursorToEnd(false);
    }

    public void setCursorToEnd(boolean keepSelection) {
        this.cursorPos = this.getMessageFn.get().length();
        this.resetSelectionIfNeeded(keepSelection);
    }

    public int getCursorPos() {
        return this.cursorPos;
    }

    public void setCursorPos(int pos, boolean keepSelection) {
        this.cursorPos = this.clampToMessageLength(pos);
        this.resetSelectionIfNeeded(keepSelection);
    }

    public int getSelectionPos() {
        return this.selectionPos;
    }

    public void setSelectionPos(int pos) {
        this.selectionPos = this.clampToMessageLength(pos);
    }

    public void setSelectionRange(int cursorPos, int selectionPos) {
        int length = this.getMessageFn.get().length();
        this.cursorPos = Math.clamp(cursorPos, 0, length);
        this.selectionPos = Math.clamp(selectionPos, 0, length);
    }

    public boolean isSelecting() {
        return this.cursorPos != this.selectionPos;
    }

    public enum CursorStep {
        CHARACTER,
        WORD
    }
}
