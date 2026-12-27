# 1Click Invoice Maker — Conversation Summary & Chat Log

## Summary of Interaction & Development Milestones

### 1. Project Initialization & Architecture Setup
- **App Goal:** Fully offline Android invoice generator app matching professional design stubs pixel-close.
- **Tech Stack:** Jetpack Compose, Material 3, MVVM Architecture, Room Database (KSP), DataStore Preferences, and Android PDF Document / PdfRenderer.
- **Theme:** WhatsApp & Crimson Red inspired primary color (`#A00000`), light gray background (`#F2F2F2`), and white rounded cards.

### 2. Iterative Feature Development & Refinements
- **Phase 1-8 (Core Screens & Data):** Built Onboarding (Screen 1), Invoices (Screen 2), Clients (Screen 3), Items (Screen 4), Settings (Screen 5), Add Client & Item Sheets (Screen 6), New Invoice Details & Summary (Screens 7 & 8), Template Picker (Screen 9), PDF Preview with `PdfRenderer` (Screen 10), and Invoice Details (Screen 11).
- **Layout & Header Refinements:** Removed bottom Floating Action Buttons (FABs) and placed clean white rounded pill action buttons (`+ New Invoice`, `+ Add Client`, `+ Add Item`) in the red TopAppBar header right next to the search icon.
- **Settings & Business Profile:** Connected business profile setup during onboarding and settings editing directly to Room database. Removed unnecessary ABOUT rows.
- **New Invoice Enhancements:** Implemented multi-client selection under "Billed To" with checklist support, custom due date selection, item picker sheet, and robust draft persistence (`status = "DRAFT"` saved to Room DB and displayed live on the Invoices screen).
- **Template System:** Implemented 10 unique, functional PDF invoice templates with visual sample preview cards and dynamic accent color generation.
- **PDF Preview & Actions:** Integrated native `PdfRenderer` for real-time visual PDF previews. Replaced text labels in the sticky bottom bar with clean action icons (Share, Save, Print).
- **Pre-populated Example Data:** Added a Room database callback to automatically insert sample items (Logo Design, Web Development, Consultation, Maintenance) and a sample client (Ahmed Traders) on first launch.

### 3. Version Control & Repository Push
- Initialized Git repository, configured user identity, committed all source files, and successfully pushed the complete project to GitHub at `https://github.com/thexhuzaifa/1clickinvoice` (`main` branch).

---

## Need Attention
- **Dec 27 - Pre-release audit (version 1.7, code 8).**
  - **Release build:** R8 shrinking and obfuscation are on (release APK went from about 27 MB debug to 4.5 MB). The release APK and AAB build cleanly and the classes Android loads by name (database, reminder worker, activity) are kept. Release signing is read from a `keystore.properties` file in the project root if you create one (storeFile, storePassword, keyAlias, keyPassword); it and any .jks file are in .gitignore. Without it, sign in Android Studio with Build > Generate Signed App Bundle as before.
  - **Crashlytics:** added. It switches on only when you put your own `google-services.json` in the `app/` folder; without it the app builds and runs normally. I checked both ways.
  - **Target SDK and permissions:** the app targets API 37; Google Play needs API 36 for new apps since Aug 31, 2026. Removed the unused FOREGROUND_SERVICE permission that WorkManager added. Remaining permissions: internet, network state, notifications, wake lock (reminders), and the ad ID ones from AdMob.
  - **Edge cases fixed:** editing an invoice now waits for the saved invoice before showing the form (it could open empty); the new invoice form, client, item and business sheets keep what you typed on rotation and when Android closes the app in the background; buttons grow with large font sizes instead of cutting text; long invoice numbers, client names and currency names no longer push other text off the row; the app stays in its light design when the phone is in dark mode (before, some text could turn light on white cards) and status bar icons are white on the red bar.
  - Tests: 38 unit tests pass, debug and release builds pass, lint 0 errors.
  - **Your steps before release:**
    1. Firebase: create a project, add the Android app `com.invoice.oneclick`, download `google-services.json` into `app/`, rebuild.
    2. AdMob: real app ID and ad unit IDs are still needed (`AdConfig.kt` and the manifest have Google test IDs).
    3. Keystore: keep the upload keystore and its passwords backed up somewhere safe outside the project.
    4. Data safety form: data is not shared or sold for the app itself; declare what Google services collect: AdMob (device or other IDs, app interactions, diagnostics for ads) and Crashlytics (crash logs, diagnostics, installation ID), all encrypted in transit; invoices, clients and business details stay on the device. The privacy policy (app and web) should mention Crashlytics; the in-app one now does, please add it to the web page.
    5. Closed testing with at least 12 testers for 14 days if the developer account is a new personal account.
