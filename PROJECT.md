# TaoRai — Project Definition

> Project Starter Development Kit v0.4 · Engineering Source of Truth
> Baseline: v0.3 · Date: 2026-12-14 · Status: BUILD / Engineering Pilot authorized
> Owner confirmed 12 decisions on 2026-12-14. Prototype and trial APK authorized; field verification subject to site permission. No production release, merge of implementation branch or official-count authorization.

## 1. Problem and desired outcome
Manual counting of stacked glass sheets from their visible edges can be repetitive and prone to miscounts. TaoRai (เท่าไร) is an Android APK intended to assist, not replace, human counting. One glass sheet = one piece (pcs), not one visible boundary or reflection. One stack of clear float glass with all sheets visible in one photo. Owner-confirmed target: 2–12 mm, 1–200 PCS, horizontal or vertical edges with automatic orientation detection. These are validation targets, not demonstrated capabilities.

Success: open app → aim rear camera at glass edges → optionally toggle flash → capture → see estimated count, visual marks on the same photo and confidence indicator → verify manually or retake. Reduce counting effort without inducing blind reliance. Time savings and accuracy are not yet measured.

## 2. Users and constraints
- Primary users: people counting stacked glass; owner and field acceptance authority to be confirmed.
- Android 12+ (minSdk 31), ordinary smartphones; Thai-first portrait UI. Tablets/foldables in large-screen mode not supported in pilot.
- Mandatory: lean, portrait-only app UI; capture framing, analysis input and displayed result must be square (1:1), without stretching. Research must establish consistent preview-to-capture cropping and overlay mapping.
- Mandatory: no captured image or derivative written to device storage, including gallery, app-private files, temporary files, cache, thumbnails or logs; process/display in volatile memory only, release image references on retake/exit and handle lifecycle/errors without persisting images. No image upload. On-device/offline processing only, no account, cloud, backend, database, internet permission or history.
- No production/stock-system integration, automatic quantity confirmation, live video counting, multi-stack stitching, or admin dashboard in V1.
- Repository is public: do not commit workplace photos, customer identifiers or confidential data without explicit authorization. Research images should be locally controlled or approved and anonymized.
- Safe photography only from an authorized position; do not touch or move stacks, enter equipment exclusion zones, or use a phone where prohibited. Manual counting remains the approved fallback under applicable site rules.

## 3. Functional requirements
- R1: App opens directly to rear-camera preview after required camera permission; handle denied permission and unavailable camera.
- R2: Visible continuous torch on/off control (not flash-only-at-shutter); indicate unavailable torch gracefully; turn off on result/background/exit.
- R3: One capture triggers analysis of the same 1:1 square region shown in the portrait preview; show a clear processing state and prevent duplicate capture while busy. The result image remains 1:1, with overlay coordinates mapped correctly. Do not distort the image.
- R4: Result shows estimated glass count in pcs and an overlay on the exact captured image, with one numbered dot per detected sheet (not per edge), consecutive 1..N; pinch-to-zoom result and keep markers aligned. Overlay count must equal displayed estimate; no invented marks.
- R5: Display preliminary heuristic reliability score no higher than 80%, labeled not accuracy or probability of exact count and an always-visible Thai warning: "ผลประมาณการ — กรุณานับยืนยันด้วยตนเอง".
- R6: Retake returns directly to camera. If image is blurred, cropped, reflective, obstructed or otherwise not reliably countable, decline to give a count when appropriate and prompt retake/manual count. Do not substitute zero for analysis failure.
- R7: No automatic submission to inventory, production or quality records.
- N1: Minimal taps, readable count/overlay, practical one-handed operation where safe. Pilot target: capture-tap to rendered result P95 ≤2 s on agreed target phones; measure end-to-end, including capture/processing.
- N2: Mandatory portrait-only interaction and 1:1 capture/analysis/result; memory-only image handling, no file writes or upload, including on errors and lifecycle transitions. Any changed data handling requires owner approval. Investigate OS-managed snapshots and device-specific orientation limitations; distinguish app-controlled storage from OS behavior.
- N3: Signed APK distribution, version identity and update/rollback path to be defined before release; signing secrets never committed.

