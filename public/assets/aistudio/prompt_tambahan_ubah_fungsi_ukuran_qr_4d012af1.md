Update ONLY the QR size/complexity feature in the existing QuickQR app while keeping the rest of the modern UI, clipboard auto-paste, PNG resolution selector (`512 px`, `1024 px`, `2048 px`), and Gallery saving flow intact:

1. **Change "Ukuran QR" from Visual Display Scaling to QR Matrix Complexity & Error Correction:**
   - Keep the QR code preview container at a consistent, clean hero size (e.g., `210.dp` square) instead of shrinking or enlarging the preview frame.
   - Re-purpose the first segmented control so it controls the **QR pattern complexity and damage resistance** using ZXing's `EncodeHintType.ERROR_CORRECTION`:
     - **Rendah** (subtitle: `Simpel`) -> Sets `ErrorCorrectionLevel.L` (~7% recovery). Uses minimal redundant data so the QR code has fewer, larger squares and the simplest possible pattern.
     - **Sedang** (subtitle: `Seimbang` — default) -> Sets `ErrorCorrectionLevel.M` (~15% recovery). Produces a balanced pattern density for everyday scanning.
     - **Tinggi** (subtitle: `Tahan Rusak`) -> Sets `ErrorCorrectionLevel.H` (~30% recovery). Embeds maximum error-correction redundancy so the QR pattern becomes noticeably denser and more intricate, remaining scannable even if up to 30% of the QR code is scratched, dirty, partially covered, or damaged.

2. **Ensure Dynamic Matrix Generation & PNG Export Sync:**
   - In `QRCodeWriter().encode()`, make sure `EncodeHintType.QR_VERSION` is NOT hardcoded so ZXing dynamically scales the matrix complexity based on the selected `ErrorCorrectionLevel` (`L`, `M`, or `H`) and text length.
   - Switching between `Rendah`, `Sedang`, and `Tinggi` must immediately re-generate the QR `BitMatrix` on `Dispatchers.Default` so the user visually sees the pattern become simpler or denser in real time.
   - Ensure the "Simpan ke Galeri" PNG export uses the currently selected `ErrorCorrectionLevel` (`L`, `M`, or `H`) together with the selected pixel resolution (`512`, `1024`, or `2048` px), and include the complexity tag in the saved filename (e.g., `QuickQR_1024px_TahanRusak_...png`).

3. **Update Labels & Live Spec Indicator:**
   - Update the first segmented control title to `"Ukuran & Ketahanan QR"` with the three options:
     - `Rendah` (`Simpel`)
     - `Sedang` (`Seimbang`)
     - `Tinggi` (`Tahan Rusak`)
   - Update the metadata pill below the QR preview to reflect the active mode, such as `"1024 × 1024 px  •  Simpel (7%)"`, `"1024 × 1024 px  •  Seimbang (15%)"`, or `"1024 × 1024 px  •  Tahan Rusak (30%)"`.