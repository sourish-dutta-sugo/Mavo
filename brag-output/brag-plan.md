# Brag Plan: Mavo — "Your old workflow is dead"

> **Status: USER APPROVED FULL BUILD + RENDER.** The requested thriller MP3 was absent; render uses the bundled cinematic fallback.
> Invocation: `/brag --full --format vertical --duration 32`
> Follow-up clarified: apply brand book to **colour + typography**, but logo may animate. Use the App Preview HTML for real interaction flow; uploaded SVG zip supplies full-screen UI captures.
> Tone (user): studio-grade dark thriller launch film, kinetic typography, jump cuts, 3D push-ins, spring UI snaps, zero SaaS fluff.
> Creative direction: electric lime + dark + white, with oversized overlapping text and full-screen phone UI. Brand book governs colour and typography; logo animation is allowed.
> Deliverables requested: **both 9:16 (1080×1920) and 16:9 (1920×1080)**, 32 s each, sharing this storyboard/timing, different layouts.

## ⚠️ Decisions taken + conflicts flagged for your review

| # | Conflict | Resolution written into this plan (approve or change) |
|---|---|---|
| 1 | Original brief asks for **purple** rim-light / slash / flare; clarified direction prioritizes brand-book colours (electric lime, dark, paper/white). | **Purple is dropped → lime does that job.** Slash, flare, rim-light, CTA use `#A8F542`/`#8CE025`; ink on lime, never white on lime. |
| 2 | `./assets/thriller-score.mp3` **does not exist** in this repo; user asked to proceed with render. | Use bundled `happy-beats-business-moves-vol-12-by-ende-dot-app.mp3` as fallback. It is cinematic but upbeat, not a thriller. Its bundled cue preset supplies beat guidance (109.96 BPM); retain storyboard readability over exact beat locks. The uploaded SVG screens and App Preview HTML are available (inventory below). |
| 3 | Brand book governs colour + typography; user explicitly allows logo animation. | Finale may animate the supplied Mavo mark/lockup (3D push-in, spring settle, rim light) while preserving its proportions and approved colours. Brand palette and Manrope/Inter stay intact. |
| 4 | Brand voice: sentence case, plain words, "never MAVO in running copy" (`BRAND.md` §3.2, §5.3). Kinetic hook lines are naturally ALL-CAPS. | All-caps is used **only** for the giant display hook/finale lines (brand book allows all-caps for "large display moments", §3.2). All product/feature copy stays sentence case, plain shop words (Sale, Stock, Party, Bill). |
| 5 | `--format vertical` in the flag, but amendment asks for **both** aspects. | Two compositions from one storyboard: **9:16 primary** (Reels/TikTok, safe-zone rules below) + **16:9** (same timing, wider type/phone staging). 30 fps, 32.00 s each. |

---

## 1. What is this app?

Mavo is free, offline-first business software for Indian sellers — billing, stock, parties, payments and reports in plain shop language, no accounting jargon (`README.md`, `workspace/Brand/BRAND.md` §1). Tagline: **Record. Transact. Grow.** Promise: **Know your numbers. Run your day.**

## 2. The angle

A dark thriller that keeps getting its screen stolen by electric lime. The enemy is paper-book bloat — "BLAH. BLAH. SLOW. CLUNKY." — smashed apart word by word; what cuts through is one calm, fast phone doing the whole day's work. Every headline is oversized, bleeds off the frame edges and overlaps the phone (type in front layer, phone mid layer, giant word behind — three Z-depths). The joke is specific to Mavo: the "thriller villain" is literally yesterday's register book.

## 3. The 9-question rubric (Step 1)

