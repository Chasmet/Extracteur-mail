package com.sync30.extracteurmail;

import android.app.Dialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Saisie locale en deux temps. Seule la validation de l’aperçu déclenche une écriture. */
final class ContactImport {
    private static final String SOURCE = "Saisie manuelle";
    private static final int MAX_CHARS = 80000, MAX_MAILS = 2000, SAMPLE = 4;
    private final Main h;
    private final Runnable onSaved;
    private final Dialog dialog;
    private final ScrollView scroll;
    private final LinearLayout editor, preview;
    private final EditText input;
    private final TextView title, status, primary, cancel;
    private List<String> pending;
    private int validCount;
    private boolean busy;

    static void open(Main h, Runnable onSaved) {
        h.hideKeyboard();
        new ContactImport(h, onSaved).show();
    }

    private ContactImport(Main host, Runnable saved) {
        h = host;
        onSaved = saved;
        dialog = new Dialog(h);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        scroll = new ScrollView(h);
        LinearLayout body = h.line(false);
        h.pad(body, 19, 16);
        scroll.addView(body);
        dialog.setContentView(scroll);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(h.shape(h.card, 24));
        window.setDimAmount(.58f);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        title = h.text("Ajouter des contacts", 21, h.white);
        title.setAccessibilityHeading(true);
        h.add(body, title, 0);

        editor = h.line(false);
        h.add(body, editor, 12);
        h.add(editor, h.text("Saisis une adresse ou colle une liste. L’analyse se fait sur cet appareil.", 15, h.grey), 0);
        input = new EditText(h);
        input.setHint("Adresses e-mail");
        input.setContentDescription("Adresses e-mail");
        input.setHintTextColor(h.grey);
        input.setTextColor(h.white);
        input.setTextSize(15);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        input.setSaveEnabled(false);
        input.setMinLines(3);
        input.setMaxLines(5);
        input.setVerticalScrollBarEnabled(true);
        h.stroke(input, h.bg, h.muted, 14);
        h.pad(input, 13, 12);
        input.setOnFocusChangeListener((v, focused) -> h.stroke(input, h.bg, focused ? h.cyan : h.muted, 14));
        h.add(editor, input, 14);
        LinearLayout tools = h.line(true);
        h.flex(tools, h.text("2 000 adresses maximum", 13, h.grey));
        TextView paste = h.btn("Coller", false, this::paste);
        paste.setTextColor(h.cyan);
        h.withIcon(paste, "clipboard", 17, h.cyan);
        tools.addView(paste);
        h.add(editor, tools, 3);

        preview = h.line(false);
        preview.setVisibility(View.GONE);
        h.add(body, preview, 12);
        status = h.text("", 14, h.grey);
        status.setVisibility(View.GONE);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        h.add(body, status, 9);
        primary = h.btn("Analyser", true, this::submit);
        h.add(body, primary, 13);
        cancel = h.btn("Annuler", false, dialog::dismiss);
        cancel.setTextColor(h.grey);
        h.add(body, cancel, 2);

        h.watch(input, () -> status.setVisibility(View.GONE));
        // Refuser le collage entier au lieu de créer une adresse tronquée.
        input.setFilters(new InputFilter[]{(src, start, end, dest, first, last) -> {
            if (dest.length() - (last - first) + end - start <= MAX_CHARS) return null;
            input.post(() -> warn("Limite de 80 000 caractères. Divise la liste en plusieurs parties."));
            return dest.subSequence(first, last);
        }});
    }

    private void show() {
        dialog.show();
        dialog.getWindow().setLayout(Math.min(h.root.getWidth() - h.dp(24), h.dp(500)), -2);
    }

    private boolean visible() {
        return dialog.isShowing() && !h.isFinishing() && !h.isDestroyed();
    }

    private void paste() {
        if (busy) return;
        input.requestFocus();
        // L’action Android de collage est appelée uniquement sur demande.
        try {
            if (!input.onTextContextMenuItem(android.R.id.pasteAsPlainText) || input.length() == 0)
                warn("Copie du texte avant de le coller.");
        } catch (RuntimeException e) {
            warn("Collage impossible. Tu peux saisir une adresse.");
        }
    }

    private void warn(String message) {
        status.setTextColor(h.danger);
        status.setText(message);
        status.setVisibility(View.VISIBLE);
    }

    private void waitForWork(boolean saving) {
        busy = true;
        dialog.setCancelable(!saving);
        cancel.setVisibility(saving ? View.GONE : View.VISIBLE);
        primary.setEnabled(false);
        primary.setText(saving ? "Ajout en cours…" : "Analyse en cours…");
        status.setVisibility(View.GONE);
        input.setEnabled(false);
    }

    private void edit() {
        pending = null;
        busy = false;
        title.setText("Ajouter des contacts");
        dialog.setCancelable(true);
        cancel.setVisibility(View.VISIBLE);
        preview.removeAllViews();
        preview.setVisibility(View.GONE);
        editor.setVisibility(View.VISIBLE);
        input.setEnabled(true);
        status.setVisibility(View.GONE);
        primary.setText("Analyser");
        primary.setEnabled(true);
        scroll.scrollTo(0, 0);
    }

