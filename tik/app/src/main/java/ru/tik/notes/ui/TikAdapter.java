package ru.tik.notes.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Paint;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.tik.notes.R;
import ru.tik.notes.data.TikItem;
import ru.tik.notes.data.TikNote;
import ru.tik.notes.domain.TikRules;
import ru.tik.notes.util.Dates;

/** Renders the staggered two-column board of bright sticky notes. */
public final class TikAdapter extends RecyclerView.Adapter<TikAdapter.NoteHolder> {

    public interface OnNoteClickListener {
        void onNoteClick(TikNote note);
    }

    private static final int PREVIEW_LIMIT = 3;

    private final List<TikNote> notes = new ArrayList<>();
    private final OnNoteClickListener listener;

    public TikAdapter(OnNoteClickListener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<TikNote> newNotes) {
        notes.clear();
        notes.addAll(newNotes);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoteHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tik_note, parent, false);
        return new NoteHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteHolder holder, int position) {
        TikNote note = notes.get(position);
        Context context = holder.itemView.getContext();
        LayoutInflater inflater = LayoutInflater.from(context);

        holder.itemView.setBackground(CardBackgrounds.card(context,
                ColorPalette.colorFor(context, note.getColorKey())));
        holder.date.setText(Dates.boardDate(note.getUpdatedAt()));
        holder.pin.setVisibility(note.isPinned() ? View.VISIBLE : View.GONE);
        String title = TikRules.displayTitle(note.getTitle());
        holder.title.setText(title);

        holder.previewBox.removeAllViews();
        List<TikItem> items = note.getItems();
        if (items.isEmpty()) {
            TextView empty = new TextView(context);
            empty.setText(R.string.note_no_items);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            empty.setTypeface(ResourcesCompat.getFont(context, R.font.pt_sans_narrow_bold));
            empty.setLetterSpacing(0.06f);
            empty.setTextColor(ContextCompat.getColor(context, R.color.tik_ink));
            empty.setAlpha(0.62f);
            holder.previewBox.addView(empty);
        } else {
            int visible = Math.min(PREVIEW_LIMIT, items.size());
            for (int i = 0; i < visible; i++) {
                TikItem item = items.get(i);
                View line = inflater.inflate(R.layout.item_tik_preview_line,
                        holder.previewBox, false);
                ImageView check = line.findViewById(R.id.previewCheck);
                TextView text = line.findViewById(R.id.previewText);
                check.setImageResource(item.isDone()
                        ? R.drawable.ic_tik_checkbox_checked
                        : R.drawable.ic_tik_checkbox_unchecked);
                text.setText(item.getText());
                if (item.isDone()) {
                    text.setPaintFlags(text.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                    text.setAlpha(0.55f);
                } else {
                    text.setPaintFlags(text.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                    text.setAlpha(1f);
                }
                holder.previewBox.addView(line);
            }
            if (items.size() > PREVIEW_LIMIT) {
                TextView more = new TextView(context);
                more.setText(context.getString(R.string.note_more_items,
                        items.size() - PREVIEW_LIMIT));
                more.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                more.setTypeface(ResourcesCompat.getFont(context, R.font.pt_sans_narrow_bold));
                more.setLetterSpacing(0.04f);
                more.setTextColor(ContextCompat.getColor(context, R.color.tik_ink));
                more.setAlpha(0.68f);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                params.topMargin = CardBackgrounds.dp(context, 3);
                holder.previewBox.addView(more, params);
            }
        }

        int total = items.size();
        int done = TikRules.doneCount(items);
        if (total == 0) {
            holder.progressRow.setVisibility(View.GONE);
        } else {
            holder.progressRow.setVisibility(View.VISIBLE);
            holder.progress.setFraction(done / (float) total);
            holder.count.setText(context.getString(R.string.progress_format, done, total));
        }

        holder.itemView.setContentDescription(context.getString(R.string.note_open_desc, title));
        holder.itemView.setOnClickListener(v -> listener.onNoteClick(note));
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static final class NoteHolder extends RecyclerView.ViewHolder {
        final TextView date;
        final ImageView pin;
        final TextView title;
        final LinearLayout previewBox;
        final LinearLayout progressRow;
        final StepProgressView progress;
        final TextView count;

        NoteHolder(@NonNull View itemView) {
            super(itemView);
            date = itemView.findViewById(R.id.tikNoteDate);
            pin = itemView.findViewById(R.id.tikNotePin);
            title = itemView.findViewById(R.id.tikNoteTitle);
            previewBox = itemView.findViewById(R.id.tikPreviewBox);
            progressRow = itemView.findViewById(R.id.tikProgressRow);
            progress = itemView.findViewById(R.id.tikProgress);
            count = itemView.findViewById(R.id.tikCount);
        }
    }
}
