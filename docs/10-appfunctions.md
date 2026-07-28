# 10 · App Functions (reference only)

> **This topic is documentation-only in this project.** We attempted to wire in the real
> `androidx.appfunctions:appfunctions:1.0.0-alpha10` dependency (following Google's own official
> AppFunctions implementation guidance), but it fails to build here: this project's Android Gradle
> Plugin 9.2.1 uses the newer **"built-in Kotlin"** compilation mode (the default since AGP 9.0,
> and it now carries a runtime dependency on Kotlin Gradle Plugin 2.2.10 — which is exactly the
> Kotlin version this project is pinned to), and the KSP release that matches that Kotlin version,
> `2.2.10-2.0.2`, hits a known, real compatibility bug when built-in Kotlin is active: *"Using
> kotlin.sourceSets DSL to add Kotlin sources is not allowed with built-in Kotlin"* — tracked as
> [google/ksp issue #2729](https://github.com/google/ksp/issues/2729). That specific issue has
> since been fixed upstream, but only for the KSP line that ships aligned with **Kotlin 2.3.x**
> (KSP moved to a unified `X.Y.Z` versioning scheme matching its target Kotlin version starting at
> `2.3.0`, and the fix landed around `2.3.4`) — it was never backported to the `2.2.10` line this
> project uses. (AGP's own error message points at an escape hatch,
> `android.disallowKotlinSourceSets=false` in `gradle.properties`, but that just re-enables the
> legacy source-set handling built-in Kotlin exists to replace, so we didn't reach for it.) Rather
> than force an unrelated Kotlin version bump across the whole app just for one demo, we're
> documenting the real, correct implementation shape here as reference material instead of wiring
> in code that can't compile.

Because of that, unlike every other topic in this project, there is **no working demo module** —
only this doc plus an info screen
(`learn/appfunctions/AppFunctionsInfoScreen.kt`) that explains the situation in the app UI without
importing anything from `androidx.appfunctions`.

---

## What AppFunctions is

**AppFunctions** (Jetpack: `androidx.appfunctions`) lets an app expose specific capabilities —
discrete, well-described "workflows" — that system AI agents and assistants can discover and invoke
**directly, without opening the app's UI**. A user could say "convert 100 dollars to euros" to an
assistant, the assistant discovers that this app exposes a `convertCurrency` capability matching
that intent, calls it in-process (or in the app's process, depending on host), and reads back a
structured result — no activity launch, no screen, no manual navigation.

This is conceptually similar to how Shortcuts/App Actions worked, but instead of matching fixed
phrase templates, the system relies on an LLM-friendly description of the function (via KDoc) to
decide when and how to call it, and gets back a typed, structured object rather than just firing an
intent.

## Prerequisites

- **`targetSdk 36`+.** AppFunctions became part of the Android platform API starting with
  Android 16 (API 36).
- **Always use the Jetpack library**, never the platform API directly — `androidx.appfunctions`
  handles backward compatibility for you (down-level devices, OEM differences), the same way
  almost every other `androidx.*` library wraps a platform capability.

## The real Gradle setup

```kotlin
// app/build.gradle.kts
plugins {
    id("com.google.devtools.ksp")
    // ...existing plugins
}

dependencies {
    implementation("androidx.appfunctions:appfunctions:1.0.0-alpha10")
    implementation("androidx.appfunctions:appfunctions-service:1.0.0-alpha09") // latest at time of writing; appfunctions/-compiler are on alpha10, -service trails slightly — versions are published independently, check maven.google.com for the current set
    ksp("androidx.appfunctions:appfunctions-compiler:1.0.0-alpha10")
}

ksp {
    arg("appfunctions:aggregateAppFunctions", "true")
}
```

`appfunctions` is the annotations/runtime API you code against; `appfunctions-service` provides the
`AppFunctionService` base class used when you host functions behind a bound service;
`appfunctions-compiler` is the KSP processor that reads your `@AppFunction`/`@AppFunctionSerializable`
annotations and generates the registration/metadata glue. The `aggregateAppFunctions` KSP arg tells
the compiler to collect all `@AppFunction`s across the module into one aggregated registration —
Google's own troubleshooting guidance calls out checking that this is set to `"true"` when
functions aren't being discovered.

## Declaring the app's capabilities to the system

Two files describe what your app offers, in a form an LLM-based assistant can reason about:

**`res/xml/app_metadata.xml`** — a natural-language description of the app's overall AppFunctions
surface (patterns, constraints):

```xml
<AppFunctionAppMetadata xmlns:appfn="http://schemas.android.com/apk/androidx.appfunctions"
    appfn:description="This app converts amounts between currencies using live exchange rates.
    Operational Patterns:
    - Use 'convertCurrency' to convert an amount from one currency to another.
    Constraints:
    - Currency codes are 3-letter ISO 4217 codes (e.g. USD, EUR, INR)."
    appfn:displayDescription="@string/appfunctions_user_visible_description" />
```

**`AndroidManifest.xml`** — an application-level `<property>` pointing at that resource:

```xml
<application ...>
    <property
        android:name="android.app.appfunctions.app_metadata"
        android:resource="@xml/app_metadata" />
</application>
```

## Annotation rules

- `@AppFunction(isDescribedByKDoc = true)` on the function itself. `isDescribedByKDoc = true` tells
  the KSP compiler to extract the function's description (and per-parameter descriptions) straight
  from its KDoc, so the assistant's model of "what this does" and "what these arguments mean" comes
  from documentation you'd write anyway.
- `@AppFunctionSerializable(isDescribedByKDoc = true)` on any data class you accept or return.
  **Document every property inline, on the property itself** — never with class-level `@param` or
  `@property` KDoc tags. KSP only extracts documentation from **inline property KDoc**; class-level
  `@param`/`@property` tags are silently ignored for this purpose.
- The **first parameter must be `androidx.appfunctions.AppFunctionContext`** — the platform-supplied
  execution context for that invocation (distinct from a regular Android `Context`, though you can
  get one from it if you need platform APIs).
- The function **must be a `suspend fun`**.
- AppFunctions run on the **UI thread by default** — you must explicitly switch dispatcher
  (`withContext(Dispatchers.IO)`) for any I/O or CPU-bound work, exactly like you would in a
  ViewModel that forgot to do so.
- **Supported parameter/return types**: primitives (`Int`, `Long`, `Float`, `Double`, `Boolean`) and
  their arrays; `String`; `PendingIntent`; `Uri`; `LocalTime`/`LocalDate`/`LocalDateTime`/`Instant`;
  any `@AppFunctionSerializable`-annotated class; and `List` of any of the above. Nothing else —
  no arbitrary POJOs, no `Parcelable` by itself, no generic maps.
- **Errors are thrown, not returned**: throw a subclass of `androidx.appfunctions.AppFunctionException`
  (e.g. `AppFunctionInvalidArgumentException` for bad input, `AppFunctionAppUnknownException` for an
  unexpected app-side failure) so the caller gets a structured, typed failure reason instead of a
  generic crash.
- **Never expose a destructive action without a confirmation step**, and never return or accept
  highly sensitive data (passwords, financial secrets) through a function an assistant can invoke
  autonomously — there is no user-present UI in the loop to catch a mistake.

## Illustrative code sample

This is **not compiled anywhere in this app** — the dependency isn't wired in (see the callout
above). It's written to show the correct shape, using this app's real
`GetLatestRateUseCase`/`NetworkModule`, so it can be copied into a real module once the KSP/AGP
compatibility gap closes.

```kotlin
package dev.example.currencyconverter.learn.appfunctions

import androidx.appfunctions.AppFunction
import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionContext
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionSerializable
import dev.example.currencyconverter.data.NetworkModule
import dev.example.currencyconverter.domain.GetLatestRateUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Currency-conversion capabilities exposed to system AI agents via AppFunctions.
 */
class CurrencyAppFunctions {

    private val getLatestRate = GetLatestRateUseCase(NetworkModule.provideCurrencyRepository())

    /**
     * Converts [amount] from [fromCurrency] to [toCurrency] using the latest published exchange
     * rate.
     *
     * @param appFunctionContext the platform-provided execution context for this invocation.
     * @param amount the quantity of [fromCurrency] to convert. Must be non-negative.
     * @param fromCurrency the source currency, as a 3-letter ISO 4217 code (e.g. "usd").
     * @param toCurrency the target currency, as a 3-letter ISO 4217 code (e.g. "eur").
     * @return the converted amount, denominated in [toCurrency].
     */
    @AppFunction(isDescribedByKDoc = true)
    suspend fun convertCurrency(
        appFunctionContext: AppFunctionContext,
        amount: Double,
        fromCurrency: String,
        toCurrency: String
    ): ConvertedAmount = withContext(Dispatchers.IO) {
        val from = fromCurrency.lowercase()
        val to = toCurrency.lowercase()

        val rates = getLatestRate(from).getOrElse { failure ->
            throw AppFunctionAppUnknownException(
                "Could not fetch latest rates for '$from': ${failure.message}"
            )
        }.rates

        val rate = rates[to]
            ?: throw AppFunctionInvalidArgumentException("Unknown target currency: $toCurrency")

        ConvertedAmount(amount = amount * rate, currency = toCurrency.uppercase())
    }
}

/**
 * The result of converting an amount from one currency into another.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ConvertedAmount(
    /** The converted numeric amount, denominated in [currency]. */
    val amount: Double,
    /** The 3-letter ISO 4217 currency code [amount] is denominated in, e.g. "EUR". */
    val currency: String
)
```

Note the inline `/** ... */` KDoc on each `ConvertedAmount` property — that's what
`isDescribedByKDoc = true` actually extracts; a class-level KDoc block with `@param amount ...`
would be silently ignored by the compiler for documentation purposes.

## Testing once wired

Once the toolchain gap is closed and this actually builds, AppFunctions register themselves into
**AppSearch**, and Google documents `adb shell am` / `pm` tooling to list and invoke them without
going through an assistant at all — useful for verifying a function is discoverable and behaves
correctly before wiring up any AI surface. Rather than guess at exact flags here (they're easy to
get subtly wrong and this app can't currently exercise them), see the official reference:
https://developer.android.com/agents/skills/device-ai/appfunctions/references/adb-interaction-testing

## Further reading

- https://developer.android.com/jetpack/androidx/releases/appfunctions
- https://developer.android.com/agents/skills/device-ai/appfunctions/references/implementation-configuration