## 4. Confidence and human factors
Owner requirement: hard cap of 80% on user-visible confidence to discourage overconfidence.
Proposed presentation rule: displayed confidence = min(validated count-level confidence, 80%). Owner accepts a preliminary heuristic reliability score capped at 80%; derive it from measurable image evidence, label it not accuracy or probability of an exact count; if no defensible score exists, show unavailable/unvalidated rather than inventing a percentage. Keep raw score for research evaluation (not as a user-facing override).
The cap is a UI safeguard, not a measurement of accuracy, and cannot by itself prevent automation bias. Do not present a green PASS or use the estimate as an official count. Low confidence and image quality failures require explicit retake/manual-count guidance. Define thresholds and validate the warning during DESIGN.

## 5. Lean interaction baseline (owner-confirmed core flow; real-device validation pending)
- Camera: portrait-only screen with square 1:1 preview/framing, torch toggle, shutter.
- Processing: brief visible state.
- Result: portrait-only screen with large estimated count + bounded confidence + marked square captured image with numbered dots and pinch zoom + manual-verification warning + retake.
- Error: clear reason where detectable and retake; no misleading count.
No setup screen or menus required for core flow. Build native interaction prototype as part of the pilot; verify on representative device before release. No additional backend integration.

## 6. Research findings and pilot design
Owner supplied the Deep Research report and approved engineering pilot. Desk research favors native Kotlin + CameraX with classical CV. Actual glass feasibility remains untested. Start with dependency-light grayscale projection/peak grouping and multi-strip consistency, automatic horizontal/vertical selection, quality/ambiguity rejection, numbered native overlay. Do not divide raw edge count by two or average conflicting counts. Add OpenCV/ML only if evidence justifies it. Use shared CameraX ViewPort/UseCaseGroup; in-memory ImageCapture; cropRect and rotation; FLAG_SECURE; discard current image on background/retake/exit. No guarantee against privileged OS/device capture. Evaluate remaining alternatives only if justified:
1. Classical computer vision: region of interest, orientation correction, intensity/gradient profiles, peak/line detection and deduplication.
2. Lightweight on-device ML detection/segmentation if simpler methods cannot handle actual conditions; hybrid only if evidence justifies it.
3. Camera and lighting protocol: distance, perspective, focus, flash on/off, reflection, edge contrast, sheet spacing/thickness, alignment, interleaving and obstruction.
4. Android implementation options (e.g. native Kotlin/CameraX and image-processing libraries) and APK size, offline feasibility, licensing, build/signing and target-device latency. Research in-memory capture APIs, square crop alignment, orientation lock across supported devices, image buffer lifecycle, prevention of file/cache/gallery writes and OS-managed snapshots. Selected pilot stack: native Kotlin, CameraX and native Canvas; no OpenCV/ML initially.
5. Confidence/abstention: count-level confidence calibration, image-quality screening, failure thresholds, and usability of the capped score.
6. Benchmark against independently verified manual count per image: exact-count rate, MAE in pcs, over/under-count rates, abstention/coverage, latency on target phone, and overlay correctness. Report denominators, including all captured samples and separately accepted images. Avoid leakage by splitting by physical stack/session; keep held-out evaluation independent of tuning. Include difficult and non-countable images. Compare time and reliance against manual workflow if practical.

Inputs needed: approved representative photos with actual counts and sheet-level annotations where practical; range of thicknesses, stack counts, edge treatments and packing materials; target phones/Android versions; safe capture conditions; owner-approved error, latency and coverage limits below. No unverified numerical target or accuracy claim.
Research output: evidence-backed recommendation with limitations, sample evaluation results when data available, proposed acceptance thresholds, capture guidance, and a decision whether to build, simplify or stop. Literature review alone does not prove field performance.