1. **What is the app?** Business software for Indian sellers: sell, buy, stock, parties, payments, GST-ready billing, offline-first.
2. **Most impressive claim?** "Know your numbers. Run your day." — plus *core workflows free, no paywall* (`README.md` §How it is different). The villain-copy makes the opposite felt: slow, clunky, paperwork.
3. **Visual hook?** Electric lime field vs ink-black type + a full-height real phone screen. Lime/ink/white is the whole palette; the contrast hit *is* the hook.
4. **What actual UI to show?** Uploaded traced screen SVGs as full-height hero plates, App Preview HTML (`workspace/App preview html/`) for live Create→sale form→invoice interaction, and Parties/Vouchers screens from the upload. Check all visible names/amounts before public use.
5. **Shortest satisfying video?** User-set 32 s (`--duration 32` overrides the 15–25 s default). Scenes below sum to exactly 32.00 s.
6. **Tone fits?** Preset: **cinematic** (nearest to the freeform direction) + chaotic energy in Scenes 2 and 5 only. Creative direction preserved verbatim in §Tone.
7. **Audio feel?** Dense rhythmic thriller bed (user track) + heavy sub hits on cuts + crisp tactile UI clicks on every simulated tap/card snap. Music is a driver, never a bed under dialogue (there is none).
8. **Share caption draft?** See §Share copy.
9. **User flow worth showing?** **Open the day → see the numbers (Home) → create a bill (Create → ticket) → check who owes what (Parties/Vouchers).** Entry → key action → result, shown with simulated taps, not landing-page sections.

## 4. Asset inventory (verified on disk)

| Asset | Real path | Status |
|---|---|---|
| Requested thriller score | `./assets/thriller-score.mp3` | ❌ Missing; render proceeds with the bundled fallback below |
| Bundled fallback score | `.agents/skills/brag/assets/music/happy-beats-business-moves-vol-12-by-ende-dot-app.mp3` | ✅ Used for this render; upbeat cinematic, not thriller |
| Uploaded full-screen UI captures | `brag-output/svg-screens/Screenshot_20261231_*.svg` (from `Downloads/Mavo_Vector_SVG.zip`) | ✅ 20 traced screen captures: Home, Vouchers, Parties, Settings, Products, Reports, Create entries, sale forms, invoice; 10 light + 10 dark. Use as full-screen hero plates where appropriate. These are screenshot vectors, **not logo SVGs**. |
| Dark Home / Vouchers screenshot PNGs | `workspace/Brand/screenshots/ui-dark-*.png` | ✅ Clean raster fallback; prefer matching uploaded screen SVGs for hero proof |
| App Preview interaction | `workspace/App preview html/` (tappable replica, sample data) | ✅ Primary source for simulated product actions: create entries → sale form → invoice; capture/take sequence at composition time. |
| Light Home / Vouchers screenshot PNGs | `workspace/Brand/screenshots/ui-light-*.png` | ✅ Fallback for light/dark flip beat |
| App icon / lockups (clean SVGs) | `workspace/Brand/logo/` and `workspace/Logos/` | ✅ Use approved mark/lockup for animated finale; preserve proportions and palette |
| Fonts | `workspace/Brand/fonts/` — Manrope (display) + Inter (body/numerics, `tnum`) | ✅ Use these; no downloads |
| SFX library | Bundled with brag/hyperframes skills | ✅ Exact files chosen at composition time, matched to motion |

Privacy rule (brag skill): only obviously-sample data on screen. The preview uses fictional sample data (`app.js`) — screenshots from the real app must be checked for real names/amounts before use; blur or swap anything real.

## 5. Visual identity (from brand book — `BRAND.md` §4, tokens in `workspace/Brand/tokens/`)

