package ru.tik.notes.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import ru.tik.notes.R;
import ru.tik.notes.data.TikItem;
import ru.tik.notes.data.TikNote;
import ru.tik.notes.domain.TikRepository;
import ru.tik.notes.domain.TikRules;

/**
 * Editor for a colourful checklist note. Every change is saved after a short
 * pause and whenever the screen pauses; blank rows are ignored on save.
 */
public final class EditorActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "ru.tik.notes.extra.NOTE_ID";
    public static final String EXTRA_CREATED = "ru.tik.notes.extra.CREATED";

    private static final String KEY_ID = "editor.id";
    private static final String KEY_CREATED = "editor.created";
    private static final String KEY_UPDATED = "editor.updated";
    private static final String KEY_PINNED = "editor.pinned";
    private static final String KEY_ARCHIVED = "editor.archived";
    private static final String KEY_COLOR = "editor.color";
    private static final String KEY_DIRTY = "editor.dirty";
    private static final String KEY_CREATED_SESSION = "editor.created_session";
    private static final String KEY_TITLE = "editor.title";
    private static final String KEY_ITEM_TEXTS = "editor.item_texts";
    private static final String KEY_ITEM_DONE = "editor.item_done";
    private static final long SAVE_DELAY_MS = 450L;

    private TikRepository repository;
    private Handler handler;
    private Runnable saveRunnable;

    private View rootView;
    private View topBar;
    private ImageButton closeButton;
    private ImageButton pinButton;
    private ImageButton archiveButton;
    private TextView topLabel;
    private ScrollView editorScroll;
    private LinearLayout noteSheet;
    private EditText titleEdit;
    private LinearLayout itemsContainer;
    private View addItemButton;
    private View deleteButton;
    private StepProgressView editorProgress;
    private TextView progressLabel;
    private TextView saveStatus;
    private View[] swatchViews;

    private final List<ItemRow> rows = new ArrayList<>();

    private long noteId = TikNote.NO_ID;
    private long createdAt;
    private long updatedAt;
    private String selectedColor = TikRules.COLOR_YELLOW;
    private boolean pinned;
    private boolean archived;
    private boolean dirty;
    private boolean createdInSession;
    private boolean suppressSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);

        handler = new Handler(Looper.getMainLooper());
        saveRunnable = () -> persistDraft(false);

        bindViews();
        configureSystemBars();
        configureInsets();
        repository = new TikRepository(this);

        boolean restored = savedInstanceState != null && savedInstanceState.containsKey(KEY_ID);
        if (restored) {
            restoreDraft(savedInstanceState);
        } else {
            long requestedId = getIntent().getLongExtra(EXTRA_NOTE_ID, TikNote.NO_ID);
            if (requestedId > 0) {
                loadExisting(requestedId);
            } else {
                initNewDraft();
            }
        }

        attachListeners();
        installBackCallback();
        renderAll();

        if (restored) {
            if (dirty) {
                setStatus(R.string.status_saving);
                scheduleSave();
            } else {
                renderIdleStatus();
            }
        } else if (noteId == TikNote.NO_ID) {
            setStatus(R.string.status_idle);
            focusTitleForNewNote();
        } else {
            setStatus(R.string.status_saved);
        }
    }

    private void bindViews() {
        rootView = findViewById(R.id.tikEditorRoot);
        topBar = findViewById(R.id.tikTopBar);
        closeButton = findViewById(R.id.closeButton);
        pinButton = findViewById(R.id.pinButton);
        archiveButton = findViewById(R.id.archiveButton);
        topLabel = findViewById(R.id.editorTopLabel);
        editorScroll = findViewById(R.id.editorScroll);
        noteSheet = findViewById(R.id.noteSheet);
        titleEdit = findViewById(R.id.titleEdit);
        itemsContainer = findViewById(R.id.itemsContainer);
        addItemButton = findViewById(R.id.addItemButton);
        deleteButton = findViewById(R.id.deleteButton);
        editorProgress = findViewById(R.id.editorProgress);
        progressLabel = findViewById(R.id.progressLabel);
        saveStatus = findViewById(R.id.saveStatus);
        swatchViews = new View[]{
                findViewById(R.id.swatchYellow),
                findViewById(R.id.swatchCoral),
                findViewById(R.id.swatchSky),
                findViewById(R.id.swatchLilac)
        };
    }

    private void configureSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(true);
    }

    private void configureInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = Math.max(bars.bottom, ime.bottom);
            view.setPadding(0, 0, 0, bottom);
            topBar.setPadding(0, bars.top, 0, 0);
            return insets;
        });
        ViewCompat.requestApplyInsets(rootView);
    }

    private void loadExisting(long id) {
        TikNote note = repository.findById(id);
        if (note == null) {
            initNewDraft();
            return;
        }
        noteId = note.getId();
        createdAt = note.getCreatedAt();
        updatedAt = note.getUpdatedAt();
        pinned = note.isPinned();
        archived = note.isArchived();
        selectedColor = TikRules.normalizeColor(note.getColorKey());
        dirty = false;
        createdInSession = false;
        titleEdit.setText(note.getTitle());
        itemsContainer.removeAllViews();
        rows.clear();
        if (note.getItems().isEmpty()) {
            addRow("", false, false);
        } else {
            for (TikItem item : note.getItems()) {
                addRow(item.getText(), item.isDone(), false);
            }
        }
    }

    private void initNewDraft() {
        noteId = TikNote.NO_ID;
        createdAt = 0L;
        updatedAt = 0L;
        selectedColor = TikRules.COLOR_YELLOW;
        pinned = false;
        archived = false;
        dirty = false;
        createdInSession = false;
        titleEdit.setText("");
        itemsContainer.removeAllViews();
        rows.clear();
        addRow("", false, false);
    }

    private void restoreDraft(Bundle state) {
        noteId = state.getLong(KEY_ID, TikNote.NO_ID);
        createdAt = state.getLong(KEY_CREATED, 0L);
        updatedAt = state.getLong(KEY_UPDATED, 0L);
        pinned = state.getBoolean(KEY_PINNED, false);
        archived = state.getBoolean(KEY_ARCHIVED, false);
        selectedColor = TikRules.normalizeColor(state.getString(KEY_COLOR, TikRules.COLOR_YELLOW));
        dirty = state.getBoolean(KEY_DIRTY, false);
        createdInSession = state.getBoolean(KEY_CREATED_SESSION, false);
        titleEdit.setText(state.getString(KEY_TITLE, ""));

        itemsContainer.removeAllViews();
        rows.clear();
        ArrayList<String> texts = state.getStringArrayList(KEY_ITEM_TEXTS);
        boolean[] done = state.getBooleanArray(KEY_ITEM_DONE);
        if (texts != null) {
            for (int i = 0; i < texts.size(); i++) {
                boolean isDone = done != null && i < done.length && done[i];
                addRow(texts.get(i), isDone, false);
            }
        }
        if (rows.isEmpty()) {
            addRow("", false, false);
        }
    }

    private void attachListeners() {
        closeButton.setOnClickListener(v -> closeEditor());
        pinButton.setOnClickListener(v -> togglePin());
        archiveButton.setOnClickListener(v -> toggleArchive());
        addItemButton.setOnClickListener(v -> onAddItemClicked());
        deleteButton.setOnClickListener(v -> confirmDelete());
        titleEdit.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                markDirty();
            }
        });
        for (int i = 0; i < swatchViews.length; i++) {
            final String key = TikRules.COLORS[i];
            swatchViews[i].setOnClickListener(v -> chooseColor(key));
        }
    }

    private void installBackCallback() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                closeEditor();
            }
        });
    }

    private void renderAll() {
        updatePinUi();
        updateArchiveUi();
        updateSwatches();
        updateSheetBackground();
        updateHeaderLabel();
        updateDeleteVisibility();
        updateProgress();
    }

    private void updatePinUi() {
        pinButton.setSelected(pinned);
        pinButton.setContentDescription(getString(pinned ? R.string.pin_remove : R.string.pin_add));
    }

    private void updateArchiveUi() {
        archiveButton.setSelected(archived);
        archiveButton.setContentDescription(getString(
                archived ? R.string.archive_remove : R.string.archive_add));
    }

    private void updateSwatches() {
        for (int i = 0; i < swatchViews.length; i++) {
            swatchViews[i].setSelected(TikRules.COLORS[i].equals(selectedColor));
        }
    }

    private void updateSheetBackground() {
        noteSheet.setBackground(CardBackgrounds.sheet(this,
                ColorPalette.colorFor(this, selectedColor)));
    }

    private void updateHeaderLabel() {
        topLabel.setText(noteId == TikNote.NO_ID
                ? R.string.editor_top_new : R.string.editor_top_existing);
    }

    private void updateDeleteVisibility() {
        deleteButton.setVisibility(noteId == TikNote.NO_ID ? View.GONE : View.VISIBLE);
    }

    private void chooseColor(String colorKey) {
        String normalized = TikRules.normalizeColor(colorKey);
        if (normalized.equals(selectedColor)) {
            return;
        }
        selectedColor = normalized;
        updateSwatches();
        updateSheetBackground();
        markDirty();
    }

    private ItemRow addRow(String text, boolean isDone, boolean focus) {
        View rowView = LayoutInflater.from(this)
                .inflate(R.layout.item_tik_checklist_row, itemsContainer, false);
        EditText textEdit = rowView.findViewById(R.id.itemText);
        ImageButton check = rowView.findViewById(R.id.itemCheck);
        ImageButton remove = rowView.findViewById(R.id.itemRemove);
        ItemRow row = new ItemRow(rowView, textEdit, check, remove, isDone);

        textEdit.setText(text);
        textEdit.setSelection(textEdit.getText().length());
        check.setSelected(isDone);
        check.setContentDescription(getString(
                isDone ? R.string.item_check_off : R.string.item_check_on));

        rows.add(row);
        itemsContainer.addView(rowView);

        textEdit.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                markDirty();
                updateProgress();
            }
        });
        check.setOnClickListener(v -> {
            row.done = !row.done;
            check.setSelected(row.done);
            check.setContentDescription(getString(
                    row.done ? R.string.item_check_off : R.string.item_check_on));
            markDirty();
            updateProgress();
        });
        remove.setOnClickListener(v -> removeRow(row));

        if (focus) {
            textEdit.requestFocus();
            textEdit.setSelection(textEdit.getText().length());
            showKeyboard(textEdit);
            scrollToRow(row);
        }
        return row;
    }

    private void removeRow(ItemRow row) {
        int index = rows.indexOf(row);
        if (index < 0) {
            return;
        }
        boolean hadFocus = row.text.hasFocus();
        rows.remove(index);
        itemsContainer.removeView(row.root);

        if (rows.isEmpty()) {
            addRow("", false, hadFocus);
        } else if (hadFocus) {
            ItemRow neighbor = rows.get(Math.min(index, rows.size() - 1));
            neighbor.text.requestFocus();
            neighbor.text.setSelection(neighbor.text.length());
        }
        markDirty();
        updateProgress();
    }

    private void onAddItemClicked() {
        for (int i = rows.size() - 1; i >= 0; i--) {
            ItemRow row = rows.get(i);
            if (row.text.getText().toString().trim().isEmpty()) {
                row.text.requestFocus();
                row.text.setSelection(row.text.length());
                showKeyboard(row.text);
                scrollToRow(row);
                return;
            }
        }
        addRow("", false, true);
    }

    private void updateProgress() {
        int total = 0;
        int done = 0;
        for (ItemRow row : rows) {
            if (!row.text.getText().toString().trim().isEmpty()) {
                total++;
                if (row.done) {
                    done++;
                }
            }
        }
        editorProgress.setFraction(total == 0 ? 0f : done / (float) total);
        progressLabel.setText(getString(R.string.progress_format, done, total));
    }

    private List<TikItem> collectItems() {
        List<TikItem> items = new ArrayList<>();
        for (ItemRow row : rows) {
            items.add(new TikItem(TikItem.NO_ID, noteId,
                    row.text.getText().toString(), row.done, items.size()));
        }
        return items;
    }

    private void markDirty() {
        dirty = true;
        setStatus(R.string.status_saving);
        scheduleSave();
    }

    private void scheduleSave() {
        handler.removeCallbacks(saveRunnable);
        handler.postDelayed(saveRunnable, SAVE_DELAY_MS);
    }

    private void renderIdleStatus() {
        setStatus(noteId == TikNote.NO_ID ? R.string.status_idle : R.string.status_saved);
    }

    private void togglePin() {
        pinned = !pinned;
        if (noteId != TikNote.NO_ID) {
            repository.setPinned(noteId, pinned);
        }
        updatePinUi();
    }

    private void toggleArchive() {
        archived = !archived;
        if (noteId != TikNote.NO_ID) {
            repository.setArchived(noteId, archived);
        }
        updateArchiveUi();
        Toast.makeText(this, archived ? R.string.toast_note_archived
                : R.string.toast_note_restored, Toast.LENGTH_SHORT).show();
    }

    private void setStatus(int textRes) {
        saveStatus.setText(textRes);
        boolean problem = textRes == R.string.status_blank || textRes == R.string.status_error;
        saveStatus.setTextColor(ContextCompat.getColor(this,
                problem ? R.color.tik_danger : R.color.tik_ink));
    }

    private Intent editorResult() {
        return new Intent().putExtra(EXTRA_CREATED, createdInSession);
    }

    /**
     * Saves a non-empty draft. With {@code closing == true} an emptied existing
     * note is removed. Returns true when it is safe to close the editor.
     */
    private boolean persistDraft(boolean closing) {
        handler.removeCallbacks(saveRunnable);
        if (suppressSave) {
            return true;
        }

        String title = titleEdit.getText().toString();
        List<TikItem> rawItems = collectItems();

        if (TikRules.isBlank(title, rawItems)) {
            if (closing) {
                if (noteId != TikNote.NO_ID) {
                    suppressSave = true;
                    repository.delete(noteId);
                    dirty = false;
                    Toast.makeText(getApplicationContext(), R.string.toast_empty_deleted,
                            Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK, editorResult());
                }
                return true;
            }
            if (dirty) {
                setStatus(R.string.status_blank);
            }
            return false;
        }

        if (!dirty) {
            return true;
        }

        boolean saved;
        if (noteId == TikNote.NO_ID) {
            long newId = repository.create(title, selectedColor, pinned, archived, rawItems);
            saved = newId > 0;
            if (saved) {
                noteId = newId;
                createdInSession = true;
            }
        } else {
            saved = repository.update(noteId, title, selectedColor, pinned, archived, rawItems);
        }

        if (!saved) {
            setStatus(R.string.status_error);
            return false;
        }

        dirty = false;
        TikNote stored = repository.findById(noteId);
        if (stored != null) {
            createdAt = stored.getCreatedAt();
            updatedAt = stored.getUpdatedAt();
            pinned = stored.isPinned();
            archived = stored.isArchived();
            selectedColor = TikRules.normalizeColor(stored.getColorKey());
        }
        renderAll();
        setStatus(R.string.status_saved);
        setResult(RESULT_OK, editorResult());
        return true;
    }

    private void closeEditor() {
        if (!persistDraft(true)) {
            return;
        }
        if (!suppressSave) {
            setResult(RESULT_OK, editorResult());
        }
        finish();
    }

    private void confirmDelete() {
        if (noteId == TikNote.NO_ID) {
            closeEditor();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_dialog_title)
                .setMessage(R.string.delete_dialog_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_confirm, (dialog, which) -> {
                    handler.removeCallbacks(saveRunnable);
                    suppressSave = true;
                    repository.delete(noteId);
                    dirty = false;
                    setResult(RESULT_OK, editorResult());
                    finish();
                })
                .show();
    }

    private void focusTitleForNewNote() {
        showKeyboard(titleEdit);
    }

    private void showKeyboard(EditText target) {
        target.requestFocus();
        target.postDelayed(() -> showSoftInputNow(target), 180L);
        final View decor = getWindow().getDecorView();
        if (!decor.hasWindowFocus()) {
            decor.getViewTreeObserver().addOnWindowFocusChangeListener(
                    new ViewTreeObserver.OnWindowFocusChangeListener() {
                        @Override
                        public void onWindowFocusChanged(boolean hasFocus) {
                            if (!hasFocus) {
                                return;
                            }
                            decor.getViewTreeObserver().removeOnWindowFocusChangeListener(this);
                            target.postDelayed(() -> {
                                if (!isFinishing()) {
                                    target.requestFocus();
                                    showSoftInputNow(target);
                                }
                            }, 120L);
                        }
                    });
        }
    }

    private void showSoftInputNow(EditText target) {
        if (isFinishing()) {
            return;
        }
        InputMethodManager imm =
                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(target, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void scrollToRow(ItemRow row) {
        editorScroll.postDelayed(() -> {
            if (!isFinishing()) {
                editorScroll.smoothScrollTo(0, row.root.getBottom());
            }
        }, 280L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        persistDraft(false);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        persistDraft(false);
        outState.putLong(KEY_ID, noteId);
        outState.putLong(KEY_CREATED, createdAt);
        outState.putLong(KEY_UPDATED, updatedAt);
        outState.putBoolean(KEY_PINNED, pinned);
        outState.putBoolean(KEY_ARCHIVED, archived);
        outState.putString(KEY_COLOR, selectedColor);
        outState.putBoolean(KEY_DIRTY, dirty);
        outState.putBoolean(KEY_CREATED_SESSION, createdInSession);
        outState.putString(KEY_TITLE, titleEdit.getText().toString());

        ArrayList<String> texts = new ArrayList<>();
        boolean[] done = new boolean[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            ItemRow row = rows.get(i);
            texts.add(row.text.getText().toString());
            done[i] = row.done;
        }
        outState.putStringArrayList(KEY_ITEM_TEXTS, texts);
        outState.putBooleanArray(KEY_ITEM_DONE, done);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
        super.onDestroy();
    }

    private static final class ItemRow {
        final View root;
        final EditText text;
        final ImageButton check;
        final ImageButton remove;
        boolean done;

        ItemRow(View root, EditText text, ImageButton check, ImageButton remove, boolean done) {
            this.root = root;
            this.text = text;
            this.check = check;
            this.remove = remove;
            this.done = done;
        }
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }
    }
}
