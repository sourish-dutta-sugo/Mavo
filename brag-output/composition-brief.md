# Hyperframes Composition Brief: Mavo — Your old workflow is dead

## Objective
Create one 32-second launch film in two deliverables: 9:16 social vertical and 16:9 landscape. Use Mavo's real app UI, not invented dashboard art.

## Output
- Project directory: `brag-output/composition/`
- Primary: `brag-output/brag.mp4` — 1080×1920, 30 fps, 32 s
- Landscape: `brag-output/brag-landscape.mp4` — 1920×1080, 30 fps, 32 s
- Poster frames: `brag-output/brag.jpg`, `brag-output/brag-landscape.jpg`

## Source material
- Product: Mavo, free business software for Indian sellers.
- Grounded claims: billing, stock, parties, payments, reports, GST-ready billing, offline-first; README and brand book.
- Tagline: `Record. Transact. Grow.`
- Promise: `Know your numbers. Run your day.`
- Main user flow: Home → create a sale → review ticket/invoice → parties and balances.
- Actual UI sources: extracted screen SVGs at `brag-output/svg-screens/` plus the tap-through preview in `workspace/App preview html/`.
- Preview contains sample data only. Do not use any real customer data.
- Clean logo sources: `workspace/Brand/logo/mavo-lockup-horizontal.svg`, `mavo-mark-mono.svg`.
- Type: Manrope ExtraBold display; Inter body and tabular numbers. Use local files from `workspace/Brand/fonts/`.
- Brand colors: Mavo Signal `#A8F542`, Lime `#8CE025`, Jet `#121212`, Obsidian `#16181D`, Paper `#F9F9F6`, white `#FFFFFF`. Never white on lime.

## Creative direction
- Cinematic thriller energy, kinetic headline cuts, oversize type, crisp UI snaps, strong perspective and layered parallax.
- Lime field dominates hook, product proof, and end card; Obsidian/dark cuts punctuate tension. Use dark UI screens over lime/ink stage.
- Filler words `BLAH. BLAH. SLOW. CLUNKY.` break apart in Scene 2.
- No purple, generic SaaS copy, abstract dashboard art, or fabricated claims.
- Animate the approved mark/lockup by scale, position and rotation; preserve its shape and colors. Use a separate background halo, never recolor the SVG.
- Headlines stay inside social safe areas; giant background words may overlap/crop only if the readable callout remains clear.

## Storyboard
Use `brag-plan.md` as the timing contract. Total 32 s:
1. Hook — 3 s — `STOP SCROLLING.` / `YOUR OLD WORKFLOW IS DEAD.`
2. Tension — 5 s — four filler words, smashed away by lime slashes.
3. Product proof — 14 s — Home, Create sale → review/invoice, Parties/Vouchers; tap ripple and spring card snaps.
4. Escalation — 6 s — Products, GST-ready bill, light/dark offline-first flash.
5. Finale — 4 s — animated Mavo lockup, tagline, `Launching now`.

Layouts:
- Vertical: phone nearly full-height, central 9:16 safe area, layered type behind and callouts in front.
- Landscape: phone at right, oversized headline/callout at left; safe text inside 6–94% horizontal and 10–90% vertical.

## Audio
- Requested `./assets/thriller-score.mp3` is absent. Continue with bundled fallback `happy-beats-business-moves-vol-12-by-ende-dot-app.mp3`; disclose that it is upbeat/cinematic, not a thriller.
- Cue preset: `.agents/skills/brag/assets/music/cues/happy-beats-business-moves-vol-12-by-ende-dot-app.music-cues.json` (109.96 BPM). Use strong cues near 8.74, 17.47, 22.93, 27.30 s when they preserve readability; don't force every animation to a beat.
- SFX: bundled low-risk impact for slashes/reveals, short clicks for simulated taps, one bell for logo payoff. Do not over-score every type flash. No narration.
- Avoid claiming a synthesized riser or sub-bass track; use bundled music/impacts only.

## HyperFrames implementation requirements
- Two independent composition roots: `index.html` vertical, `compositions/landscape.html` landscape.
- Each root declares exact `data-width`, `data-height`, `data-duration="32"`, and `data-fps="30"`.
- Register one paused GSAP timeline under each root's composition ID. Animation state must be seek-safe and fully determined by timeline time.
- Use supported timeline transforms (`x`, `y`, `scale`, `rotation`, `opacity`) for spring-like entrances and perspective staging. Keep perspective as CSS; avoid unsupported stateful animation.
- Keep local media/fonts under `assets/`; no remote runtime dependencies.
- Run `npx hyperframes check` on both roots, inspect sample frames, fix issues, then render both MP4s.