## 7. Acceptance criteria (approved pilot targets; verification pending)
- AC1: Fresh APK install on agreed real Android device; opening, permission handling, camera preview, torch and capture operate correctly.
- AC2: A countable photo yields count in pcs, one numbered dot per predicted sheet on its original square image, correctly aligned despite rotation/scaling/zoom; number of marks matches count and labels 1..N.
- AC3: Every displayed confidence is <=80%; score derived from image evidence, labeled preliminary and not accuracy; invalid/unavailable scores never become invented confidence; warning always visible with results.
- AC4: Uncountable/failure cases do not silently yield a misleading count; user can retake or count manually.
- AC5: Repeated captures show only the current result; no stale count/overlay; app handles Back and permission/device errors.
- AC6: Held-out representative clear float glass: Exact Count Rate ≥80% among answered countable images; Coverage ≥80% (answered / all representative pilot test captures); separately report countable-only coverage and intentionally uncountable rejection; MAE ≤1 PCS among answered countable images. Separately report all-attempt coverage and rejection of intentionally uncountable images, over/under-count, false high-score wrong counts, and counts/denominators. P95 tap-to-render latency ≤2 s on agreed target phone. Record strata by thickness, count, orientation, lighting and stack/session; no leakage. No threshold relaxation without owner approval.
- AC7: Camera-to-result works in airplane mode. Mandatory: no app-controlled captured image or derivative written to persistent storage (including temporary files, cache, gallery or logs) or uploaded, across success, error, retake, background, exit and process recreation. Verify storage and network behavior on target devices; assess OS-managed snapshots separately.
- AC9: Camera and result UI remain portrait-only on supported devices; preview framing, analysis input and result image are exactly 1:1, no stretch, and overlay aligns with the same captured square region. Test rotation, device aspect ratios and lifecycle changes.
- AC8: Applicable site safety/IT/data approvals, owner acceptance, APK signature/version and trusted installation/update path verified before real use.

At baseline approval all ACs NOT TESTED. Build/CI, synthetic tests, real-device checks, and field acceptance are distinct.

## 8. Important risks
| Risk | Control / verification |
|---|---|
| False double count from two edges, gaps or reflections; missed thin sheets | Sheet-level marks and comparison with independent manual counts; difficult-case testing |
| Partial stack or occlusion yields a plausible but wrong number | Framing guidance, reject/retake, manually verify |
| User trusts a plausible count even with capped confidence | Explicit warning, no automatic acceptance, observe actual operator behavior |
| Unsafe phone use near glass handling equipment | Follow site controls; safe capture position; no physical manipulation |
| Public exposure of workplace images | Approved local/anonymized data only; no unauthorized upload |
| Device-specific camera/flash or APK compatibility issues | Actual target-device tests, not compile-only evidence |

## 9. Decision gates and definition of done
Ready to Build ENGINEERING PILOT: authorized. Research and owner interaction/targets confirmed; real glass images and target handset still unavailable. Build prototype to resolve feasibility; do not claim acceptance or release. Any unsupported conditions remain explicit.
Ready to Release: NOT READY. Implemented candidate, real-device and field verification, all required ACs, no critical defects, manual fallback, signing/version identity and applicable owner/site approvals required.
Development closure is separate from real-use authorization. No official inventory or quality decision based solely on TaoRai.

## 10. Important decisions and history
| ID | Decision | Status |
|---|---|---|
| D-001 | Android APK, photo of glass edges, flash on/off, count and overlay, confidence capped at 80% | Owner-stated 2026-12-14 |
| D-002 | Research before actual build | Owner-stated 2026-12-14 |
| D-003 | Offline/no account/no database, single-stack photo, minimal Thai UI | Proposed, not frozen |
| D-005 | Portrait-only app; 1:1 capture/analysis/result; no image storage of any kind by app; lean design | Owner-stated 2026-12-14 |
| D-004 | Pilot method native Kotlin/CameraX, classical CV, no additional dependencies unless justified | Engineering default, subject to evidence |
| D-006 | Android 12+ phones; clear float only; 2–12 mm; 1–200 PCS; horizontal/vertical automatic | Owner-confirmed |
| D-007 | Torch; numbered dots; pinch zoom; capped preliminary score not accuracy | Owner-confirmed |
| D-008 | Exact Count ≥80%; Coverage ≥80%; MAE ≤1 PCS; P95 ≤2 s | Owner-confirmed pilot targets |
| D-009 | Prototype and trial APK, field verification before release | Owner-confirmed; release not authorized |

v0.1-draft (2026-12-14): Initial project definition and research plan. No source code, dependencies, infrastructure or APK introduced.

v0.2-draft (2026-12-14): Added mandatory portrait orientation, square 1:1 image pipeline and zero image file retention; owner authorized research only. Build remains blocked.

v0.3 (2026-12-14): Owner confirmed 12 decisions and authorized pilot build. Research report reviewed, no real-image benchmark yet. Implementation branch separate from main until owner approves merge/release.

Lifecycle: DEFINE → DESIGN → BUILD → VERIFY → OPERATE → LEARN.
