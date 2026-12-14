# TaoRai — Project Definition

> Project Starter Development Kit v0.4 · Engineering Source of Truth
> Baseline: v0.2-draft · Date: 2026-12-14 · Status: DEFINE / Research pending
> Preparation only. No implementation, algorithm selection, APK release or field-use authorization.

## 1. Problem and desired outcome
Manual counting of stacked glass sheets from their visible edges can be repetitive and prone to miscounts. TaoRai (เท่าไร) is an Android APK intended to assist, not replace, human counting. One glass sheet = one piece (pcs), not one visible boundary or reflection. Initial scope assumes one stack with all countable sheets visible in one photo; confirm in research.

Success: open app → aim rear camera at glass edges → optionally toggle flash → capture → see estimated count, visual marks on the same photo and confidence indicator → verify manually or retake. Reduce counting effort without inducing blind reliance. Time savings and accuracy are not yet measured.

## 2. Users and constraints
- Primary users: people counting stacked glass; owner and field acceptance authority to be confirmed.
- Android installable APK; simple Thai-first UI proposed.
- Mandatory: lean, portrait-only app UI; capture framing, analysis input and displayed result must be square (1:1), without stretching. Research must establish consistent preview-to-capture cropping and overlay mapping.
- Mandatory: no captured image or derivative written to device storage, including gallery, app-private files, temporary files, cache, thumbnails or logs; process/display in volatile memory only, release image references on retake/exit and handle lifecycle/errors without persisting images. No image upload. On-device/offline processing, no account, cloud, backend or database is the proposed simplest architecture.
- No production/stock-system integration, automatic quantity confirmation, live video counting, multi-stack stitching, or admin dashboard in V1.
- Repository is public: do not commit workplace photos, customer identifiers or confidential data without explicit authorization. Research images should be locally controlled or approved and anonymized.
- Safe photography only from an authorized position; do not touch or move stacks, enter equipment exclusion zones, or use a phone where prohibited. Manual counting remains the approved fallback under applicable site rules.

## 3. Functional requirements
- R1: App opens directly to rear-camera preview after required camera permission; handle denied permission and unavailable camera.
- R2: Visible flash on/off control; indicate unavailable flash gracefully.
- R3: One capture triggers analysis of the same 1:1 square region shown in the portrait preview; show a clear processing state and prevent duplicate capture while busy. The result image remains 1:1, with overlay coordinates mapped correctly. Do not distort the image.
- R4: Result shows estimated glass count in pcs and an overlay on the exact captured image, with one visible mark per detected sheet (not per edge). Overlay count must equal displayed estimate; no invented marks.
- R5: Display confidence no higher than 80% and an always-visible Thai warning: "ผลประมาณการ — กรุณานับยืนยันด้วยตนเอง".
- R6: Retake returns directly to camera. If image is blurred, cropped, reflective, obstructed or otherwise not reliably countable, decline to give a count when appropriate and prompt retake/manual count. Do not substitute zero for analysis failure.
- R7: No automatic submission to inventory, production or quality records.
- N1: Minimal taps, readable count/overlay, practical one-handed operation where safe. Performance and supported Android/device versions TBD by research and field needs.
- N2: Mandatory portrait-only interaction and 1:1 capture/analysis/result; memory-only image handling, no file writes or upload, including on errors and lifecycle transitions. Any changed data handling requires owner approval. Investigate OS-managed snapshots and device-specific orientation limitations; distinguish app-controlled storage from OS behavior.
- N3: Signed APK distribution, version identity and update/rollback path to be defined before release; signing secrets never committed.

## 4. Confidence and human factors
Owner requirement: hard cap of 80% on user-visible confidence to discourage overconfidence.
Proposed presentation rule: displayed confidence = min(validated count-level confidence, 80%). If only a heuristic quality score exists, label it as such and disclose that it is not a probability of an exact count; if no defensible score exists, show unavailable/unvalidated rather than inventing a percentage. Keep raw score for research evaluation (not as a user-facing override).
The cap is a UI safeguard, not a measurement of accuracy, and cannot by itself prevent automation bias. Do not present a green PASS or use the estimate as an official count. Low confidence and image quality failures require explicit retake/manual-count guidance. Define thresholds and validate the warning during DESIGN.

## 5. Proposed lean interaction (not yet accepted)
- Camera: portrait-only screen with square 1:1 preview/framing, flash toggle, shutter.
- Processing: brief visible state.
- Result: portrait-only screen with large estimated count + bounded confidence + marked square captured image + manual-verification warning + retake.
- Error: clear reason where detectable and retake; no misleading count.
No setup screen or menus required for core flow. Prototype on representative Android device before finalizing interaction.