    private void submit() {
        if (busy) return;
        if (pending != null) {
            if (pending.isEmpty()) { edit(); return; }
            List<String> confirmed = pending;
            int valid = validCount;
            waitForWork(true);
            h.worker.execute(() -> save(confirmed, valid));
            return;
        }
        String text = input.getText().toString();
        if (text.trim().isEmpty()) { warn("Saisis ou colle au moins une adresse."); return; }
        ((InputMethodManager)h.getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(input.getWindowToken(), 0);
        waitForWork(false);
        h.worker.execute(() -> analyze(text));
    }

    private void failed(String message) {
        h.runOnUiThread(() -> {
            if (!visible()) return;
            edit();
            warn(message);
        });
    }

    private void analyze(String text) {
        try {
            Set<String> parsed = Extract.parseText(text);
            if (parsed.isEmpty()) { failed("Aucune adresse reconnue. Vérifie le texte."); return; }
            if (parsed.size() > MAX_MAILS) {
                failed("Plus de 2 000 adresses distinctes. Divise la liste et réessaie.");
                return;
            }
            List<String> valid = new ArrayList<>();
            for (String mail : parsed) if (ContactPolicy.accepts(mail, SOURCE)) valid.add(mail);
            List<String> fresh = missing(valid);
            h.runOnUiThread(() -> {
                if (visible()) display(valid.size(), parsed.size() - valid.size(), fresh);
            });
        } catch (RuntimeException e) {
            failed("Analyse impossible. Vérifie la liste et réessaie.");
        }
    }

    // Lots inférieurs à la limite des paramètres SQLite des anciens appareils.
    private List<String> missing(List<String> mails) {
        Set<String> known = new HashSet<>();
        for (int i = 0; i < mails.size(); i += 400) {
            List<String> batch = mails.subList(i, Math.min(i + 400, mails.size()));
            String placeholders = String.join(",", Collections.nCopies(batch.size(), "?"));
            String sql = "SELECT lower(mail) FROM contacts WHERE mail COLLATE NOCASE IN (" + placeholders + ")";
            try (Cursor c = h.db.rawQuery(sql, batch.toArray(new String[0]))) {
                while (c.moveToNext()) known.add(c.getString(0));
            }
        }
        List<String> fresh = new ArrayList<>();
        for (String mail : mails) if (!known.contains(mail)) fresh.add(mail);
        return fresh;
    }

    private void display(int valid, int skipped, List<String> fresh) {
        busy = false;
        validCount = valid;
        pending = fresh;
        title.setText("Aperçu");
        editor.setVisibility(View.GONE);
        preview.setVisibility(View.VISIBLE);
        int known = valid - fresh.size();
        LinearLayout counts = h.line(false);
        h.style(counts, h.tint);
        h.pad(counts, 14, 12);
        h.add(counts, h.text(fresh.size() + (fresh.size() == 1 ? " nouvelle" : " nouvelles"), 20, h.cyan), 0);
        h.add(counts, h.text(valid + (valid == 1 ? " adresse unique" : " adresses uniques") + " · "
                + known + (known == 1 ? " déjà enregistrée" : " déjà enregistrées"), 14, h.white), 4);
        h.add(preview, counts, 0);
        if (skipped > 0) h.add(preview, h.text(skipped + (skipped == 1
                ? " adresse de test ignorée" : " adresses de test ignorées"), 14, h.grey), 8);
        if (!fresh.isEmpty()) {
            h.add(preview, h.text("Source · " + SOURCE, 14, h.grey), 15);
            for (int i = 0; i < Math.min(fresh.size(), SAMPLE); i++)
                h.add(preview, h.text(fresh.get(i), 15, h.white), 6);
            if (fresh.size() > SAMPLE) {
                int more = fresh.size() - SAMPLE;
                h.add(preview, h.text("Et " + more + (more == 1 ? " autre adresse" : " autres adresses"), 14, h.grey), 6);
            }
            TextView change = h.btn("Modifier", false, () -> { if (!busy) edit(); });
            change.setTextColor(h.cyan);
            h.add(preview, change, 5);
            primary.setText("Ajouter " + fresh.size() + (fresh.size() == 1 ? " contact" : " contacts"));
        } else {
            h.add(preview, h.text("Aucune nouvelle adresse à ajouter.", 15, h.grey), 12);
            primary.setText("Modifier");
        }
        primary.setEnabled(true);
        scroll.scrollTo(0, 0);
    }

    private void save(List<String> confirmed, int valid) {
        final int added;
        try {
            String token = UUID.randomUUID().toString();
            h.db.beginTransaction();
            try {
                List<String> fresh = missing(confirmed);
                for (String mail : fresh) {
                    ContentValues row = new ContentValues();
                    row.put("mail", mail);
                    row.put("source", SOURCE);
                    row.put("batch", token);
                    h.db.insertOrThrow("contacts", null, row);
                }
                added = fresh.size();
                if (added > 0) BatchStore.log(h.db, token, SOURCE, added, valid - added, "Import de texte");
                h.db.setTransactionSuccessful();
            } finally {
                h.db.endTransaction();
            }
        } catch (RuntimeException e) {
            failed("Enregistrement impossible. Vérifie l’espace libre et réessaie.");
            return;
        }
        if (added > 0) BatchStore.increment(h.prefs);
        h.runOnUiThread(() -> {
            if (!visible()) return;
            dialog.dismiss();
            onSaved.run();
            h.note(added == 0 ? "Contacts déjà enregistrés" :
                    added + (added == 1 ? " contact ajouté" : " contacts ajoutés"));
        });
    }
}
