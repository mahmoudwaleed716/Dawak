# Changelog

## Phase 1: Expandable Sehhaty Drawer & Direct Health Navigation
- **DONE**: Made "Sehhaty" an expandable item in the side navigation drawer with smooth animation, rotating chevron, and persistent expanded state. Listed all health services and removed intermediate Hub screen and top tab chips.

## Phase 2: Behind Dawak Pharmacy Info & Maps Integration
- **DONE**: Removed "About Dawak" from the navigation drawer, keeping only "Behind Dawak". Added modern glass card showing pharmacy owner, pharmacist, pharmacy name, and address with colorful icons and staggered animations, plus "Open in Maps".

## Phase 3: Team Nova Bolt Logo Dialog & Facebook Link
- **DONE**: Made the "Team Nova Bolt" title on the "Behind Dawak" page clickable, opening an animated glass dialog with the Nova Bolt logo and Facebook link button.

## Phase 4: Settings Screen Redesign & Bottom Sheet Time Pickers
- **DONE**:
  - Redesigned the Settings screen with modern glass cards (`RoyalGlassCard`) in sections over the calm app background.
  - Language options implemented as an animated Segmented Control.
  - Notification rows (medication reminders, daily health tip, water reminder) updated with custom Switches and colorful 3D icons.
  - Reminder times shown as interactive Chips that open time pickers inside `ModalBottomSheet`.

## Phase 5: Appearance Screen Redesign & Elderly Mode Card
- **DONE**:
  - Redesigned the Appearance screen in the same modern style as Settings.
  - Created 3 theme preview cards (Follow device, Light, Dark) with real miniature UI previews, glowing borders, and checkmarks when selected.
  - Elderly (Senior) mode redesigned as a separate card with a live preview of larger text and buttons.

## Phase 6: Data Vault (Privacy) Screen Enhancement
- **DONE**:
  - Assigned a unique accent color and thematic icon to each vault item cell.
  - Added spring-animated lock unlocking transitions (`Lock` to `LockOpen`) on tap.
  - Improved background gradients, particle animations, spacing, readability, and detail panel presentation.

## Phase 7: Terms & Conditions Rx Prescription Redesign
- **DONE**:
  - Redesigned Terms & Conditions into an authentic Rx prescription sheet format with distinct medical section icons and text layout.
  - Implemented the "Sign to agree" button behavior: when tapped or when returning after signing, the button disappears and an animated "Approved ✓" stamp appears with the signing date.
  - Integrated Firestore acceptance persistence under `users/{uid}/termsAcceptance/agreement`.
  - Replaced background with a soft, eye-friendly light 4D medical background featuring floating capsules, medicine pills, and Rx symbols with parallax depth.

## Phase 8: User Guide Hologram Style Redesign
- **DONE**:
  - Redesigned User Guide into a distinctive holographic sci-fi medical style unlike other screens in the app.
  - Implemented holographic glass cards with glowing neon edges and animated continuous shimmer sweeps.
  - Created a smooth, glowing ECG heartbeat waveform that dynamically moves along with the steps.
  - Designed a cyber-medical dark hologram background with grid lines and floating nodes.

## Phase 9: My Medical Bookings Bottom Segmented Bar
- **DONE**:
  - Removed the top filter bar (`LazyRow` of filter chips) from "My Medical Bookings".
  - Replaced it with a modern, floating bottom Segmented Bar (`bottomBar`) featuring smooth animated active state selection.

## Phase 10: Performance & Animation Optimizations
- **DONE**:
  - Verified and ensured lifecycle-aware pausing of background animations when screens are not visible (`isLifecyclePaused` / `LifecycleEventObserver`).
  - Automatically lightened effects and scaled down particle quality tiers on low-end devices (`Runtime.getRuntime().availableProcessors() <= 4`).
  - Added stable keys (`key = { it }`) to LazyRow items in OrdersScreen.
  - Verified successful compilation with no errors.

