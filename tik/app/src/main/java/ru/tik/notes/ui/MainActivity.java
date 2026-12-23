package ru.tik.notes.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import java.util.List;
import java.util.Locale;

import ru.tik.notes.R;
import ru.tik.notes.data.BoardStats;
import ru.tik.notes.data.TikNote;
import ru.tik.notes.domain.TikRepository;
import ru.tik.notes.domain.TikRules;
import ru.tik.notes.util.RuText;

/**
 * Board screen of "ТИК": a black masthead with a lime ticker, active/archive
 * chips and a staggered grid of colourful checklist cards.
 */
public final class MainActivity extends AppCompatActivity {

    private static final String STATE_ARCHIVE = "tik.archive_mode";
    private static final int REQUEST_EDITOR = 401;
    private static final Locale RU = Locale.forLanguageTag("ru");

    private TikRepository repository;
    private TikAdapter adapter;
    private StaggeredGridLayoutManager layoutManager;

    private View rootView;
    private LinearLayout headerBlock;
    private TextView logoText;
    private ImageButton addButton;
    private TextView tickerLabel;
    private TextView chipActive;
    private TextView chipArchive;
    private TextView countLabel;
    private RecyclerView boardGrid;
    private View emptyState;
    private TextView emptyTitle;
    private TextView emptyMessage;
    private TextView emptyButton;

    private boolean archiveMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (savedInstanceState != null) {
            archiveMode = savedInstanceState.getBoolean(STATE_ARCHIVE, false);
        }

        repository = new TikRepository(this);
        bindViews();
        configureLogo();
        configureSystemBars();
        configureInsets();
        configureGrid();
        configureActions();
        applyFilterUi();
    }

    private void bindViews() {
        rootView = findViewById(R.id.tikMainRoot);
        headerBlock = findViewById(R.id.headerBlock);
        logoText = findViewById(R.id.logoText);
        addButton = findViewById(R.id.addButton);
        tickerLabel = findViewById(R.id.tickerLabel);
        chipActive = findViewById(R.id.chipActive);
        chipArchive = findViewById(R.id.chipArchive);
        countLabel = findViewById(R.id.countLabel);
        boardGrid = findViewById(R.id.boardGrid);
        emptyState = findViewById(R.id.emptyState);
        emptyTitle = findViewById(R.id.emptyTitle);
        emptyMessage = findViewById(R.id.emptyMessage);
        emptyButton = findViewById(R.id.emptyButton);
    }

    private void configureLogo() {
        SpannableString logo = new SpannableString(getString(R.string.app_name) + ".");
        int dotStart = logo.length() - 1;
        logo.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.tik_lime)),
                dotStart, logo.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        logoText.setText(logo);
        logoText.setContentDescription(getString(R.string.app_name));
    }

    private void configureSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        // The status bar sits over the black masthead; the navigation bar sits
        // over the light paper background.
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(true);
    }

    private void configureInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(0, 0, 0, bars.bottom);
            headerBlock.setPadding(
                    CardBackgrounds.dp(this, 20),
                    bars.top + CardBackgrounds.dp(this, 4),
                    CardBackgrounds.dp(this, 20),
                    CardBackgrounds.dp(this, 20));
            return insets;
        });
        ViewCompat.requestApplyInsets(rootView);
    }

    private void configureGrid() {
        int spanCount = getResources().getConfiguration().screenWidthDp >= 600 ? 3 : 2;
        layoutManager = new StaggeredGridLayoutManager(spanCount,
                StaggeredGridLayoutManager.VERTICAL);
        boardGrid.setLayoutManager(layoutManager);
        boardGrid.setHasFixedSize(false);
        adapter = new TikAdapter(this::openEditor);
        boardGrid.setAdapter(adapter);
    }

    private void configureActions() {
        addButton.setOnClickListener(v -> openEditorForResult(TikNote.NO_ID));
        chipActive.setOnClickListener(v -> setArchiveMode(false));
        chipArchive.setOnClickListener(v -> setArchiveMode(true));
        emptyButton.setOnClickListener(v -> {
            if (archiveMode) {
                setArchiveMode(false);
            } else {
                openEditorForResult(TikNote.NO_ID);
            }
        });
    }

    private void applyFilterUi() {
        chipActive.setSelected(!archiveMode);
        chipArchive.setSelected(archiveMode);
    }

    private void setArchiveMode(boolean archive) {
        if (archiveMode == archive) {
            return;
        }
        archiveMode = archive;
        applyFilterUi();
        refreshBoard();
        layoutManager.scrollToPosition(0);
    }

    private void openEditor(TikNote note) {
        openEditorForResult(note.getId());
    }

    private void openEditorForResult(long noteId) {
        Intent intent = new Intent(this, EditorActivity.class);
        intent.putExtra(EditorActivity.EXTRA_NOTE_ID, noteId);
        startActivityForResult(intent, REQUEST_EDITOR);
    }

    private void refreshBoard() {
        if (adapter == null) {
            return;
        }
        List<TikNote> notes = repository.getNotes(archiveMode);
        adapter.submit(notes);
        countLabel.setText(notesLabel(notes.size()));
        updateTicker();

        if (notes.isEmpty()) {
            boardGrid.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
            if (archiveMode) {
                emptyTitle.setText(R.string.empty_archive_title);
                emptyMessage.setText(R.string.empty_archive_message);
                emptyButton.setText(R.string.empty_archive_action);
            } else {
                emptyTitle.setText(R.string.empty_active_title);
                emptyMessage.setText(R.string.empty_active_message);
                emptyButton.setText(R.string.empty_active_action);
            }
        } else {
            emptyState.setVisibility(View.GONE);
            boardGrid.setVisibility(View.VISIBLE);
        }
    }

    private void updateTicker() {
        BoardStats stats = repository.getBoardStats(archiveMode);
        if (stats.getNoteCount() == 0) {
            tickerLabel.setText(R.string.ticker_empty);
            return;
        }
        String notes = notesLabel(stats.getNoteCount());
        if (stats.getItemCount() == 0) {
            tickerLabel.setText(getString(R.string.ticker_no_items, notes));
            return;
        }
        String items = itemsLabel(stats.getItemCount());
        int percent = TikRules.percent(stats.getDoneCount(), stats.getItemCount());
        tickerLabel.setText(getString(R.string.ticker_progress, notes, items, percent));
    }

    private String notesLabel(int count) {
        return RuText.plural(count, getString(R.string.notes_one),
                getString(R.string.notes_few), getString(R.string.notes_many)).toUpperCase(RU);
    }

    private String itemsLabel(int count) {
        return RuText.plural(count, getString(R.string.items_one),
                getString(R.string.items_few), getString(R.string.items_many)).toUpperCase(RU);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_EDITOR && resultCode == RESULT_OK && data != null) {
            boolean created = data.getBooleanExtra(EditorActivity.EXTRA_CREATED, false);
            if (created && archiveMode) {
                archiveMode = false;
                applyFilterUi();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshBoard();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(STATE_ARCHIVE, archiveMode);
        super.onSaveInstanceState(outState);
    }
}
