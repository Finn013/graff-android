package ir.finni.graff;

import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.view.Menu;
import android.widget.EditText;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Item 36: undo / redo in the message input field (items of the text selection menu).
 * The history keeps up to 50 states; typing within one second is one step.
 */
public final class GraffInputTools {

    public static final int MENU_UNDO = 0x47460001;
    public static final int MENU_REDO = 0x47460002;
    public static final int MENU_TRANSLATE = 0x47460003;

    private static final int MAX = 50;
    private static final long MERGE_MS = 1000;

    private static final Map<EditText, History> HISTORY = new WeakHashMap<>();

    private GraffInputTools() {
    }

    private static final class History implements TextWatcher {
        final EditText editText;
        final ArrayList<CharSequence> undo = new ArrayList<>();
        final ArrayList<CharSequence> redo = new ArrayList<>();
        CharSequence before;
        long lastPush;
        boolean applying;

        History(EditText editText) {
            this.editText = editText;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            if (applying) {
                return;
            }
            before = new SpannableStringBuilder(s);
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            if (applying || before == null) {
                return;
            }
            if (before.toString().contentEquals(s)) {
                before = null;
                return;
            }
            long now = System.currentTimeMillis();
            if (undo.isEmpty() || now - lastPush > MERGE_MS) {
                undo.add(before);
                while (undo.size() > MAX) {
                    undo.remove(0);
                }
            }
            lastPush = now;
            redo.clear();
            before = null;
        }

        void apply(CharSequence text) {
            applying = true;
            try {
                editText.setText(text);
                editText.setSelection(editText.length());
            } catch (Exception ignore) {
            } finally {
                applying = false;
            }
            lastPush = 0;
        }
    }

    /** Hook in the EditTextCaption constructor. */
    public static void attach(EditText editText) {
        if (editText == null || HISTORY.containsKey(editText)) {
            return;
        }
        History history = new History(editText);
        HISTORY.put(editText, history);
        editText.addTextChangedListener(history);
    }

    public static boolean undo(EditText editText) {
        History h = HISTORY.get(editText);
        if (h == null || h.undo.isEmpty()) {
            return false;
        }
        h.redo.add(new SpannableStringBuilder(editText.getText()));
        h.apply(h.undo.remove(h.undo.size() - 1));
        return true;
    }

    public static boolean redo(EditText editText) {
        History h = HISTORY.get(editText);
        if (h == null || h.redo.isEmpty()) {
            return false;
        }
        h.undo.add(new SpannableStringBuilder(editText.getText()));
        h.apply(h.redo.remove(h.redo.size() - 1));
        return true;
    }

    /** Hook in EditTextCaption's action mode: adds "Undo" / "Redo" to the selection menu. */
    public static void onCreateActionMode(EditText editText, Menu menu) {
        try {
            if (GraffTranslator.isEnabled() && editText.length() > 0 && menu.findItem(MENU_TRANSLATE) == null) {
                menu.add(Menu.NONE, MENU_TRANSLATE, 202, GraffStrings.TRANSLATE_INPUT + " \u2192 " + GraffTranslator.outgoingLang());
            }
        } catch (Exception ignore) {
        }
        if (!GraffConfig.getFlag(GraffConfig.KEY_INPUT_UNDO, true)) {
            return;
        }
        History h = HISTORY.get(editText);
        if (h == null) {
            return;
        }
        try {
            if (!h.undo.isEmpty() && menu.findItem(MENU_UNDO) == null) {
                menu.add(Menu.NONE, MENU_UNDO, 200, GraffStrings.UNDO);
            }
            if (!h.redo.isEmpty() && menu.findItem(MENU_REDO) == null) {
                menu.add(Menu.NONE, MENU_REDO, 201, GraffStrings.REDO);
            }
        } catch (Exception ignore) {
        }
    }

    /** Hook in EditTextCaption's action mode click; true if handled. */
    public static boolean onActionItemClicked(EditText editText, int itemId) {
        if (itemId == MENU_UNDO) {
            undo(editText);
            return true;
        } else if (itemId == MENU_REDO) {
            redo(editText);
            return true;
        } else if (itemId == MENU_TRANSLATE) {
            GraffTranslator.translateInput(editText);
            return true;
        }
        return false;
    }
}
