# \# VoxSentinel — Privacy-Preserving Edge AI for Real-Time Voice Phishing Detection

# 

# VoxSentinel is an on-device, offline Android framework for detecting voice phishing during an active phone call, built for Indian code-mixed speech (Tamil/Kannada + English) on budget hardware.

# 

# \## Phase 1 Complete ✅

# \- Live dual-party call capture on stock Redmi Note 9 Pro (Android 12 / MIUI 14)

# \- Shizuku UserService with `com.android.shell` attribution fix

# \- Auto start on `OFFHOOK`, auto stop on `IDLE`

# \- Foreground service to survive MIUI background kills

# \- 16 kHz mono PCM16LE streaming over localhost socket

# \- Verified both sides audible (VoLTE ON and OFF)

# 

# \## Capture Attribution Fix

# Naive Shizuku calls fail with:

# `AppOps SecurityException: package ... under uid 2000`

# Fixed using:

# \- `ContextWrapper` reporting `com.android.shell`

# \- Explicit `AttributionSource(uid=2000, package="com.android.shell")`

# \- `AudioRecord.Builder.setContext(shellContext)`

# \- `Binder.clearCallingIdentity()`

# 

# \## Next

# \- Phase 2: Indian 5-stage vishing taxonomy + Tanglish/Kanglish dataset

# \- Phase 3: Silero VAD + IndicWhisper + code-switch normalizer

# \- Phase 4: MuRIL 5-stage classifier + time-decayed risk engine

# \- Phase 5: Live alert UI + trusted-contact escalation

