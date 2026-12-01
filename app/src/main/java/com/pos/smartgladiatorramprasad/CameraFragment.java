package com.pos.smartgladiatorramprasad;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Custom camera screen (70% of activity): preview, Fragment RecyclerView, and controls.
 */
public class CameraFragment extends Fragment {

    private static final String TAG = "CameraFragment";
    private static final String FILENAME_PATTERN = "yyyyMMdd_HHmmss_SSS";

    private PreviewView previewView;
    private ImageButton buttonCapture;
    private ImageButton buttonSwitchCamera;
    private ImageButton buttonGallery;
    private TextView permissionMessage;
    private ImageThumbnailAdapter adapter;
    private RecyclerView fragmentRecyclerView;

    private SharedImageViewModel viewModel;
    private ImageCapture imageCapture;
    private ProcessCameraProvider cameraProvider;
    private int lensFacing = CameraSelector.LENS_FACING_BACK;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    hidePermissionMessage();
                    startCamera();
                } else {
                    showPermissionMessage();
                    Toast.makeText(requireContext(), R.string.camera_permission_denied, Toast.LENGTH_LONG)
                            .show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_camera, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        previewView = view.findViewById(R.id.previewView);
        buttonCapture = view.findViewById(R.id.buttonCapture);
        buttonSwitchCamera = view.findViewById(R.id.buttonSwitchCamera);
        buttonGallery = view.findViewById(R.id.buttonGallery);
        permissionMessage = view.findViewById(R.id.permissionMessage);
        fragmentRecyclerView = view.findViewById(R.id.fragmentRecyclerView);

        viewModel = new ViewModelProvider(requireActivity()).get(SharedImageViewModel.class);

        adapter = new ImageThumbnailAdapter(uri -> viewModel.removeImage(uri));
        fragmentRecyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        fragmentRecyclerView.setAdapter(adapter);

        viewModel.getCapturedImages().observe(getViewLifecycleOwner(), uris -> {
            boolean hasImages = uris != null && !uris.isEmpty();
            fragmentRecyclerView.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            adapter.submitList(uris);
            if (hasImages) {
                fragmentRecyclerView.scrollToPosition(0);
            }
        });

        buttonCapture.setOnClickListener(v -> takePhoto());
        buttonSwitchCamera.setOnClickListener(v -> switchCamera());
        buttonGallery.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).scrollActivityGalleryToStart();
            }
            if (viewModel.getCapturedImages().getValue() == null
                    || viewModel.getCapturedImages().getValue().isEmpty()) {
                Toast.makeText(requireContext(), R.string.no_images_yet, Toast.LENGTH_SHORT).show();
            }
        });
        permissionMessage.setOnClickListener(v -> requestCameraPermission());

        if (hasCameraPermission()) {
            hidePermissionMessage();
            startCamera();
        } else {
            showPermissionMessage();
            requestCameraPermission();
        }
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        requestPermissionLauncher.launch(Manifest.permission.CAMERA);
    }

    private void showPermissionMessage() {
        permissionMessage.setVisibility(View.VISIBLE);
        buttonCapture.setEnabled(false);
        buttonSwitchCamera.setEnabled(false);
    }

    private void hidePermissionMessage() {
        permissionMessage.setVisibility(View.GONE);
        buttonCapture.setEnabled(true);
        buttonSwitchCamera.setEnabled(true);
    }

    private void startCamera() {
        var cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext());

        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases();
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Failed to get camera provider", e);
                Toast.makeText(requireContext(), R.string.camera_start_error, Toast.LENGTH_SHORT)
                        .show();
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void switchCamera() {
        lensFacing = (lensFacing == CameraSelector.LENS_FACING_BACK)
                ? CameraSelector.LENS_FACING_FRONT
                : CameraSelector.LENS_FACING_BACK;
        bindCameraUseCases();
    }

    private void bindCameraUseCases() {
        if (!isAdded() || cameraProvider == null || previewView == null) {
            return;
        }

        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        imageCapture = new ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build();

        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build();

        try {
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(
                    getViewLifecycleOwner(),
                    cameraSelector,
                    preview,
                    imageCapture
            );
        } catch (Exception e) {
            Log.e(TAG, "Camera bind failed", e);
            // Revert lens if the requested camera is unavailable.
            lensFacing = (lensFacing == CameraSelector.LENS_FACING_BACK)
                    ? CameraSelector.LENS_FACING_FRONT
                    : CameraSelector.LENS_FACING_BACK;
            Toast.makeText(requireContext(), R.string.camera_start_error, Toast.LENGTH_SHORT)
                    .show();
        }
    }

    private void takePhoto() {
        if (imageCapture == null) {
            Toast.makeText(requireContext(), R.string.camera_not_ready, Toast.LENGTH_SHORT).show();
            return;
        }

        File picturesDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (picturesDir == null) {
            Toast.makeText(requireContext(), R.string.capture_error, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!picturesDir.exists() && !picturesDir.mkdirs()) {
            Toast.makeText(requireContext(), R.string.capture_error, Toast.LENGTH_SHORT).show();
            return;
        }

        String timestamp = new SimpleDateFormat(FILENAME_PATTERN, Locale.US).format(new Date());
        String fileName = "IMG_" + timestamp + ".jpg";
        File photoFile = new File(picturesDir, fileName);

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        buttonCapture.setEnabled(false);
        imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(requireContext()),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                        Uri savedUri = outputFileResults.getSavedUri() != null
                                ? outputFileResults.getSavedUri()
                                : Uri.fromFile(photoFile);
                        viewModel.addImage(savedUri);
                        Toast.makeText(requireContext(), R.string.capture_success, Toast.LENGTH_SHORT)
                                .show();
                        buttonCapture.setEnabled(true);
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Log.e(TAG, "Photo capture failed", exception);
                        Toast.makeText(requireContext(), R.string.capture_error, Toast.LENGTH_SHORT)
                                .show();
                        buttonCapture.setEnabled(true);
                    }
                }
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        previewView = null;
        buttonCapture = null;
        buttonSwitchCamera = null;
        buttonGallery = null;
        permissionMessage = null;
        fragmentRecyclerView = null;
        adapter = null;
        imageCapture = null;
    }
}
