════════════════════════════════════════════════════════
  GESTURE LAUNCHER — Draw to open any app
  Full Android Studio project (Kotlin)
════════════════════════════════════════════════════════

HOW TO BUILD
────────────
1. Open Android Studio → File → Open → select this folder
2. Let Gradle sync finish
3. Build → Make Project (Ctrl+F9)
4. Run on your phone

FIRST TIME SETUP ON PHONE
──────────────────────────
1. Open the app
2. Tap "Start Service" → grant Overlay permission when asked
3. Tap "Manage Gestures" → tap + button
4. Draw your gesture on the dark screen (any shape — letter, circle, zigzag)
5. Tap "Pick App →" and choose the app
6. Tap "Save Gesture"
7. Repeat for as many apps as you want (no limit!)

USING GESTURES
──────────────
1. The glowing cyan orb is always visible on screen
2. Tap the orb to enter draw mode (screen dims)
3. Draw your gesture
4. App launches automatically!
5. If not recognized → tries again, tap orb again

TRAIL STYLES (13 total)
────────────────────────
Neon Cyan     — electric blue-cyan glow (default)
Neon Pink     — hot pink neon glow
Neon Green    — green plasma glow
Laser Red     — sharp red laser beam
Ice Blue      — cold frosted glow
Gold          — golden shimmer
Matrix        — green on black hacker style
Fire          — animated fire colors (red→orange→yellow)
Rainbow       — full spectrum along path
Glitter       — white trail + pink/purple sparkles
Ghost         — soft transparent smoke
Chalk         — rough white chalk texture
Plain White   — clean simple white line

Change style anytime in Manage Gestures → Trail Style dropdown.

TIPS FOR BEST RECOGNITION
──────────────────────────
• Draw gestures consistently (same size, same direction)
• Simple shapes work best: L, Z, V, circle, triangle, line
• Avoid very similar gestures for different apps
• Recognition threshold: 70% match required
• If wrong app launches → delete and re-record that gesture

RECOGNITION ENGINE
──────────────────
Uses the $1 Unistroke Recognizer algorithm — the same used in
research and many commercial apps. It's rotation-invariant and
scale-invariant, so drawing slightly different sizes is fine.
