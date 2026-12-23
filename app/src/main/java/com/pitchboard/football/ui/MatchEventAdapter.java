package com.pitchboard.football.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pitchboard.football.R;
import com.pitchboard.football.model.MatchEvent;

import java.util.List;

public class MatchEventAdapter extends RecyclerView.Adapter<MatchEventAdapter.ViewHolder> {

    public interface OnDeleteListener {
        void onDelete(int position);
    }

    private final List<MatchEvent> events;
    private final OnDeleteListener deleteListener;

    public MatchEventAdapter(List<MatchEvent> events, OnDeleteListener deleteListener) {
        this.events = events;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_match_event, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MatchEvent event = events.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvMinute.setText(event.minute + "'");
        holder.tvIcon.setText(event.getIcon());
        holder.tvTitle.setText(labelForType(ctx, event.type) + " · " + event.teamName);
        if (event.playerNote.isEmpty()) {
            holder.tvDetail.setVisibility(View.GONE);
        } else {
            holder.tvDetail.setVisibility(View.VISIBLE);
            holder.tvDetail.setText(event.playerNote);
        }
        holder.btnDelete.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && deleteListener != null) {
                deleteListener.onDelete(pos);
            }
        });
    }

    private String labelForType(Context ctx, String type) {
        switch (type) {
            case MatchEvent.TYPE_GOAL:
                return ctx.getString(R.string.event_goal);
            case MatchEvent.TYPE_YELLOW:
                return ctx.getString(R.string.event_yellow);
            case MatchEvent.TYPE_RED:
                return ctx.getString(R.string.event_red);
            case MatchEvent.TYPE_CORNER:
                return ctx.getString(R.string.event_corner);
            default:
                return type;
        }
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvMinute;
        final TextView tvIcon;
        final TextView tvTitle;
        final TextView tvDetail;
        final TextView btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMinute = itemView.findViewById(R.id.tvEventMinute);
            tvIcon = itemView.findViewById(R.id.tvEventIcon);
            tvTitle = itemView.findViewById(R.id.tvEventTitle);
            tvDetail = itemView.findViewById(R.id.tvEventDetail);
            btnDelete = itemView.findViewById(R.id.btnDeleteEvent);
        }
    }
}
