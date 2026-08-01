# 1 · Deeplinking

> **Goal:** open a *specific* screen inside the app directly from an external URI — e.g. a link
> `currencyapp://learn/deeplink/eur` should launch the app straight onto the EUR detail screen,
> not the home menu.

Files involved:
- `learn/LearnNavHost.kt` — registers the deep-linkable destination
- `learn/deeplink/DeepLinkScreen.kt` — the target screen
- `AndroidManifest.xml` — the `<intent-filter>` entries that tell Android which URIs we handle
- `learn/LearnDestinations.kt` — route + URI constants shared by both

---

## The mental model

A deep link is just an `Intent` with `action = VIEW` and a `data` URI. Two things must line up:

1. **The manifest** must declare an `<intent-filter>` that *matches the URI shape*, so Android
   knows your app can open it (this is what makes your app appear as a handler).
2. **Something inside the app** must map that URI to an actual screen. With Navigation Compose,
   that's the `deepLinks = [...]` list on a `composable(...)`.

If only #1 exists, the app opens but doesn't know where to go. If only #2 exists, the OS never
routes the link to you in the first place.

---

## Two kinds of deep link (this project implements both)

| | Custom scheme | https App Link |
|---|---|---|
| Example | `currencyapp://learn/deeplink/eur` | `https://currency.example.dev/learn/deeplink/eur` |
| Setup | Works immediately | Requires hosting `assetlinks.json` on the domain |
| Verification | None | `android:autoVerify="true"` + Digital Asset Links |
| Behaviour | May show an app chooser | Opens your app directly once verified |
| Use it for | Internal/testing, app-to-app | Real user-facing web links |

---

## Step-by-step: how it's wired

### Step 1 — Declare the intent-filters (manifest)

In `AndroidManifest.xml`, on `MainActivity`:

```xml
<!-- Custom scheme: currencyapp://learn/... -->
<intent-filter>
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />
    <data android:scheme="currencyapp" android:host="learn" />
</intent-filter>

<!-- https App Link: https://currency.example.dev/learn/deeplink/... -->
<intent-filter android:autoVerify="true">
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />
    <data
        android:scheme="https"
        android:host="currency.example.dev"
        android:pathPrefix="/learn/deeplink" />
</intent-filter>
```

- `BROWSABLE` is what lets a **web browser** (or `adb`) hand the link to your app.
- `autoVerify="true"` triggers **App Links verification**: on install, Android fetches
  `https://currency.example.dev/.well-known/assetlinks.json` and checks it lists this app's
  package + signing certificate. Only then does the https link skip the chooser.

### Step 2 — Register the deep link on the destination (Navigation Compose)

In `LearnNavHost.kt`:

```kotlin
composable(
    route = LearnDestinations.DEEPLINK_ROUTE,           // "deeplink/{itemId}"
    arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
    deepLinks = listOf(
        navDeepLink { uriPattern = "currencyapp://learn/deeplink/{itemId}" },
        navDeepLink { uriPattern = "https://currency.example.dev/learn/deeplink/{itemId}" }
    )
) { backStackEntry ->
    val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
    DeepLinkScreen(itemId = itemId, onBack = { navController.popBackStack() })
}
```

The `{itemId}` placeholder in the `uriPattern` maps onto the `{itemId}` route argument, so the
value from the URL becomes a normal navigation argument.

### Step 3 — Read the argument in the screen

In `DeepLinkScreen.kt` the `itemId` is just a `String`. Crucially, **the screen can't tell how it
was reached** — in-app navigation, custom scheme, or App Link all deliver the same argument. That's
the whole point: one destination, many entry points.

```kotlin
val prettyName = NetworkModule.mapOfCurrency[itemId.lowercase()]
    ?.takeIf { it.isNotBlank() } ?: "Unknown currency"
```

---

## How the URI flows to the screen

```
currencyapp://learn/deeplink/eur
        │
        ▼
Android matches the <intent-filter> in the manifest
        │  (starts / resumes MainActivity with an ACTION_VIEW Intent)
        ▼
NavHost sees a pending deep-link Intent
        │  matches it against each composable's navDeepLink uriPattern
        ▼
"deeplink/{itemId}"  →  itemId = "eur"
        ▼
DeepLinkScreen(itemId = "eur")
```

---

## Try it

With the app installed and a device/emulator connected:

```bash
# Custom scheme
adb shell am start -a android.intent.action.VIEW \
  -d "currencyapp://learn/deeplink/jpy"

# https App Link (will open the app once assetlinks.json is verified,
# otherwise Android may show a chooser)
adb shell am start -a android.intent.action.VIEW \
  -d "https://currency.example.dev/learn/deeplink/gbp"
```

You should land directly on the Deeplinking screen showing the resolved currency.

> The in-app "Deeplinking" menu item navigates to `deeplink/eur` the *normal* way, proving the
> same destination is reachable both internally and externally.

---

## Making the https App Link actually verify (production)

1. Host this JSON at `https://currency.example.dev/.well-known/assetlinks.json`:

   ```json
   [{
     "relation": ["delegate_permission/common.handle_all_urls"],
     "target": {
       "namespace": "android_app",
       "package_name": "dev.example.currencyconverter",
       "sha256_cert_fingerprints": ["<YOUR_APP_SIGNING_SHA256>"]
     }
   }]
   ```

2. Get the fingerprint with:
   ```bash
   ./gradlew signingReport   # look for SHA-256 under the relevant variant
   ```
3. Reinstall the app; check verification with:
   ```bash
   adb shell pm get-app-links dev.example.currencyconverter
   ```

---

## Common pitfalls

- **Forgetting `BROWSABLE`** → links from browsers/`adb` won't reach the app.
- **`uriPattern` ≠ `<intent-filter>` shape** → the OS opens your app but Navigation can't route it.
  Keep them in sync (that's why both live next to the constants in `LearnDestinations.kt`).
- **App Link opens a chooser instead of the app** → `assetlinks.json` missing/wrong fingerprint,
  or you're testing with a debug signing key not listed in it.
- **Argument is null** → the `{itemId}` name must be identical in the route, the `navArgument`, and
  the `uriPattern`.

## Further reading
- Navigation deep links: https://developer.android.com/guide/navigation/design/deep-link
- App Links & Digital Asset Links: https://developer.android.com/training/app-links
