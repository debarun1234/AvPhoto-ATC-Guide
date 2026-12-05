# Releasing BLR Spotter to Google Play

## 1. One-time: make the upload key
Run this once, in a folder outside the repo (or inside it; `*.jks` and `keystore.properties` are git-ignored):

```
keytool -genkeypair -v -keystore blr-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Pick a strong password and write down the passwords. **Back up `blr-upload.jks` and the passwords somewhere safe outside this computer.** With Play App Signing a lost upload key can be reset through Play support, but it takes days.

Create `keystore.properties` in the repo root:

```
storeFile=blr-upload.jks
storePassword=YOUR_PASSWORD
keyAlias=upload
keyPassword=YOUR_PASSWORD
```

`storeFile` is relative to the repo root. Do not commit either file.

## 2. Build
1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`. `versionCode` must be higher for every upload.
2. Android Studio: Build > Generate Signed App Bundle, or in a terminal `./gradlew :app:bundleRelease`.
3. Output: `app/build/outputs/bundle/release/app-release.aab`.
4. Keep `app/build/outputs/mapping/release/mapping.txt` for that version; Play can use it to read crash traces.

Without `keystore.properties` the release build is signed with the debug key. Play rejects that, so it is safe for a local test but cannot be uploaded.

## 3. Test the release build before uploading
R8 shrinks and renames code, so test the real thing, not just the debug build:
```
./gradlew :app:assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```
Check on the phone: Now, Spots, Map (tiles, aircraft markers, flight trail), Plan, Settings, About, Privacy, Terms, the Pro banner link, and location allow and deny. If something works in debug but not in release, add a keep rule to `app/proguard-rules.pro`.

## 4. Play Console
1. Create the developer account (one-time 25 USD fee, ID verification).
2. Create app: name BLR Spotter, default language, App, Free.
3. Fill the policy pages: Privacy policy URL, Ads (no), App access (all functionality available without login), Content rating questionnaire, Target audience (13+ or 18+), Data safety, Government apps (no), Financial features (none).
4. Store listing: text and graphics from `store/listing.md` and `store/`.
5. Production needs a closed test first on a personal account created after 13 Nov 2023: 12 testers opted in for 14 continuous days. Create the closed test, upload the AAB, add testers by Google group or email list, then apply for production when Play shows the requirement as met.
6. Turn on Play App Signing when prompted (default for new apps).

## 5. After a release
Tag the commit (`git tag v2026.12.5`). Keep this file in sync if the steps change.
