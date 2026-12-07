Build a production-grade, ultra-modern native Android utility app in Kotlin and Jetpack Compose called "QuickQR". The app is designed like an iOS 18 Shortcut / Apple Wallet utility: blazing fast, single-purpose, tactile, and visually refined. Its sole function is converting copied text or links into crisp QR codes with customizable size and export resolution, and saving them directly to the Android Gallery as PNG files.

### 1. Strict Anti-Outdated ("Anti-Jadul") UI/UX Design System
Do NOT generate a generic, dated Android app. Avoid all legacy Material 2 / early Material 3 clichés:
- **BANNED UI PATTERNS:**
  - NO bulky `TopAppBar` with solid colored backgrounds.
  - NO default `OutlinedTextField` boxes with thick gray borders and floating cut-out labels.
  - NO muddy gray drop shadows (`shadowElevation > 2.dp`).
  - NO generic purple/indigo/teal default Material color schemes.
  - NO old-fashioned `RadioButton`, `Checkbox`, or `Spinner` dropdown menus.
  - NO bottom navigation bars, side drawers, splash screens, or multi-screen clutter.
  - NO decorative emojis in UI labels.

- **REQUIRED MODERN DESIGN LANGUAGE (Inspired by iOS 18 Shortcuts, Linear, Things 3, and Arc):**
  - **True Edge-to-Edge Layout:** Call `enableEdgeToEdge()` in `MainActivity.kt` with transparent system bars, using `statusBarsPadding()` and `navigationBarsPadding()` so content flows seamlessly from top to bottom.
  - **Tonal Layering & Hairline Borders:** Create depth using subtle surface contrast and ultra-crisp `1.dp` hairline borders instead of heavy shadows:
    - **Light Theme:** Warm Off-White Canvas (`#F5F5F7`), Pure White Elevated Cards (`#FFFFFF`) with `1.dp` border (`#E5E5EA`), Soft Tonal Input Fill (`#EFEFF4`), Primary Ink (`#111113`), Secondary Ink (`#6E6E73`), Primary Action Fill (`#111113` with `#FFFFFF` text), Success Emerald (`#10B981`).
    - **Dark Theme:** True Obsidian Canvas (`#09090B`), Elevated Carbon Cards (`#141417`) with `1.dp` border (`#242429`), Soft Tonal Input Fill (`#1E1E22`), Primary Ink (`#F5F5F7`), Secondary Ink (`#8E8E93`), Primary Action Fill (`#F5F5F7` with `#09090B` text), Success Emerald (`#10B981`).
  - **Scanner-Safe QR Contrast:** Regardless of Light or Dark mode, the inner QR code canvas MUST always render with a pure white background (`#FFFFFF`) and pure jet-black QR modules (`#000000`) so any camera scans it instantaneously.
  - **Modern Typography:** Clean sans-serif hierarchy with tight letter spacing (`letterSpacing = (-0.5).sp`) on headers, `FontWeight.SemiBold` for section labels, and `fontFeatureSettings = "tnum"` (tabular figures) on all pixel dimensions and file size indicators.
  - **Tactile Spring Micro-Interactions:** Every interactive button and pill must have a subtle press-scale animation (`Modifier.graphicsLayer` animating scale to `0.96f` on press using `spring(dampingRatio = 0.75f, stiffness = 500f)`) paired with `LocalHapticFeedback`.

### 2. Screen Layout & User Flow (Top-to-Bottom Single Screen, All UI Labels in Natural Indonesian)

1. **Minimalist Floating Header:**
   - A clean, transparent horizontal header row (`padding(horizontal = 20.dp, vertical = 12.dp)`).
   - Left: A crisp custom Canvas-drawn minimalist QR corner-bracket icon inside a `36.dp` rounded squircle (`10.dp` radius) + `"QuickQR"` (`20.sp`, `FontWeight.Bold`).
   - Right: A subtle status pill badge (`"Siap"` when empty, `"QR Aktif"` with a subtle emerald dot when text is entered).

2. **Smart Input & 1-Tap Paste Card (`24.dp` Rounded Corners):**
   - **Smart Clipboard Banner (Shortcut Magic):** On app launch and `Lifecycle.Event.ON_RESUME`, inspect Android's `ClipboardManager`. Whenever plain text is detected in the clipboard and differs from the current input, smoothly reveal (`AnimatedVisibility`) a tappable pill bar at the top of the card showing a paste icon + `"Tempel dari clipboard: \"${previewText}\""` (truncated cleanly at 28 chars). Tapping it fills the input and immediately renders the QR code.
   - **Borderless Soft-Tonal Input Field:** Inside the card, place a borderless `BasicTextField` or transparent-indicator `TextField` inside a `#EFEFF4` (Light) / `#1E1E22` (Dark) container (`16.dp` corner radius) with placeholder `"Tempel atau ketik teks / tautan..."`, supporting up to 3 visible lines with smooth scrolling.
   - **Action Row Inside Card:**
     - Prominent tactile **"Tempel"** pill button (`ContentPaste` icon + `"Tempel"`) that reads `ClipboardManager`, replaces the input text, triggers `HapticFeedbackType.TextHandleMove`, and generates the QR immediately.
     - Compact **"Hapus"** pill button (`Close` icon + `"Hapus"`, visible when input is non-empty) to clear everything in one tap.
     - Subtle content-type tag on the right detecting `"Tautan"` (if input starts with `http://`, `https://`, or `www.`) or `"Teks"`.