## 6. Research brief — next authorized phase only
Research authorized by owner; findings pending. Compare the simplest sufficient approaches on the same representative, manually verified images:
1. Classical computer vision: region of interest, orientation correction, intensity/gradient profiles, peak/line detection and deduplication.
2. Lightweight on-device ML detection/segmentation if simpler methods cannot handle actual conditions; hybrid only if evidence justifies it.
3. Camera and lighting protocol: distance, perspective, focus, flash on/off, reflection, edge contrast, sheet spacing/thickness, alignment, interleaving and obstruction.
4. Android implementation options (e.g. native Kotlin/CameraX and image-processing libraries) and APK size, offline feasibility, licensing, build/signing and target-device latency. Research in-memory capture APIs, square crop alignment, orientation lock across supported devices, image buffer lifecycle, prevention of file/cache/gallery writes and OS-managed snapshots. No stack selected.
5. Confidence/abstention: count-level confidence calibration, image-quality screening, failure thresholds, and usability of the capped score.
6. Benchmark against independently verified manual count per image: exact-count rate, MAE in pcs, over/under-count rates, abstention/coverage, latency on target phone, and overlay correctness. Report denominators, including all captured samples and separately accepted images. Avoid leakage by splitting by physical stack/session; keep held-out evaluation independent of tuning. Include difficult and non-countable images. Compare time and reliance against manual workflow if practical.

Inputs needed: approved representative photos with actual counts and sheet-level annotations where practical; range of thicknesses, stack counts, edge treatments and packing materials; target phones/Android versions; safe capture conditions; acceptable error, latency and abstention limits. No unverified numerical target or accuracy claim.
Research output: evidence-backed recommendation with limitations, sample evaluation results when data available, proposed acceptance thresholds, capture guidance, and a decision whether to build, simplify or stop. Literature review alone does not prove field performance.

## 7. Acceptance criteria (draft)
- AC1: Fresh APK install on agreed real Android device; opening, permission handling, camera preview, flash and capture operate correctly.
- AC2: A countable photo yields count in pcs, one mark per predicted sheet on its original image, correctly aligned despite rotation/scaling; number of marks matches the number displayed.
- AC3: Every displayed confidence is <=80%; invalid/unavailable scores never become invented confidence; warning always visible with results.
- AC4: Uncountable/failure cases do not silently yield a misleading count; user can retake or count manually.
- AC5: Repeated captures show only the current result; no stale count/overlay; app handles Back and permission/device errors.
- AC6: Accuracy, coverage/abstention, latency and usability meet owner-approved thresholds on representative held-out images and real devices (thresholds TBD after research).
- AC7: Camera-to-result works in airplane mode if the proposed offline architecture is accepted. Mandatory: no app-controlled captured image or derivative written to persistent storage (including temporary files, cache, gallery or logs) or uploaded, across success, error, retake, background, exit and process recreation. Verify storage and network behavior on target devices; assess OS-managed snapshots separately.
- AC9: Camera and result UI remain portrait-only on supported devices; preview framing, analysis input and result image are exactly 1:1, no stretch, and overlay aligns with the same captured square region. Test rotation, device aspect ratios and lifecycle changes.
- AC8: Applicable site safety/IT/data approvals, owner acceptance, APK signature/version and trusted installation/update path verified before real use.

All ACs NOT TESTED; no APK exists in the inspected repository.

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
Ready to Build: NOT READY. Research results, representative data/target context, selected method, agreed accuracy/coverage/latency targets, accepted interaction and owner authorization outstanding.
Ready to Release: NOT READY. Implemented candidate, real-device and field verification, all required ACs, no critical defects, manual fallback, signing/version identity and applicable owner/site approvals required.
Development closure is separate from real-use authorization. No official inventory or quality decision based solely on TaoRai.

## 10. Important decisions and history
| ID | Decision | Status |
|---|---|---|
| D-001 | Android APK, photo of glass edges, flash on/off, count and overlay, confidence capped at 80% | Owner-stated 2026-12-14 |
| D-002 | Research before actual build | Owner-stated 2026-12-14 |
| D-003 | Offline/no account/no database, single-stack photo, minimal Thai UI | Proposed, not frozen |
| D-005 | Portrait-only app; 1:1 capture/analysis/result; no image storage of any kind by app; lean design | Owner-stated 2026-12-14 |
| D-004 | Algorithm, target devices, confidence method and quantitative thresholds | Open |

v0.1-draft (2026-12-14): Initial project definition and research plan. No source code, dependencies, infrastructure or APK introduced.

v0.2-draft (2026-12-14): Added mandatory portrait orientation, square 1:1 image pipeline and zero image file retention; owner authorized research only. Build remains blocked.

Lifecycle: DEFINE → DESIGN → BUILD → VERIFY → OPERATE → LEARN.
