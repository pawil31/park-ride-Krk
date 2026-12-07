# Get the app into the car with Google Play internal testing

Android Auto shows apps built with the Car App Library (like this one) in a real car **only if
Google Play installed them**. The "Unknown sources" developer switch doesn't cover these apps
([Google's testing docs](https://developer.android.com/training/cars/testing)). Google Play's
**internal testing** track solves this: no review, up to 100 testers, and the app is installed by
Play.

What you do once, in order:

1. [Create an upload key](#1-create-the-upload-key-on-your-computer) (about 5 minutes)
2. [Give it to GitHub](#2-store-the-key-in-github) (about 5 minutes)
3. [Build the Play bundle](#3-build-the-play-bundle) (CI does it)
4. [Create a Google Play developer account](#4-create-the-google-play-developer-account) ($25 once; identity check can take a few days)
5. [Create the app in Play Console](#5-create-the-app-in-play-console)
6. [Turn on Android Auto](#6-turn-on-android-auto-for-the-app)
7. [Release it to internal testing](#7-release-to-internal-testing)
8. [Install it on the phone and use it in the car](#8-install-on-the-galaxy-and-use-it-in-the-car)

Then each update is [two clicks](#updating-the-app).

---

## 1. Create the upload key (on your computer)

Google Play only accepts bundles signed with your own key. You create it once and keep it. You
need `keytool`, which comes with Android Studio.

**Windows (PowerShell):**

```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -storetype PKCS12 -keystore upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

**macOS (Terminal):**

```bash
"/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool" -genkeypair -v -storetype PKCS12 -keystore upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

It asks for a password (at least 6 characters) and then your name, city and so on. Only the
password matters; the rest can be anything. At the end, type `yes`.

You now have `upload-key.jks` in the current folder.

- **Keep a copy** of `upload-key.jks` and its password somewhere safe (a password manager or your
  own cloud drive). If you lose it, Google can reset it, but it takes a support request.
- **Never commit it** to the repository (`.gitignore` already blocks `*.jks`).

## 2. Store the key in GitHub

GitHub Actions signs the bundle with the key, so it needs the key as text (base64).

**Windows (PowerShell, in the same folder):**

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD\upload-key.jks")) | Set-Clipboard
```

**macOS:**

```bash
base64 -i upload-key.jks | pbcopy
```

The text is now on your clipboard. Then:

1. Open the repository on GitHub → **Settings** → **Secrets and variables** → **Actions**.
2. Click **New repository secret**. Name: `UPLOAD_KEYSTORE_BASE64`. Secret: paste. **Add secret**.
3. Click **New repository secret** again. Name: `UPLOAD_KEYSTORE_PASSWORD`. Secret: the password
   from step 1. **Add secret**.

Secrets can't be read back by anyone, including you, and they aren't passed to builds of pull
requests from forks.

## 3. Build the Play bundle

1. On GitHub, open **Actions** → **Build APK** → **Run workflow**, choose the `main` branch and
   click **Run workflow**. (Every push also runs it.)
2. When the run is green, open **Releases** → **Latest build**. Next to `park-ride-krk.apk` there
   is now **`park-ride-krk.aab`**. Download it to your computer; you upload it in step 7.

Each run gets a higher version code (the run number), because Play refuses to accept the same
version code twice.

## 4. Create the Google Play developer account

Use a computer; it's easier than the phone.

1. Go to <https://play.google.com/console/signup> and sign in with the Google account you want to
   own the app (your usual Gmail is fine).
2. Choose **Yourself** (a personal account), not an organisation.
3. Fill in the developer name (shown on Play if you ever publish publicly), contact email and
   phone. Both are confirmed with one-time codes.
4. Answer the questions about your experience and plans. "Personal project, for myself and a few
   people" is a fine answer.
5. Pay the **US$25** one-time fee with a credit or debit card in your own name (prepaid cards are
   refused).
6. **Verify your identity:** Play Console asks for a photo of a government ID (dowód osobisty or
   passport). The name must match your payment profile. Approval usually takes from a few hours to
   a few days; you get an email.
7. If Play Console asks you to **verify access to an Android device**, install the **Google Play
   Console** app on the Galaxy S25, sign in with the same account and follow the prompt.

Requirements: you must be at least 18. Google's own description of the steps:
[Creating a developer account](https://support.google.com/googleplay/android-developer/answer/13628312).

New personal accounts must run a closed test with 12 testers for 14 days before they can publish
to **production** (everyone on Play). **Internal testing has no such requirement**, so it doesn't
matter here.

## 5. Create the app in Play Console

1. In <https://play.google.com/console>, click **Create app**.
2. App name: `P+R Kraków`. Default language: Polish or English. App or game: **App**. Free or
   paid: **Free**.
3. Tick the two declarations (Developer Program Policies, US export laws) and click
   **Create app**.

The package name (`com.pawil31.parkridekrk`) is taken from the first bundle you upload and can
never change.

## 6. Turn on Android Auto for the app

1. In the app's menu on the left, open **Test and release** → **Advanced settings** (the exact
   place may move; you can also type "Form factors" into the search box at the top).
2. Open the **Form factors** tab, click **Add form factor** and choose **Android Auto**.
3. Accept the Android Auto terms. Android Auto uses the same tracks as phones, so there is nothing
   else to choose.

Google's description: [Distribute to cars](https://developer.android.com/training/cars/distribute).

## 7. Release to internal testing

**Add yourself as a tester:**

1. Open **Test and release** → **Testing** → **Internal testing** → **Testers** tab.
2. Click **Create email list**, name it (e.g. `Me`), add the Gmail address **that the Play Store
   on your Galaxy uses**, and save. Add family members here too if you want.
3. Tick the list and click **Save**.

**Upload the bundle:**

1. Still in **Internal testing**, click **Create new release**.
2. The first time, Play asks about **Play App Signing**: keep the default ("Google generates and
   protects the app signing key") and continue. Your `upload-key.jks` stays the upload key.
3. Drag in `park-ride-krk.aab` from step 3.
4. Release name: filled in automatically (the version). Release notes: e.g. `Pierwsza wersja`.
5. Click **Next** (or **Save**), then **Save and publish** / **Start rollout to Internal testing**.

If the review page lists errors instead of letting you publish, Play wants some of the **App
content** forms first (in the left menu under **Policy and programs** → **App content**, or
shown on the Dashboard). Answers for this app:

| Form | Answer |
| --- | --- |
| Privacy policy | `https://github.com/pawil31/park-ride-krk/blob/main/PRIVACY.md` |
| App access | All functionality is available without special access |
| Ads | No, the app has no ads |
| Content rating | Category "All other app types", answer No to every question |
| Target audience | 18 and over |
| Data safety | No data collected, no data shared |
| Government app / Financial features / Health | No / None / None |
| News app | No |

Warnings (yellow) don't block an internal test; only errors (red) do.

## 8. Install on the Galaxy and use it in the car

1. **Uninstall the old app first.** The APK from GitHub that you installed before has the same
   package name but a different signature, so Play can't install over it. On the phone:
   Settings → Apps → **P+R Kraków** → Uninstall. (From now on, APKs from GitHub install as a
   separate app called **P+R Kraków (debug)**, so this is a one-time step.)
2. In Play Console, **Internal testing** → **Testers** tab, under **How testers join your test**,
   click **Copy link**. Send it to yourself (e-mail, WhatsApp, etc.).
3. Open the link **on the Galaxy**, signed in with the tester Gmail. Tap **Accept invite**, then
   **download it on Google Play** and **Install**.

   If Play says the app isn't available, wait: the first release can take from a few minutes to
   a few hours to process. Check that the Play Store on the phone uses the same Gmail you added
   as a tester.
4. Connect the phone to the Golf. **P+R Kraków** appears in the Android Auto launcher. If it
   doesn't: on the phone open Android Auto settings → **Customise launcher** and make sure it's
   ticked; then unplug, restart the phone and connect again.

The "Unknown sources" switch in Android Auto's developer settings is no longer needed for this
app (you can leave it on for other apps).

---

## Updating the app

1. Push a change (or click **Run workflow**). When it's green, download the new
   `park-ride-krk.aab` from **Releases** → **Latest build**.
2. Play Console → **Internal testing** → **Create new release** → upload → **Save and publish**.

The phone updates it like any Play app (or open its page in Play Store and tap **Update**).

## If something goes wrong

| Problem | Fix |
| --- | --- |
| No `park-ride-krk.aab` in the release | The two secrets from step 2 are missing or misnamed. The step "Build signed bundle for Google Play" in the Actions run shows the error. |
| Actions error `keystore password was incorrect` | `UPLOAD_KEYSTORE_PASSWORD` doesn't match the key. Update the secret. |
| Actions error `Tag number over 30` / `Invalid keystore format` | The base64 text was damaged. Copy it again with the command from step 2 (on Windows use the PowerShell command, not `certutil`). |
| Play: "Version code 12 has already been used" | Run the workflow again to get a new version code. |
| Play: "Your app must target API level 36" | Make sure you upload a bundle built from this version of the repository (it targets API 36). |
| Play: "upload key is not the expected key" | The bundle was signed with a different key than the first upload. Use the same `upload-key.jks` you uploaded first, or request an upload key reset in Play Console → App integrity. |
| Play Store: "App not installed" / "conflicts with an existing package" | Uninstall the old sideloaded P+R Kraków (step 8.1). |
| Website: after **Install** and the password or fingerprint, "the requested URL was not found on this server" | The Play website's install-to-phone doesn't work for internal test builds. Install from the **Play Store app** instead: on the web page tap **View in the Play Store app**. |
| Play Store app: "Item not found" ("Nie znaleziono elementu"), while the website shows the app | Settings → Apps → **Google Play Store** → Storage → **Clear cache**, then **Force stop**; do the same (cache only) for **Google Play services**, and open the link again. If it still fails, wait: a new app's first release can take a few hours to reach the Play Store app. |
| Phone with Intune (work profile) | The tester link must open in the **personal** Play Store, signed in with the tester Gmail, not the work one with the briefcase. Android Auto only shows apps from the personal side. |
