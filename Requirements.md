# 1Click Invoice Maker — Project Requirements & Specification

## 1. Overview
**1Click Invoice Maker** is a fully offline Android invoice generator application built with Kotlin, Jetpack Compose, Material 3, Room Database, and DataStore Preferences. It enables freelancers and small business owners to create, preview, and share professional PDF invoices instantly without cloud dependency.

---

## 2. Core Requirements & Implementation Status

### A. Template System (10 Unique Templates)
- **Requirement:** Replace legacy template system with 10 brand-new, unique invoice template layout styles.
- **Implementation Status:** Completed. The app features 10 distinct layout styles (`modern`, `classic`, `minimal`, `navy`, `emerald`, `sunset`, `purple`, `slate`, `teal`, `charcoal`), each featuring unique header structures, accent colors, and table alignments rendered dynamically via `PdfGenerator`.

### B. UI & Button Design Polish
- **Requirement:** Continuously improve the user interface (UI), ensure buttons are fully responsive across different screen sizes, and refine the design of the `+` action buttons in the TopAppBar header (pill-shaped white containers with bold crimson red text/icons).
- **Implementation Status:** Completed. Header action buttons (`+ New Invoice`, `+ Add Client`, `+ Add Item`) utilize professional Material 3 pill shapes (`RoundedCornerShape(20.dp)`), high-contrast white containers with primary crimson red (`#A00000`) text, and touch-friendly padding.

### C. Business Profile & Details on Invoices
- **Requirement:** Business name, phone, email, and address must appear clearly on all generated PDF invoices.
- **Implementation Status:** Completed. `PdfPreviewScreen` loads business profiles directly from Room DB via `BusinessProfileRepository.getBusinessProfileDirect()` and passes them to `PdfGenerator`.

### D. Bug Fixes & Stability
- **Requirement:** Resolve app crashes, database schema migration issues, draft saving, and mock stubs.
- **Implementation Status:** Completed.
  - Added `.fallbackToDestructiveMigration(true)` to `AppDatabase` to prevent version mismatch crashes.
  - Replaced hardcoded mock stubs ("Ahmed Traders", "$0") with live database data.
  - Fixed draft saving (`status = "DRAFT"` inserted into Room DB).
  - Implemented multi-client selection under "Billed To" with checkboxes and custom due date pickers.
  - Configured app primary theme color to Crimson Red (`#A00000`).

---

## 3. Known Issues & Future Considerations
- **Local Storage Reliance:** All data resides in local SQLite (Room). If users clear app storage, database records are reset. (Mitigation: Planned export/import backup feature in v1.2).
- **AdMob Integration:** AdMob test IDs are configured (`AdConfig.kt`) along with UMP consent management. Ensure production AdMob unit IDs are supplied before Google Play Store release.
