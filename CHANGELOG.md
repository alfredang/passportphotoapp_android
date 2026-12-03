# Changelog

All notable changes to the Passport Photo Android app are documented here.
Format: [Keep a Changelog](https://keepachangelog.com).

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
