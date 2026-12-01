package com.pos.smartgladiatorramprasad;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity-scoped ViewModel that holds the single shared list of captured image URIs.
 * Both the Activity and Fragment RecyclerViews observe {@link #getCapturedImages()}.
 */
public class SharedImageViewModel extends ViewModel {

    private final MutableLiveData<List<Uri>> capturedImages =
            new MutableLiveData<>(new ArrayList<>());

    @NonNull
    public LiveData<List<Uri>> getCapturedImages() {
        return capturedImages;
    }

    public void addImage(@NonNull Uri uri) {
        List<Uri> current = capturedImages.getValue();
        List<Uri> updated = current == null ? new ArrayList<>() : new ArrayList<>(current);
        updated.add(0, uri);
        capturedImages.setValue(updated);
    }

    public void removeImage(@NonNull Uri uri) {
        List<Uri> current = capturedImages.getValue();
        if (current == null || current.isEmpty()) {
            return;
        }
        List<Uri> updated = new ArrayList<>(current);
        updated.remove(uri);
        capturedImages.setValue(updated);

        File file = new File(uri.getPath());
        if (file.exists()) {
            // Best-effort delete; list is already updated even if file is missing.
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }
}