3. **Hero QR Code Preview Card (`28.dp` Rounded Corners):**
   - Centered showcase card with generous padding (`20.dp`) and `1.dp` hairline border.
   - **Empty State:** When input is blank, render a clean `210.dp` square with a custom dashed rounded border (`1.5.dp` stroke, `20.dp` radius), a minimalist centered QR viewfinder icon, and calm helper text: `"Salin teks atau link, lalu ketuk Tempel untuk membuat QR"`.
   - **Active QR State:** Generate the QR bitmap asynchronously on `Dispatchers.Default` using **ZXing (`com.google.zxing:core:3.5.3`)** with `ErrorCorrectionLevel.M`.
     - Render the QR code inside a pure `#FFFFFF` frame (`20.dp` rounded corners) with smooth `Crossfade` / scale transition (`animateFloatAsState` with spring physics) whenever the content or **Ukuran QR** changes.
     - **Live Spec Pill Bar:** Directly below the QR frame inside the card, display a clean monospaced/tabular metadata pill showing: `"${resolutionPx} × ${resolutionPx} px  •  Ukuran ${sizeLabel}  •  ~${estimatedKb} KB"`.

4. **Tactile Customization Card (`24.dp` Rounded Corners) — Ukuran & Resolusi:**
   Create two custom **Animated Sliding-Pill Segmented Controls** (similar to iOS segmented controls, with an animated white/elevated sliding thumb that glides smoothly using `animateDpAsState` and `spring()`):
   - **Control 1 — "Ukuran QR" (Visual Scale & Quiet Zone Margin):**
     - **Kecil** (Compact quiet zone `1` module, preview scale `0.78f` — ideal for tight spaces)
     - **Sedang** (Balanced quiet zone `3` modules, preview scale `0.90f` — selected by default)
     - **Besar** (Wide quiet zone `5` modules, preview scale `1.0f` — optimal for scanning from a distance)
     - Selecting an option immediately animates the QR preview size and updates the exported quiet-zone framing.
   - **Control 2 — "Resolusi" (PNG Output Pixel Dimensions):**
     - **Rendah** (Subtitle: `512 px`)
     - **Sedang** (Subtitle: `1024 px` — selected by default)
     - **Tinggi** (Subtitle: `2048 px`)
     - Selecting an option immediately updates the pixel dimension readout and sets the exact output resolution for the saved PNG.

5. **Bottom Primary Action Dock:**
   - Full-width tactile primary CTA button (`58.dp` height, `18.dp` corner radius) labeled **"Simpan ke Galeri"** with a crisp `Download` icon (smoothly disabled at `0.38f` alpha when input is empty).
   - **Lossless PNG Export to Android Gallery (`MediaStore`):**
     - Generate a fresh high-precision `Bitmap` at the exact chosen resolution (`512x512`, `1024x1024`, or `2048x2048`) with the chosen quiet-zone margin, pure `#FFFFFF` background, and `#000000` modules (using nearest-neighbor / crisp integer module scaling so QR edges are razor-sharp with zero anti-aliasing blur).
     - Save via `MediaStore.Images.Media` using `Bitmap.CompressFormat.PNG` (`quality = 100`), `DISPLAY_NAME = "QuickQR_${resolution}px_${System.currentTimeMillis()}.png"`, `MIME_TYPE = "image/png"`, and `RELATIVE_PATH = Environment.DIRECTORY_PICTURES + "/QuickQR"` (using `IS_PENDING = 1` during write and updating to `IS_PENDING = 0` afterward so it appears immediately in Google Photos / Android Gallery on Android 10–15+ without requiring storage permissions; also handle Android 9 gracefully).
   - **Instant Tactile Confirmation:**
     - Upon successful save, trigger `HapticFeedbackType.LongPress`, smoothly animate the button background to Emerald (`#10B981`) with a `Check` icon and label **"Tersimpan di Galeri"** for 2.2 seconds, and show a modern floating Snackbar with a **"Buka"** action button that opens the saved PNG in the Gallery via `Intent.ACTION_VIEW`.

### 3. Technical & Build Requirements
- **Android Share Target:** Configure `Intent.ACTION_SEND` (`text/plain`) on `MainActivity` in `AndroidManifest.xml` so sharing any URL or text from Chrome, WhatsApp, or other apps opens QuickQR with the QR code already generated.
- **Dependencies in `app/build.gradle.kts`:**
  - `implementation("com.google.zxing:core:3.5.3")`
  - `implementation("androidx.compose.material:material-icons-extended")`
  - `implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")`
  - `implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")`
- **Clean Architecture:** Implement complete, compilable Kotlin code with zero placeholders or `TODO`s, keeping all QR encoding on `Dispatchers.Default` and `MediaStore` I/O on `Dispatchers.IO`.