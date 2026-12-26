package com.gem.assistant.calendar;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.gem.assistant.R;
import com.gem.assistant.db.CalendarEvent;

import java.util.ArrayList;
import java.util.List;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {
    public interface OnDeleteClickListener {
        void onDelete(CalendarEvent event);
    }

    private final List<CalendarEvent> events = new ArrayList<>();
    private final OnDeleteClickListener deleteListener;

    public EventAdapter(OnDeleteClickListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void setEvents(List<CalendarEvent> newEvents) {
        events.clear();
        events.addAll(newEvents);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_event, parent, false);
        return new EventViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        CalendarEvent event = events.get(position);
        String timeRange = (event.startTime == null ? "" : event.startTime)
                + (event.endTime != null && !event.endTime.isEmpty() ? " – " + event.endTime : "");
        holder.tvTime.setText(timeRange.isEmpty() ? "ALL DAY" : timeRange);
        holder.tvTitle.setText(event.title);
        if (event.notes != null && !event.notes.isEmpty()) {
            holder.tvNotes.setText(event.notes);
            holder.tvNotes.setVisibility(View.VISIBLE);
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }
        holder.btnDelete.setOnClickListener(v -> deleteListener.onDelete(event));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTime;
        final TextView tvTitle;
        final TextView tvNotes;
        final Button btnDelete;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_event_time);
            tvTitle = itemView.findViewById(R.id.tv_event_title);
            tvNotes = itemView.findViewById(R.id.tv_event_notes);
            btnDelete = itemView.findViewById(R.id.btn_delete_event);
        }
    }
}