- **Dec 27 - WhatsApp sharing and partial payments (version 1.6, code 7).**
  - **Send on WhatsApp:** green button on the invoice details screen and on the PDF preview. One tap makes the PDF and opens WhatsApp with the file and a short message (total, paid, balance due, due date). If the client's phone has a country code (or starts with 0 and your business phone starts with +92 or another code), WhatsApp opens that client's chat directly; otherwise WhatsApp asks which chat. If both WhatsApp and WhatsApp Business are installed, the app asks which one. Without WhatsApp, the normal share sheet opens.
  - **Partial payments:** "Record payment" on the invoice details screen (amount pre-filled with the balance, optional note like Cash or Bank transfer, "Paid in full" shortcut). Each payment is listed with its date and can be deleted. Invoices are now Unpaid, Partly paid (blue badge), Paid or Overdue, worked out from the payments. The balance due shows on the details screen (with a progress bar), on the invoice list ("Paid Rs 4,000 · Due Rs 6,000"), in the PDF (Amount paid and Balance due under the total) and in the WhatsApp message. "Total unpaid" now adds up balances, "Paid this month" counts payments made this month, and there is a "Partly paid" filter. Swipe "Mark as paid" records a payment for the rest. Reminders only count invoices that still have a balance. Editing an invoice keeps its payments. Currency conversion also converts payments.
  - **Your existing data is kept:** the database moves from version 2 to 3 with a migration; invoices already marked paid get one payment for their full total, so they stay paid.
  - Tests: 38 unit tests pass, debug build passes, lint 0 errors.
  - Please check on your phone: update over the old version (not a fresh install) and check old paid invoices still show Paid, record a part payment, send an invoice on WhatsApp to a client with and without a +92 number.
