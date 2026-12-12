package org.cyclops.integratedscripting.client.gui.component.input;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A text field helper that notifies about selection and cursor changes.
 * @author rubensworks
 */
public class TextFieldHelperExtended extends TextFieldHelper {

    private final Supplier<String> getMessageFn;
    private final Consumer<String> setSelectionFn;
    private final Consumer<Integer> setCursorFn;

    public TextFieldHelperExtended(Supplier<String> getMessageFn, Consumer<String> setMessageFn,
                                   Supplier<String> getClipboardFn, Consumer<String> setClipboardFn,
                                   Predicate<String> stringValidator, Consumer<String> setSelectionFn,
                                   Consumer<Integer> setCursorFn) {
        super(getMessageFn, setMessageFn, getClipboardFn, setClipboardFn, stringValidator);
        this.getMessageFn = getMessageFn;
        this.setSelectionFn = setSelectionFn;
        this.setCursorFn = setCursorFn;
    }

    public String getSelected() {
        String value = this.getMessageFn.get();
        // Positions may still refer to a previous, longer value
        int i = Math.min(Math.min(this.getCursorPos(), this.getSelectionPos()), value.length());
        int j = Math.min(Math.max(this.getCursorPos(), this.getSelectionPos()), value.length());
        return value.substring(i, j);
    }

    private void notifySelectionChange(Runnable action) {
        String selectedBefore = getSelected();
        action.run();
        String selectedAfter = getSelected();
        if (!selectedBefore.equals(selectedAfter)) {
            this.setSelectionFn.accept(selectedAfter);
        }
    }

    @Override
    public void insertText(String text) {
        notifySelectionChange(() -> super.insertText(text));
    }

    @Override
    public void cut() {
        notifySelectionChange(super::cut);
    }

    @Override
    public void paste() {
        notifySelectionChange(super::paste);
    }

    @Override
    public void selectAll() {
        notifySelectionChange(super::selectAll);
    }

    @Override
    public void setSelectionPos(int pos) {
        notifySelectionChange(() -> super.setSelectionPos(pos));
    }

    @Override
    public void setSelectionRange(int cursorPos, int selectionPos) {
        notifySelectionChange(() -> super.setSelectionRange(cursorPos, selectionPos));
    }

    @Override
    public void moveBy(int direction, boolean keepSelection, CursorStep cursorStep) {
        notifySelectionChange(() -> super.moveBy(direction, keepSelection, cursorStep));
    }

    @Override
    public void removeFromCursor(int direction, CursorStep cursorStep) {
        notifySelectionChange(() -> super.removeFromCursor(direction, cursorStep));
    }

    @Override
    public void setCursorPos(int pos, boolean keepSelection) {
        notifySelectionChange(() -> super.setCursorPos(pos, keepSelection));
        this.setCursorFn.accept(pos);
    }
}
