# Changelog

All notable changes to the Passport Photo Android app are documented here.
Format: [Keep a Changelog](https://keepachangelog.com).

## [1.2.0] — 2026-12-04 · versionCode 3

### Added
- Photo check on every result: one face, head level and facing the camera, eyes open and neutral expression, head size and position, even lighting, and a plain, light background. Each line shows pass, warning or fix, with what to change.
- Live camera coach: a one-line hint (move closer, center your face, keep your head level, look straight at the camera) and a green oval when the pose is right.
- Per-country edit rules. Singapore, US, UK, EU, Australia and Canada do not accept digitally altered photos, so for these countries the background is kept as taken (only cropped and resized) and the app warns if you turn background replacement on. India, China, Japan and Malaysia still replace the background with white by default.
- Link to the official photo rules for Singapore, the US and the UK.

### Changed
- New home screen banner with a sample passport photo and tagline, in place of the title bar.

## [1.1.0] — 2026-12-03 · versionCode 2

### Added
- 4×6 inch print sheet: lay out 1 to the maximum that fits (2 by default; 2 for US 2×2 in, up to 6 for 35×45 mm), with spacing and dashed cutting guides, exported at 300 DPI.
- "Replace background with white" switch: turn it off to keep a photo's own (already white) background — only cropping and sizing are applied. The choice is remembered.

### Changed
- Share button renamed "Share / Print"; Save and Share export whichever output is shown (single photo or 4×6 sheet).
- About tab links the Tertiary Infotech privacy policy and terms of use.

## [1.0.0] — 2026-07-06 · versionCode 1

### Added
- One-tap selfie capture with a front-camera view and a head-positioning oval guide.
- Automatic background removal using on-device ML Kit selfie segmentation.
- Pure white background compositing that meets passport / visa requirements.
- Face-aware cropping that sizes and positions your head to official specifications.
- Per-country passport sizes (Singapore default) — SG, US, UK, EU/Schengen, AU, CA, IN, CN, JP, MY.
- 300 DPI print-ready output at the exact pixel dimensions each authority expects.
- Save to Gallery and Share.
- Feedback tab (WhatsApp) and About tab.
- 100% on-device processing — no photos are ever uploaded.

### Play submission
- Submitted 2026-07-06 for review + closed testing (track "Closed testing - Alpha", release 1 (1.0.0)).
- Testers: "All Testers" email list (19 users). Countries: Singapore.
- Store listing, all App content declarations, and Store settings (Photography, contact email) completed.