- **Background (dominant):** electric lime field — **Signal `#A8F542`** (hero) / **Lime `#8CE025`** (flow). Ink type on lime, always. Never white on lime.
- **Dark ground:** Obsidian `#16181D`, Night Card `#1F2228`, Nav `#212529` (the "thriller" scenes + the phone's dark UI).
- **Light ground:** Paper `#F9F9F6`, Card `#FFFFFF` (light-mode flash beat, Scene 5).
- **Text:** Ink/Jet `#121212` on lime · Paper `#F9F9F6` / Mist `#D8DBDF` on dark.
- **Accent discipline:** lime is a *fill*, never small text; one lime action per screen; status colours never used decoratively.
- **Display font:** Manrope ExtraBold, tight tracking (−0.03…−0.04 em) — the oversized kinetic lines.
- **Body/numeric font:** Inter, tabular numerals for every `₹` figure.
- **Strongest visual element:** the lime FAB + dark floating nav pill inside the real phone UI, against a full lime field — brand signature, instantly Mavo.

### Safe zones

- **9:16:** all must-read text inside x 8–92%, y 16–74% of frame (clear of TikTok/Reels top chrome and bottom caption/CTA stack). The *phone* and decorative bleed type may exceed this; readable headlines may not. Finale lockup centred in the safe zone.
- **16:9:** readable text inside x 6–94%, y 10–90%.

## 6. Tone

- **Preset:** cinematic (structure/pacing), with chaotic bursts in Scenes 2 + 5.
- **Creative direction (user, verbatim intent):** "Studio-grade dark thriller launch film: high-contrast kinetic typography with rapid jump-cut 'placeholder/filler' word flashes ('BLAH. BLAH. SLOW. CLUNKY.' crossed out or smashed away), dramatic 3D perspective camera push-ins, spring-physics UI card snaps, zero generic SaaS fluff."
- **Interpretation:** fast-in, crisp hold (≥1.0–1.2 s settled on every must-read line), spring exits. Energy comes from cut rate and type scale, never from flashing unreadable text. Brand voice still governs product copy (sentence case, plain words).

## 7. Format + duration

- **9:16 — 1080×1920 @30fps, 32.00 s** (primary) · **16:9 — 1920×1080 @30fps, 32.00 s**
- Scene durations below sum to **32.00 s** in both.

## 8. Motion language (contract for the Hyperframes step — what, not GSAP how)

Applied to *every* element, per your "proper incoming/outgoing/jump/spring" note. Entrances 0.25–0.45 s, snappy cubic-bezier / spring (fast-in), **hold ≥1.0 s settled**, exits 0.15–0.30 s (hard cut, smash-scale, or lime slash-wipe — never a soft fade on a headline). Overshoot only on UI cards (spring snap), never on the logo.

| Element | In | Hold | Out |
|---|---|---|---|
| Giant kinetic headline | Word-by-word slam: translateY + slight skew/scale, ~0.08 s apart, lands on a beat hit | ≥1.0–1.2 s fully settled | Hard cut or smash-through scale on next hit |
| Filler words (BLAH/SLOW/CLUNKY) | Jump-cut flash, slight rotation, grain + glitch offset | 0.5–0.8 s each (gag text, but still readable) | Smashed: scale-up + lime slash strike-through, exit on hit |
| Phone (full height, bleeding off frame) | 3D push-in: scale 0.9→1.04, rotateX/rotateY ≤8°, moving on the beat | Slow drift/parallax while readable copy is up | Lime slash-wipe or whip-pan to next screen |
| UI cards / chips inside phone | Spring snap (overshoot ~1.03, brand press-spring feel) in sequence | Set | Exit with the phone |
| Simulated tap | Ring ripple at the lime FAB / button + scale press 0.97, click SFX | Result state holds ≥1 s | — |
| Transitions | Lime diagonal slash-wipe (Scenes 2→3, 4→5), hard bass-hit cuts (1→2, 5→6), whip-pan (inside Scene 3, between phones) | — | — |
| Texture | Subtle film grain over dark scenes only; lime lens-flare bloom behind hook type (Scene 1) | — | — |

**Z-depth staging (all product scenes):** Layer 1 (back): giant word, 8–14% larger than frame, cropped by edges. Layer 2: phone, full-height, cropped top/bottom in 9:16. Layer 3 (front): 2–3-word callout overlapping the phone's edge. Layers parallax at different rates during push-ins.

**16:9 staging:** same three layers, phone right-of-centre at ~78% frame height, giant word left-aligned bleeding off the left edge, callout overlapping the phone's left edge.

## 9. Audio direction

- **Role:** dense rhythmic thriller layer — the beat *is* the editor.
- **Music:** bundled fallback `happy-beats-business-moves-vol-12-by-ende-dot-app.mp3` (the requested `./assets/thriller-score.mp3` was absent). Cinematic and clean, but not a thriller score.
- **Music cue guidance:** bundled preset `assets/music/cues/happy-beats-business-moves-vol-12-by-ende-dot-app.music-cues.json`, 109.96 BPM. Strong cues near 8.74 / 17.47 / 22.93 / 27.30 s; use as timing hints, not mandatory locks. **Readability floors override beat snaps.**
- **SFX posture:** dense but motion-matched — sub-bass hit on every headline slam and scene cut, whoosh on slash-wipes/whip-pans, riser across Scene 5, crisp tactile clicks on simulated taps and card snaps, strike/smash on filler words. Exact files: Hyperframes picks from the bundled SFX library during composition.
- **Audio-reactive treatment:** subtle — lime flare/rim intensity may breathe with music energy behind the hook; no waveform bars, no bouncing logos.
- **Restraint rule:** animate the approved logo, but do not distort or recolour it. Let the final lockup settle in near-silence; one soft tick lands with the CTA.

## 10. Storyboard (32.00 s)

### Scene 1 — The Hook — 3.00 s (0.00–3.00)
- **Screen:** Full electric-lime field. Black. Then ink type at overflow scale: **"STOP / SCROLLING."** slams word-by-word over the first sub-bass hit, lime-on-lime flare bloom behind it, grain off, edge-bleed crop. Hard cut on hit 2 to: **"YOUR OLD / WORKFLOW / IS DEAD."** — the word **DEAD.** gets a lime-field ink block / strike treatment.
- **Sequential/interaction:** yes — 2 headline slams, each with ≥1.0 s settled hold. No other text.
- **Audio intent:** cold-open sub hit + silence gap, then hit per word. Tension before any product.
- **Audio-coupled idea:** word slams locked to beat 1 and 2 of the detected grid; flare pulse on the hit.
- **Music:** thriller intro / first hits.
- **Transition mood:** hard bass cut → Scene 2.

### Scene 2 — The Tension / Jump Cuts — 5.00 s (3.00–8.00)
- **Screen:** Dark Obsidian ground, grain on. Rapid jump-cut montage of filler bloat as giant words, each smashed on the next hit: **"BLAH." → "BLAH." → "SLOW." → "CLUNKY."** (0.6–0.8 s each, slight rotation/jitter, strike-through slash on exit). The last smash is a full-frame **lime diagonal slash** that wipes to the dark phone entering in 3D.
- **Sequential/interaction:** yes — 4 word flashes in sequence, each crossed/smashed by a lime slash.
- **Audio intent:** percussion build — kick per word, smash SFX per exit, riser/whoosh into the slash.
- **Audio-coupled idea:** each smash on a detected drum hit; slash-wipe timed to the riser peak at 8.00.
- **Music:** build-up.
- **Transition mood:** dramatic lime slash → Scene 3.

### Scene 3 — The Proof / Product Hero — 14.00 s (8.00–22.00)
Three full-height phone beats (~4.6 s each), giant background word + front callout (2–3 words) + simulated tap in each. Phone bleeds off frame; type overlaps phone edge.

- **3a (≈8.0–12.6) — Know your numbers.** Uploaded dark Home screen SVG, slow 3D push-in. Back word: **"KNOW YOUR NUMBERS"** (sentence-case product copy on screen is *Know your numbers.* — display caps only on the giant layer). Front callout: **"Sales. Stock. Due."** Simulated tap ripple on the lime Create FAB → slight press scale.
- **3b (≈12.6–17.3) — Bill in seconds.** Use the App Preview HTML for the interaction sequence; pair it with the matching uploaded sale-form and invoice SVG plates. Back word: **"BILL FAST"**. Front callout: **"Item → bill → shared."** Simulated tap sequence: tile tap → form fills → **Generate Bill** press (lime pill, ink label — brand primary) → ticket lands with spring snap. Each tap clicks; ticket holds ≥1.2 s.
- **3c (≈17.3–22.0) — Who owes what.** Uploaded dark Parties or Vouchers SVG (choose whichever reads cleanest in the preview). Back word: **"WHO OWES WHAT"**. Front callout: **"Parties. Balances. Dates."** Simulated scroll/tap on a row; amount column in tabular Inter.
- **Sequential/interaction:** yes — one simulated tap flow per beat, in order, each landing on a beat hit; whip-pan between phones.
- **Audio intent:** groove locks in; clicks are the rhythm section. Whoosh on each whip-pan.
- **Audio-coupled idea:** tap ripples + card snaps on detected beats (snap to every other beat if text must settle — holds win).
- **Music:** full groove.
- **Transition mood:** hard cut → Scene 5 escalation (Scene 4 in your numbering is folded into 3c's exit + Scene 5's open).

### Scene 4 — Speed & Escalation — 6.00 s (22.00–28.00)
- **Screen:** Drum build-up. Three rapid feature flashes, phones sliding across frame edges (partial crops, motion-blur whips), one idea per flash, each holding ≥1.2 s settled: **"Stock updates itself."** (Products screen) → **"GST-ready billing."** (ticket/GST row) → **"Works offline."** (light-mode Home flash `ui-light-home.png` — light/dark flip as the escalation peak). Big background words: **FASTER. / CLEANER. / OFFLINE.**
- **Sequential/interaction:** yes — 3 flashes in sequence on the build-up hits; riser underneath.
- **Audio intent:** escalation — hits tighten, riser peaks at 28.00.
- **Audio-coupled idea:** flash cuts on successive strong beats; final light-mode flip on the riser peak.
- **Music:** build to drop.
- **Transition mood:** hard bass drop cut → Scene 5.

### Scene 5 — The Finale — 4.00 s (28.00–32.00)
- **Screen:** Hard cut on the drop to full lime field. Approved ink Mavo mark/lockup enters with a bold 3D push-in, rim-light and spring settle (preserve shape and proportions); **"Mavo"** wordmark (Manrope ExtraBold, ink, sentence case) under it, tagline **"Record. Transact. Grow."** (Inter, sentence case), then CTA pill: ink fill, paper text **"Launching now"** + small lime dot. Logo settles and holds ≥1.2 s; tagline ≥1.2 s; CTA lands last and holds to end.
- **Sequential/interaction:** yes — mark → wordmark → tagline → CTA, one beat apart, each held.
- **Audio intent:** drop hit, then clean silence under the lockup, one soft tick on CTA.
- **Audio-coupled idea:** cut-in exactly on the detected drop (~28.00 target); CTA tick on final hit.
- **Music:** drop + tail.
- **Transition mood:** end card hold → out.

**Music mood for this video:** dark thriller / cinematic-chaotic.
**Audio summary:** sub-bass heartbeat builds for 22 seconds, groove carries the product proof, riser peaks into one drop, silence under the lime end card.

*Timing check: 3.00 + 5.00 + 14.00 + 6.00 + 4.00 = **32.00 s** ✓ (explicit `--duration 32`)*

## 11. Share copy (draft)

> Your old workflow is dead. Mavo — billing, stock, parties and payments for Indian sellers, in plain words, offline-first. Record. Transact. Grow.

## 12. What happens next (after you approve)

1. User asked to render. Use bundled cinematic track fallback; existing logo SVGs and uploaded screen plates need no more uploads.
2. Build both 9:16 and 16:9 compositions in `brag-output/composition/`, capture App Preview states, and run HyperFrames checks.
3. Render both MP4s, extract poster frames, and write `share-copy.txt`.

**Optional follow-ups (not in scope unless you ask):** a 15 s cutdown for ads, burnt-in captions variant, poster-frame stills pack for the store listing.
