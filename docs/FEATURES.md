# MorseFa 1.1.0 — Feature Notes

## Reference-inspired structure
The supplied 9-page DitDah PDF shows an overview/home dashboard, a level-based tutorial, a touch telegraph key, an alphabet reference, a translator with transmit controls, an audio decoder, and settings. MorseFa uses those functional areas as a reference while keeping a separate Persian-first visual identity.

## Implemented in this source package
- Persian/English interface with RTL/LTR layout direction.
- Text-to-Morse and Morse-to-text for Latin letters, digits, common punctuation, spaces, and a reversible app-defined Persian extension alphabet.
- Alphabet reference screen.
- Touch telegraph key: short press creates a dot; long press creates a dash.
- Audio, haptic, and camera-flash signal output.
- Adjustable WPM and generated audio tone frequency.
- Beginner quiz and basic progress score.
- Personal code studio with local persistence, duplicate-code validation, text export/share, and text import.
- Personal substitution-code encode/decode screen based on the saved codebook.
- Experimental microphone-based amplitude/timing decoder.
- Light/dark appearance and app language toggle.
- Custom vector launcher icon.

## Important limitations
- The Persian extension alphabet is a MorseFa-specific mapping, not a universal or officially standardized Persian Morse alphabet.
- The microphone decoder uses a simple amplitude threshold and fixed timing reference. Different devices, microphones, room noise, and WPM can affect recognition. It needs testing and calibration on physical phones.
- The personal cipher is a substitution code, not modern cryptography. It is suitable for playful/private code exercises, not for protecting sensitive information.
- The learning content is a starter course and quiz, not yet a full adaptive curriculum.
- Flash output depends on device hardware and Android camera permission.

## Local data and permissions
The codebook and preferences are stored locally with SharedPreferences. Android backup is disabled by default. Microphone and camera permissions are requested only when the related feature is used.
