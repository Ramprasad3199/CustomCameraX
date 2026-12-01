# Custom Camera Task

Custom CameraX screen in a Fragment, with captured thumbnails synced across **two** horizontal RecyclerViews (Activity + Fragment).

## 📸 Screenshots
<img width="1404" height="720" alt="Custom Camera" src="https://github.com/user-attachments/assets/344d0cb9-0b73-40a9-a92d-2a990eb95a1e" />



## How to run

1. Open the project in Android Studio.
2. Sync Gradle.
3. Run on a physical device or emulator with a camera.
4. Grant **Camera** permission when prompted, then tap the capture button.

## Layout

```
MainActivity
├── Activity RecyclerView          (shared thumbnail strip)
└── CameraFragment
    ├── Fragment RecyclerView      (~30% of Fragment)
    ├── CameraX PreviewView        (~70% of Fragment)
    └── Capture Button
```

## Image storage approach

Captured photos are saved as JPEG files in the **app-specific Pictures directory**:

```
Android/data/com.pos.smartgladiatorramprasad/files/Pictures/
```

Accessed in code via:

```java
context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
```

Each capture gets a unique filename such as `IMG_20261202_143015_123.jpg`.

This location:

- Does **not** require legacy storage permissions
- Is private to the app
- Is cleared when the app is uninstalled

## How references are shared between the two RecyclerViews

There is **one** shared list — not two separate lists.

1. `SharedImageViewModel` (Activity-scoped) holds:

   ```java
   MutableLiveData<List<Uri>> capturedImages;
   ```

2. After CameraX saves a file, its `Uri` is added with `viewModel.addImage(uri)`.
3. `MainActivity` and `CameraFragment` both obtain the same ViewModel via `ViewModelProvider(activity)` and observe `getCapturedImages()`.
4. Both use `ImageThumbnailAdapter` (Glide) to show thumbnails.
5. Delete removes the URI from the LiveData list **and** deletes the file on disk, so both RecyclerViews refresh automatically.

```
Capture → save file → Uri → SharedImageViewModel
                              ├── Activity RecyclerView
                              └── Fragment RecyclerView
```

## Permissions and errors

- Runtime `CAMERA` permission via `ActivityResultContracts.RequestPermission`
- Denied permission: message UI + disabled capture; tap message to retry
- Camera bind / capture failures: Toast + log (no crash)

## Tech stack

| Area | Technology |
|------|------------|
| Camera preview | CameraX `PreviewView` |
| Image capture | CameraX `ImageCapture` |
| Thumbnails | `RecyclerView` + Glide |
| Shared list | Activity-scoped `ViewModel` + `LiveData` |
| Language | Java |