## Phase 13: "My Medicines" (أدويتي) Favorite Medicines
- **DONE**:
  - Added animated heart button (`FavoriteHeartButton`) with spring pop & halo glow to every `ProductCard` (Catalog & Home search) and `ProductDetailScreen` top bar.
  - Added "My Medicines" (`أدويتي`) item to the side navigation drawer (`DawakNavigationDrawer`) with a colorful rose-coral 3D icon and live saved count badge, kept strictly separate from "Sehhaty" dose tracking.
  - Built the modern glass `FavoriteMedicinesScreen` over the app's animated background featuring a top glass search bar, glass medicine cards (image, localized name, price, "Add to cart" button with confirmation animation, explicit remove button), swipe-to-remove (`SwipeToDismissBox`), smooth item enter/exit/placement animations, and an animated floating-heart empty state with a "Browse Medicines" CTA.
  - Implemented Firestore persistence per authenticated user UID under `users/{uid}/favoriteMedicines/{favoriteId}` (`FavoriteMedicinesRepository` + `PharmacyViewModel`) with Google Sign-In cloud sync banner when unauthenticated and seamless sync upon sign-in.
  - Hardened `/firestore.rules`, `/firebase-blueprint.json`, and `/firestore.test.js` to enforce strict owner-only read/write/delete access and schema validation on `favoriteMedicines`.
  - Added complete Arabic and English localization and verified build passes with `compile_applet`.