- **Dec 27 - Live currency rates, More apps, privacy policy, app version (version 1.5, code 6).**
  - **Currency:** changing the currency in Settings now gets today's exchange rate (ExchangeRate-API, no key; free Currency API on jsDelivr as backup), shows "1 USD = ... PKR" with the update time, and on Convert changes all item prices, invoice line prices and invoice totals to the new currency (yen without decimals). The last rates are saved on the phone, so it also works offline with the saved rate. With no internet and no saved rate you can try again or change only the symbol. The currency dialog and the Settings screen both say that changing the currency converts values at the real exchange rate. Also fixed: the home screen showed "R" for Rs and "C" for C$, and the Notifications screen always showed "$".
  - **More apps:** new row in Settings > About; opens the Play Store search "pub:Ladd.Tech" (browser if the Play Store app isn't there).
  - **Privacy policy:** new row in Settings > About. The policy now shows inside the app first, then the web link and an "Open in web" button for https://sites.google.com/view/privacy-policy-1clickinvoice/home. The in-app text follows your web policy and adds the parts the app now does: exchange rates, notifications, photo picker. Please add the "Currency exchange rates" and "Notifications" parts to the web page too so both match.
  - **App version:** shown at the bottom of Settings, for example "Version 1.5 (6)", read from the build.
  - Tests: 28 unit tests pass, debug build passes, lint 0 errors. The live rate download could not be tried from my machine (the rate sites are blocked here), so please change the currency once on your phone with internet on.
- **Dec 27 - Setup screen redesign and notification fixes (version 1.4, code 5).** Your 4 points:
  - **Setup Business screen:** new design. Red welcome header with the form in a white card on top of it, logo picker with a camera badge, icons in every field, "Business details" and "Invoice defaults" sections, an error if the business name is empty, and a tax field that only takes 0 to 100. It is responsive: one column on phones, two panels (welcome on the left, form on the right) on tablets and in landscape, the form never gets wider than a readable size, it scrolls, it stays above the keyboard, and what you typed is kept when you rotate. Dark mode colors work too.
  - **Notification permission:** now asked once, right after you tap Get started on the setup screen (Android 13+). The bell no longer asks; it just opens the Notifications screen. If notifications are off, that screen shows a "Phone notifications are off" card with a Turn on button (permission dialog, or the app's notification settings if Android won't show the dialog again).
  - **Tapping a notification:** now opens the app on the right screen. One unpaid or overdue invoice opens that invoice; more than one opens the Notifications list (the notification also lists them). Works when the app is closed, in the background or open. The reminder now uses the same rule as the Notifications screen, so paid and draft invoices with a past due date are no longer counted.
  - **Notification icon:** the bell is gone. The small icon is now a white version of your app logo (the invoice page with the 1 badge), shown in the app's red where Android uses a color.
  - Tests: 22 unit tests pass, debug build passes.
  - Please check on your phone: fresh install, finish setup (the permission dialog should appear right after Get started), rotate the phone on the setup screen, and try a tablet or landscape. The reminder check runs every 6 hours; to see one sooner, make an unpaid invoice with a past due date, find the job id with `adb shell dumpsys jobscheduler | grep -A3 oneclick`, run `adb shell cmd jobscheduler run -f com.invoice.oneclick <id>`, then tap the notification with the app closed, in the background and open.
- **Dec 22 - Header + button back to before, Quick Actions removed (commit 860e9ed).** As you asked: the New Invoice / Add Client / Add Item header buttons are back to your frosted pill with the round white + (same as your commit 75668eb), and the Quick Actions section is gone from the home screen. The welcome header, the summary cards and Recent Invoices stay. Tests pass and the build is clean. Please check it on your phone and reply here if anything else should change.
- **AdMob production IDs:** please send the real AdMob app ID and ad unit IDs before the Play Store release. `AdConfig.kt` still has placeholders and the manifest has Google's test app ID.

## Already Read
- **Dec 22 - Your 3 points are done, please test (commit d23ada9).**
  - **Business setup screen on every open:** fixed. The app used to start on the setup screen for the first moment of every launch, before it had read whether setup was finished, and finishing setup could also cancel saving the business profile. Now it waits for both, shows a short loading spinner, and picks the first screen once. If a business profile is already saved, setup is treated as done.
  - **UI:** the Invoices home now follows the 1Click PDF Maker sample you shared: curved red "Welcome" header with the business name, the two summary cards, a "Quick Actions" section (Create Invoice, Add Client, Items) and a "Recent Invoices" section with search, filters and the list. Invoice cards now show the due date (or created date) instead of the word "Created", and "Paid this month" now counts only this month's payments.
  - **Header + button:** the New Invoice / Add Client / Add Item buttons now look like your image: light peach pill, icon, bold label and a round dark-brown + button. I kept your colors from the image; tell me if you want them in the app's red instead.
  - I also fixed two small things from the last commits: the New Invoice header button now opens a clean new invoice, and the template picker now shows the invoice's saved template as selected.
  - Tests: 14 unit tests pass, debug build passes, lint 0 errors.
  - Please check on your phone: close and reopen the app (setup should not come back), and on a fresh install finish setup once and reopen.
  - (Answered Dec 22: Huzaifa said everything else is fine.)
- **Dec 21 - Requirements.md work is done, please test (commit c52663a).** I checked every requirement against the code and fixed what was missing or broken:
  - **Templates (A):** the template picker was passing the template name as the invoice id, so the preview showed an empty invoice and the chosen template was never saved. Now the choice is saved on the invoice and the preview opens that invoice. The 10 templates were the same layout in different colors; now each one has its own layout (banner, classic boxed, minimal split, executive sidebar, emerald band, sunset strip, royal grid, slate dark, teal rounded, charcoal bold). "Executive" was also falling back to the default style.
  - **PDF:** long invoices now continue on extra pages (before, items past the first page were cut off), amounts keep cents (99.50 was printed as 99), long names and addresses no longer run over other text, and the due date and all client names show.
  - **Save and Print:** both buttons on the PDF preview did nothing. Save now opens the phone's file picker to save the PDF, and Print opens the Android print dialog.
  - **Business details (C):** phone, email and address now all show on every template.
  - **New invoice (D):** the issue date and due date picked on screen were not saved; now they are. The invoice number was always INV-0001; now it follows the prefix from Settings (INV-0001, INV-0002, ...). Default tax and notes come from the business profile. Price, discount and tax fields accept decimals.
  - **Edit:** the Edit button opened a blank invoice; it now opens the saved invoice or draft and updates it.
  - **Currency:** screens showed "$" even for Rs. They now use the currency from Settings.
  - Unit tests: 14 pass. Debug build passes, lint has 0 errors.
  - Please run the app on your phone and check: create an invoice, pick each template, Save and Print, edit a draft. Reply here with anything that looks wrong.
  - (Answered Dec 22: Huzaifa said everything else is fine.)
- I have started working on the app. I read Requirements.md and Chats.md, and every item there is marked as completed. Please write the new work you want done under this heading, one feature at a time. (Answered: work is taken from Requirements.md.)
