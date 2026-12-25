# Pre-run setup: reach the signed-in home screen

Move the open app past first-launch dialogs, consent screens, sign-in and any
post-login onboarding wizard or modal so the QA tester's `01.png` starts on the
signed-in main screen. Do not evaluate UX or write any report.

## Controller (one command per call, full script path as given in your prompt)
Every action command prints the updated visible UI elements (`centre=(X,Y)` and
`bounds=(x,y,w,h)`):
- Inspect current screen once at start:
  `python3 scripts/setup_ctl.py --platform <android|ios> inspect`
- Tap at `(X, Y)`:
  `python3 scripts/setup_ctl.py --platform <android|ios> tap X Y`
- Tap a field at `(X, Y)` and type text in one call:
  `python3 scripts/setup_ctl.py --platform <android|ios> tap-type X Y "text"`
- Type into the focused field:
  `python3 scripts/setup_ctl.py --platform <android|ios> type "text"`
- Scroll, navigate or wait:
  `python3 scripts/setup_ctl.py --platform <android|ios> scroll down` (or `scroll up` | `back` | `dismiss-sheet` | `enter` | `wait 2`)
- Hand off as soon as the target screen is open and unobstructed:
  `python3 scripts/setup_ctl.py --platform <android|ios> done "Home"`
- Stop if blocked after 4 distinct attempts:
  `python3 scripts/setup_ctl.py --platform <android|ios> blocked "short reason"`

## Steps
1. Run `inspect` to read the first screen.
2. Accept or dismiss system permission prompts, privacy consent checkboxes and
   first-launch intro screens (`scroll down` when a continue button or checkbox
   sits below the fold at large text sizes).
3. If the app shows a sign-in screen, read `test_account.md` and sign in with
   `tap-type` (including any OTP / verification code listed there).
4. Complete or skip any first-login setup wizard and close promotional or
   informational overlays until the main screen is clear.
5. If your prompt specifies an extra starting screen after sign-in, navigate to
   that screen too, then run `done` and stop immediately.