## Phase 11: Simple Order Handling (Delivery / Pickup & Single Pharmacist Action)
- **DONE**:
  - Updated customer checkout (`OrdersScreen`): tapping "Place order" opens a Royal Medical Blue glass modal sheet with **exactly two options** — "Home delivery" (`التوصيل للمنزل`) and "Pick up from the pharmacy" (`الاستلام من الصيدلية`). Home delivery uses saved addresses (or prompts for an address if missing and saves it), while pharmacy pickup requires no address and sets delivery fee to free.
  - Added real-time Firestore orders layer (`OrdersRepository` + `PharmacyViewModel`) saving orders to `orders/{orderId}` with `fulfillment` (`"delivery"` or `"pickup"`), `status` (`"received"` -> `"on_the_way"` / `"ready_for_pickup"`), items, quantities, and customer details, with real-time snapshot listeners for both customer and pharmacist.
  - Updated the Pharmacist Dashboard Orders tab (`OwnerDashboardScreen`) to show full order details (items, quantities, customer info, payment method, chosen fulfillment method, and address for delivery) with **only ONE action button** matching `fulfillment`:
    - Delivery: `"Order received - preparing and on the way"` (sets status `"on_the_way"`).
    - Pickup: `"Order is ready - you can come pick it up"` (sets status `"ready_for_pickup"`).
  - Wired real-time customer notifications (`MainActivity` + `NotificationHelper` + in-app toast) and live status updates in "My Orders" using Firestore snapshot listeners (no Cloud Functions or paid services), fully localized in Arabic and English with Light/Dark theme support.
  - Hardened `/firestore.rules`, `/firebase-blueprint.json`, and `/firestore.test.js` (Test #17) so only the order owner or pharmacist can read orders and **only the pharmacist** can update order status (strictly matching `fulfillment`).
  - Verified build passes cleanly with `compile_applet`.

## Phase A: Terms & Conditions Visual Redesign (Dark & Light Mode)
- **DONE**:
  - Removed the broken hardcoded pale background and dark-navy text that caused washed-out grayish-blue cards and unreadable text in dark mode; rebuilt `TermsPrescriptionScreen` over the app's calm animated background with deep dark glass cards (`RoyalGlassCard` with `elevatedSurface = isDark`), clear borders, and high-contrast theme-aware typography for both Dark and Light modes (plus Senior Mode scaling).
  - Created a distinctive interactive layout: frosted glass top bar with a live pinned reading progress bar, a Hero Rx card with an animated floating 3D Rx emblem and 7 tappable color-coded chapter pills, and interactive section cards with colorful 3D gradient icon badges, luminous accent spines, 2-line preview snippets, smooth spring expand/collapse, and per-clause "Read" indicators.
  - Added a lightweight, zero-allocation 4D parallax layer (`TermsLight4DParallaxLayer`) with slow-floating capsules and Rx symbols that responds gently to scroll depth, pauses automatically when backgrounded, and lightens density on low-end devices.
  - Preserved all Terms & Conditions content unchanged and kept the "Sign to agree" behavior: tapping smoothly replaces the button with an animated circular "Approved ✓" stamp and date, persisted under `users/{uid}/termsAcceptance/agreement` in Firestore (now backed by deployed owner-only rules in `/firestore.rules`) and restored automatically when returning.
  - Verified build passes cleanly with `compile_applet` and deployed updated Firestore rules.

## Phase B: User Guide Redesign & Medicine Solar-System Orbit
- **DONE**:
  - Removed the "Holographic Guide" / "HOLO-GUIDE" / "الدليل الهولوغرافي" badge and all "holographic" text/labels from `UserGuideJourneyScreen`, and removed the old dark sci-fi background override.
  - Rebuilt the User Guide screen in the app's unified calm animated background (`DawakInteractiveBackground`) and frosted glass style (`RoyalGlassCard`) with full Dark Mode, Light Mode, and Senior Mode support.
  - Preserved all 6 existing steps and their exact Arabic and English content with smooth `AnimatedContent` slide/scale/fade transitions, RTL-aware horizontal swipe gestures, tappable step progress dots, a pinned top progress bar, and Previous / Next / Start Now controls.
  - Built a decorative bottom `MedicineSolarSystemStage`: 10 orbiting medicines (two-tone capsules, scored pills, and mini bottles) revolving smoothly around a luminous medical-cross sun core on 3 tilted orbital rings with soft glow and 4D depth (perspective scaling, alpha, vertical harmonic wave, step-reactive parallax, and back-to-front Z-sorting).
  - Engineered for zero lag: single `Canvas` with pre-allocated `FloatArray`/`IntArray` buffers (zero per-frame allocations, no heavy blur filters), automatic pause when screen is backgrounded (`ON_RESUME`/`ON_PAUSE`), reduced object count on mid/low-end devices (`<= 4` CPU cores), and static/disabled orbit on ultra-low-end devices (`<= 2` CPU cores) or when reduced motion / Senior Mode is active.
  - Verified zero remaining "holographic" text occurrences and confirmed build passes cleanly with `compile_applet`.

## Phase C: Side Drawer Changes ("My Medicines" & "Sehhaty")
- **DONE**:
  - Updated "My Medicines" (`أدويتي`) in `DawakNavigationDrawer` from red/rose to a calm teal/turquoise gradient (`Drawer3DTokens.CalmTealTop` -> `CalmTealBottom`) with a matching calm teal count badge (`badgeColor`) so it stands out distinctly from both Emergency (red) above and Sehhaty (royal blue/navy) below.
  - Moved "My Medicines" (`أدويتي`) into its own glass group card positioned directly below "Emergency" (`طوارئ`) and directly above "Sehhaty" (`صحتي`), leaving Emergency's position and red styling untouched.
  - Changed "Sehhaty" (`صحتي`) to always start collapsed (`sehhatyExpanded = false`) on app launch and first drawer open in a session, expanding only when tapped with its existing smooth animation and without persisting expanded state across launches.
  - Verified build passes cleanly with `compile_applet`.

## Phase D: Behind Dawak Clickable "Team Nova Bolt" & Animated Glass Logo Dialog
- **DONE**:
  - Made the "Team Nova Bolt" title pill on `BehindDawakScreen` interactive and clickable (with 48dp touch target, luminous glass pill styling, spring press feedback, and haptic tap) so tapping it opens `NovaBoltDialog`.
  - Replaced the heavy `AlertDialog` with a lightweight, smooth animated glass `Dialog` (`RoyalGlassCard` with spring scale + fade entrance, respecting reduced motion and Dark/Light/Senior modes).
  - Displayed the attached Nova Bolt logo (`R.drawable.nova_bolt_logo`) large and crisp with a lightweight pulsing dual-tone red/cyan/blue soft glow halo (GPU alpha only, no heavy blur).
  - Reused the existing project Facebook link (`TEAM_NOVA_BOLT_FACEBOOK_URL = "https://www.facebook.com/share/1DLcQeAXZJ/"`, matching `MainActivity.kt`) on the "Visit our Facebook page" (`زيارة صفحتنا على فيسبوك`) button below the logo.
  - Added a compact circular glass close (`×`) button at the top-end corner of the dialog and updated `BackHandler` to play cleanly with the dialog.
  - Verified build passes cleanly with `compile_applet`.

## Task Phase 1: "Healthcare" (الرعاية الصحية) Drawer Group & Account-Synced "My Medicines" (أدويتي)
- **DONE**:
  - Renamed the expandable drawer group from "صحتي" / "My Health" to "الرعاية الصحية" / "Healthcare" (`AppStrings.kt`, `DawakNavigationDrawer.kt`), kept collapsed on app open and expandable on tap.
  - Updated `DrawerSehhatyExpansionCard` to show the two buttons inside the Healthcare group: "صحتي" (opens the existing health section) and "أدويتي" (opens the favorites page with calm teal/turquoise styling), and removed the standalone "أدويتي" item from its old position.
  - Added a floating glass bottom navigation bar (`MyHealthFloatingBottomBar`) inside `MyHealthContainerScreen` so all 6 existing "صحتي" services (Today & Medications, Schedule, Refills, Daily Tracking, Health Profile, Women's Health) remain directly accessible with zero lost features.
  - Removed the "Sign in with Google / sync" card and all Google Sign-In UI/imports from `FavoriteMedicinesScreen.kt`, keeping the glass design and Arabic RTL intact.
  - Connected `FavoriteMedicines` (`PharmacyViewModel.syncFavoritesListener` + `MainActivity`) directly to the logged-in app account's Firestore `users/{ownerKey}/favoriteMedicines` subcollection so favorites save automatically and sync across devices without Google Sign-In.
  - Updated `/firestore.rules` (`isFavoriteOwner`) and `/firestore.test.js` (Test #16 passed against local Firestore emulator verifying both direct UID and cross-device logged-in app-account ownership while denying other users, pharmacist, and unauthenticated requests), deployed rules, and verified the Android build passes cleanly with `compile_applet`.

## Task Phase 4: Side Menu Restructuring
- **DONE**:
  - Restructured the side navigation drawer (`DawakNavigationDrawer.kt` + `DrawerSehhatyExpansionCard.kt`) exactly as requested:
    1. "الرعاية الصحية" is now a clean section label only (non-tappable heading, matching "التطبيق" and "المساعدة والمعلومات").
    2. Directly under the label, placed three separate full-width glass cards in order: **صحتي** (accordion card expanding in place to show all 6 health sub-items: اليوم والأدوية، جدول الجرعات، إعادة التعبئة، متابعتي اليومية، الملف الصحي، and صحة المرأة for female accounts), **أدويتي** (opens the favorites page linked to the app account), and **إسعافات أولية** (opens First Aid).
    3. Maintained the emergency card (`طوارئ`) right under the account hero card.
    4. Maintained the "التطبيق" section (Settings, Appearance), "المساعدة والمعلومات" section (Behind Dawak, contact us, user guide, terms, privacy), logout card, and footer in their correct respective order.
  - Verified build passes cleanly with `compile_applet`.

## Task Phase 6: Smart Search in Medicines Section
- **DONE**:
  - Implemented smart search dropdown panel in `CatalogFilterSection.kt` (`CatalogFilterCard`) for the medicines and skincare sections.
  - When the search box is focused and empty, displays the user's recent searches (saved per user via Firebase UID in SharedPreferences, max 8 items, with a "Clear All" button).
  - While typing a medicine name, shows live suggestions of matching and similar medicines (partial match, tolerant to small typos using Levenshtein distance and fuzzy matching, supporting both Arabic and English names).
  - Kept fast and light by filtering locally on the section products and capping suggestions at max 6 items.
  - Verified successful compilation with `compile_applet`.

## Task Phase 10: "إسعافات أولية" (First Aid) Screen Modern Premium Redesign
- **DONE**:
  - Redesigned `FirstAidScreen.kt` from scratch with a modern, premium Royal Medical Blue glass identity supporting Light/Dark modes, Arabic (RTL) & English, and Senior mode.
  - Top header with clear title "إسعافات أولية" and subtitle "خطوات سريعة وبسيطة", plus a live glass search bar ("ابحث عن حالة...") filtering the card grid live.
  - Main 2-column grid of First Aid cards with 24dp rounded corners, soft shadow, thin light border, inner highlight, big clear colorful 3D-style icons centered at top, and case names in large easy-to-read font (2 lines max).
  - Opening entrance animation: large ambulance drives from top to bottom (~2.2s) while cards pop in sequentially with toss motion, bounce, and scale-up (playing once on fresh open).
  - Clean detail view for each topic with numbered step-by-step layout (big step numbers, short readable lines) and a "When to call emergency" highlight box, preserving exact Arabic content for all 11 topics.
  - Fixed floating Emergency glass pill button at bottom with red accent opening existing emergency hotlines (123, 105, 180, 16474, 16000) with tap-to-call, positioned without covering the last grid row.
  - Fixed medical disclaimer bar at bottom: "إرشاد عام ومش بديل للدكتور".
  - Verified build passes cleanly with `compile_applet`.

## Task Phase 11: User Guide Enhancements (Intro Heartbeat, Solar System, Button Feedback, More Steps)
- **DONE**:
  - **Phase 1 (Intro Heartbeat):** Removed top ECG strip and added a full-screen intro overlay on opening the User Guide showing a large ECG line drawing left to right with an animated heartbeat spike for ~1.8s before smoothly fading into the first step.
  - **Phase 2 (Solar System of Medicines):** Enhanced the bottom orbiting medicines stage with larger clearer rendering, 3 concentric elliptical orbits, glowing "+" sun core, and touch interaction (tapping any orbiting medicine briefly scales it up with a soft glow).
  - **Phase 3 (Button Feedback):** Added Next/Previous and dot navigation feedback: haptic vibration, synthetic soft heartbeat sound ("lub-dub" via AudioTrack), and step navigation.
  - **Phase 4 (More Steps):** Added 7 new steps after "Track orders" (Emergency numbers, My Health, My Medicines, First Aid, Medical services booking, Reminders & notifications, Settings & appearance), bringing the total to 13 steps with auto-updating progress dots and step numbers.
  - Verified build passes cleanly with `compile_applet`.

## Task Phase 12: First Aid 3-Phase Redesign (Content Data File, Mockup Layout, Ambulance Intro)
- **DONE**:
  - **Phase 1 (Content):** Created `FirstAidData.kt` containing all 11 topics with exact Arabic text matching the prompt requirements, structured with icons/emojis (Topics 7 & 9 using colored icons without emoji), and ordered in the specified grid sequence (السخونية, البرد والفيروسات, الجروح والخدوش, الحروق البسيطة, ارتفاع ضغط الدم, الكدمات والتعوير, ارتفاع السكر, انخفاض ضغط الدم, الإغماء, هبوط السكر, نزيف الأنف).
  - **Phase 2 (Main Screen Layout):** Removed search bar completely. Added clean header with back arrow on right, title, subtitle, and small rounded "+" badge on left. Added large rounded "وقت الطوارئ" banner opening emergency hotlines on tap. Created 2-column grid of equal-sized cards (with last card "نزيف الأنف" spanning full width). Kept fixed bottom note "إرشاد عام ومش بديل للدكتور".
  - **Phase 3 (Ambulance Intro):** Implemented realistic flat-vector ambulance entrance animation entering from above, driving smoothly to center with siren lights, pulsing, and fading out while cards appear sequentially.
  - Verified build passes cleanly with `compile_applet`.

## Task Phase 13: User Guide Updates (No Intro, Holographic Atom Stage, Reused Interactive Background)
- **DONE**:
  - **Phase 1 (Remove Intro):** Removed full-screen heartbeat intro and delay on opening the User Guide so it opens instantly.
  - **Phase 2 (Holographic Atom Stage):** Replaced the solar-system animation at the bottom with a holographic atom featuring a glowing blue/white nucleus with a "+" cross, 3 tilted elliptical orbits, and orbiting medicine electrons (capsules, tablets, blisters, vials, bottles, tubes) with light trails, continuous rotation, drag-to-rotate in 3D, and tap-to-glow interaction.
  - **Phase 3 (Interactive Background):** Integrated `DawakInteractiveBackground` as the strong interactive 4D background across the User Guide screen.
  - Verified build passes cleanly with `compile_applet`.

## Task Phase 14: First Aid Ambulance on Road Intro & Topic Card Polish
- **DONE**:
  - **Phase 1 (Realistic Ambulance on Road):** Replaced the simple intro rectangle with a detailed vector ambulance (white van, red stripe, star-of-life cross, blue/red siren light bar, headlights, windshield, rotating wheels) driving down a dark asphalt road with scrolling dashed white lines and soft blue edge glow. Smooth ~3s animation fading out before cards pop in sequentially.
  - **Phase 2 (Topic Cards Polish):** Polished topic cards with fixed equal heights (`96.dp`), vibrant rounded-square icon badges (`44.dp`), multi-line text with zero truncation (`...`), chevron icons, and subtle press scale/glow feedback.
  - Verified build passes cleanly with `compile_applet`.

## Task Phase 15: User Guide Custom Atom Image & Extra Orbiting Medicines
- **DONE**:
  - **Phase 1 (Custom Atom Image Asset):** Saved the attached futuristic pharmacy molecule orbit image in project assets (`R.drawable.atom_molecule_orbit`) and integrated it seamlessly as the main visual under step cards with zero visible framing edges or rectangle borders, blended with holographic screen mode and touch 3D tilt rotation.
  - **Phase 2 (Extra Orbiting Medicines):** Added 4-6 animated extra orbiting medicines (capsules, tablets, blisters, vials) traveling along elliptical paths around the atom image with light trails and smooth continuous motion.
  - **Phase 3 (Interactive Background):** Reused `DawakInteractiveBackground` across the User Guide screen for deep 4D floating particle and parallax effects.
  - Verified build passes cleanly with `compile_applet`.

## Task Phase 16: User Guide Code-Drawn Realistic Holographic Atom
- **DONE**:
  - **Phase 1 (Remove Image Asset):** Removed the image asset and any bitmap loading code, ensuring zero framing borders or clipping rectangles.
  - **Phase 2 (Realistic Holographic Atom in Code):** Drew a detailed 3D holographic atom in Canvas featuring a nucleus cluster of glossy blue and white spheres with specular highlights and a glowing white-cyan "+" cross, 3 thin glowing elliptical orbits with light streaks, shaded and depth-scaled medicine electrons (capsules, tablets, blisters, vials, bottles, tubes) with light trails, floating bubbles/"+" signs, glowing platform ring, continuous motion, 3D drag rotation, and tap-to-glow burst.
  - **Phase 3 (Interactive Background):** Reused `DawakInteractiveBackground` across the User Guide screen.
  - Verified build passes cleanly with `compile_applet`.

- **REMAINING**:
  - None. Waiting for "next".






