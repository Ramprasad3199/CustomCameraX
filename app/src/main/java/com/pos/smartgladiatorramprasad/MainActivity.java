package com.pos.smartgladiatorramprasad;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;

/**
 * Hosts the Activity-level thumbnail RecyclerView (30%) and {@link CameraFragment} (70%).
 * Both RecyclerViews observe the same {@link SharedImageViewModel} list.
 */
public class MainActivity extends AppCompatActivity {

    private ImageThumbnailAdapter activityAdapter;
    private RecyclerView activityRecyclerView;
    private TextView emptyGalleryMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_more) {
                Toast.makeText(this, R.string.more_options, Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });

        SharedImageViewModel viewModel =
                new ViewModelProvider(this).get(SharedImageViewModel.class);

        emptyGalleryMessage = findViewById(R.id.emptyGalleryMessage);
        activityRecyclerView = findViewById(R.id.activityRecyclerView);
        activityAdapter = new ImageThumbnailAdapter(viewModel::removeImage);
        activityRecyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        activityRecyclerView.setAdapter(activityAdapter);

        viewModel.getCapturedImages().observe(this, this::updateGalleryState);
    }

    private void updateGalleryState(List<Uri> uris) {
        boolean hasImages = uris != null && !uris.isEmpty();
        emptyGalleryMessage.setVisibility(hasImages ? View.GONE : View.VISIBLE);
        activityRecyclerView.setVisibility(hasImages ? View.VISIBLE : View.GONE);
        activityAdapter.submitList(uris);
        if (hasImages) {
            activityRecyclerView.scrollToPosition(0);
        }
    }

    /** Called from CameraFragment when the gallery control is tapped. */
    public void scrollActivityGalleryToStart() {
        if (activityRecyclerView != null && activityRecyclerView.getVisibility() == View.VISIBLE) {
            activityRecyclerView.smoothScrollToPosition(0);
        }
    }
}
