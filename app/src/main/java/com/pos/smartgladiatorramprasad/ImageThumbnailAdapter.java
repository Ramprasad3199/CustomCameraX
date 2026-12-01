package com.pos.smartgladiatorramprasad;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared adapter used by both the Activity and Fragment horizontal RecyclerViews.
 * Thumbnail width is set to the RecyclerView's content height so items fill the row
 * (fixes empty space in the Activity's 30% gallery band).
 */
public class ImageThumbnailAdapter extends RecyclerView.Adapter<ImageThumbnailAdapter.ThumbnailViewHolder> {

    public interface OnImageDeleteListener {
        void onDelete(@NonNull Uri uri);
    }

    private final List<Uri> images = new ArrayList<>();
    private final OnImageDeleteListener deleteListener;

    public ImageThumbnailAdapter(@NonNull OnImageDeleteListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void submitList(List<Uri> newImages) {
        images.clear();
        if (newImages != null) {
            images.addAll(newImages);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ThumbnailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_captured_image, parent, false);

        int parentHeight = parent.getHeight() - parent.getPaddingTop() - parent.getPaddingBottom();
        if (parentHeight <= 0) {
            // Parent not measured yet — size after first layout pass.
            parentHeight = (int) (96 * parent.getResources().getDisplayMetrics().density);
            parent.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                          int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    parent.removeOnLayoutChangeListener(this);
                    notifyDataSetChanged();
                }
            });
        }
        ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = parentHeight;
        params.height = ViewGroup.LayoutParams.MATCH_PARENT;
        view.setLayoutParams(params);

        return new ThumbnailViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ThumbnailViewHolder holder, int position) {
        ViewGroup parent = (ViewGroup) holder.itemView.getParent();
        if (parent != null) {
            int parentHeight = parent.getHeight() - parent.getPaddingTop() - parent.getPaddingBottom();
            if (parentHeight > 0) {
                ViewGroup.LayoutParams params = holder.itemView.getLayoutParams();
                params.width = parentHeight;
                params.height = ViewGroup.LayoutParams.MATCH_PARENT;
                holder.itemView.setLayoutParams(params);
            }
        }

        Uri uri = images.get(position);
        Glide.with(holder.imageThumbnail.getContext())
                .load(uri)
                .centerCrop()
                .into(holder.imageThumbnail);

        holder.buttonDelete.setOnClickListener(v -> deleteListener.onDelete(uri));
    }

    @Override
    public int getItemCount() {
        return images.size();
    }

    static class ThumbnailViewHolder extends RecyclerView.ViewHolder {
        final ImageView imageThumbnail;
        final ImageButton buttonDelete;

        ThumbnailViewHolder(@NonNull View itemView) {
            super(itemView);
            imageThumbnail = itemView.findViewById(R.id.imageThumbnail);
            buttonDelete = itemView.findViewById(R.id.buttonDelete);
        }
    }
}
