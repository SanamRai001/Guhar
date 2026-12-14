# Guhar (experimental)
Listens for screams on an Android phone and texts a trusted contact your location.

**Do not rely on this for your safety.** It can miss real emergencies and raise false alarms.
It does not call police or ambulance.

## Setup
1. Download the YAMNet TFLite classification model *with metadata* (Kaggle Models, "yamnet").
2. Save it as `app/src/main/assets/yamnet.tflite`.
3. Open the folder in Android Studio and run on a real phone with a SIM.
4. Test with a contact who knows it is a test. SMS charges apply.

## Also included
Daily rules (medicine, home by, check-in), fall alerts, low battery text, manual SOS, test mode.
Fall and battery alerts work only while listening is on. "Home by" needs a tap on Done; it does not check location.
Rules need the phone to be on. Fall thresholds are untested guesses.

## Known limits
- TV and movie screams from other devices can trigger it.
- After a reboot you must tap the reminder and restart it. Some phones may still stop it despite the battery exemption.
- If listening stops, the contact is not told yet.
- Google Play restricts SMS permission, so share via GitHub or F-Droid.

## Help wanted
Movie/TV rejection, heartbeat messages, safe words, threshold testing.


## Other features
- Manual SOS button, several SOS contacts, test mode.
- Daily rules (medicine, reach home, I'm OK): press Done within 30 minutes or the contact is texted.
  "Reach home" is confirmed by tapping Done, not by GPS.
- Fall detection and low battery message, only while listening is on.
- A phone that is off sends nothing.

## Consent and privacy
Use it on your own phone, or with the user's clear agreement. Audio stays on the phone and is not saved.

## Emergency numbers and settings
The country comes from location, then the mobile network. "Call emergency" opens the dialer and the
user presses call. Settings: own number, SOS message, reminder time, fall detection, sensitivity.

## Reliability
- Scream and fall detection are experimental and OFF by default. Turn on in Settings, then restart.
- Each SMS shows its result and is tried up to 4 times. "Sent" does not mean it was read.
- Every 15 minutes or so the app warns you if the service has stopped. Android may delay or block this.

## License
Apache-2.0, see LICENSE.
