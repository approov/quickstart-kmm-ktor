# Approov Tutorial: Kotlin Multiplatform Ktor

**This tutorial is for Android and iOS apps written with [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) that use [Ktor](https://ktor.io/docs/client-create-new-application.html) for their API calls.** It adds Approov to a sample app with the [Approov OkHttp package](https://github.com/approov/approov-service-okhttp) on Android and the [Approov NSURLSession package](https://github.com/approov/approov-service-nsurlsession) on iOS. Using another language or networking library? See the [other quickstarts](https://approov.io/resource/quickstarts/).

The sample app, Shapes, asks an API for a random shape. Right now, anyone who copies the app's API key gets a shape too. **After this tutorial, only your app does.**

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/how-it-works-dark.svg">
  <img alt="Now the Shapes app and anyone with a copied API key both get a shape. After this tutorial the app proves to the Approov cloud that it is genuine, gets a token and sends it with a signed request, so a copied key is rejected." src="readme-images/how-it-works-light.svg">
</picture>

## How the Approov packages work

You don't rewrite your Ktor code. Ktor sends each request through an engine: OkHttp on Android, and Darwin, which uses `NSURLSession`, on iOS. You give each engine the client from its Approov package: the `OkHttpClient` from `ApproovService.getOkHttpClient()` on Android, and an `ApproovNSURLSession` on iOS. The client adds what Approov needs to each request. In this tutorial that is step 6.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/package-dark.svg">
  <img alt="Your shared Kotlin code builds Ktor requests as before. Ktor sends them through its engine: OkHttp on Android and Darwin, which uses NSURLSession, on iOS. Each engine uses the client from its Approov package, which adds the Approov token, fills in secure strings, signs the request if you turn it on, and checks the connection goes to the real API. The package uses the Approov SDK, which talks to the Approov cloud." src="readme-images/package-light.svg">
</picture>

To add Approov to your own app later, follow the package READMEs, [OkHttp](https://github.com/approov/approov-service-okhttp) for Android and [NSURLSession](https://github.com/approov/approov-service-nsurlsession) for iOS, and [connect them to Ktor](#next-your-own-app) as this app does.

## What you will do

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/journey-dark.svg">
  <img alt="What the API checks as you go: API key only at step 1, an Approov token from step 7, a signature from step 8, and at step 9 the API key is delivered at runtime as a secure string." src="readme-images/journey-light.svg">
</picture>

Nine steps, about 20 minutes. Each line of code you change is marked with a `STEP` comment and its number. Most steps have a change for Android and one for iOS. You can follow one platform only.

## Before you start

* An Approov account. Your **config string** is in your onboarding email.
* The [Approov CLI](https://docs.approov.io/getting-started/cli-installation/), signed in. Step 9 needs an admin role.
* For Android: [Android Studio](https://developer.android.com/studio) Narwhal 3 Feature Drop 2025.1.3 or later, and an emulator or phone with Android 6.0 or later.
* For iOS: [Xcode](https://developer.apple.com/xcode/) 27.2 or later, and an iPhone simulator or iPhone with iOS 15 or later.
* JDK 17 or 21. The project uses Gradle 8.13, which does not run on JDK 24 or later. If Android Studio uses a newer JDK, choose JDK 17 or 21 in **Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK**. Xcode also builds the shared Kotlin code with Gradle. It uses `JAVA_HOME`, or else an installed JDK 21 or 17.
* This repo:

    ```sh
    git clone https://github.com/approov/quickstart-kmm-ktor.git
    ```

## Run it

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-1-dark.svg">
  <img alt="Step 1 of 9, run it. Changes: run the app." src="readme-images/step-1-light.svg">
</picture>

### Run the app

* **Android:** open the `shapes-app` folder in Android Studio. Choose the `androidApp` run configuration and run the app.
* **iOS:** open `shapes-app/iosApp/iosApp.xcodeproj` in Xcode. Choose the `iosApp` scheme and an iPhone simulator, then run the app. The first build takes a few minutes, because Xcode builds the shared Kotlin code first.

Tap **Get shape**.

<img src="readme-images/shapes-good.png" width="240" alt="The Shapes app on Android showing a square, with only the API key segment of the protection meter filled">

The meter at the top shows what the API checks. Right now it checks only an API key, and the key is inside the app. **Anyone who copies the key gets a shape too.**

<details>
<summary>What else is on the screen</summary>

* **Say hello** checks that the app can reach `https://shapes.approov.io/hello`.
* When a request fails, the card under the shape says why and what to check.
* Each result is also logged, for example `Shapes GET /v3/shapes 400 token_missing <request ID>`: in logcat under the `Shapes` tag on Android, and in the Xcode console on iOS. Include that line if you contact Approov support.
* Each request sends `X-Approov-Quickstart: quickstart-kmm-ktor/android` or `quickstart-kmm-ktor/ios`, so the Shapes API can count how many people reach each step.
</details>

<details>
<summary>Where the code is</summary>

The requests, the timeout and the text on the result card are shared Kotlin code, in `shared/src/commonMain`. Each app only draws the screen: `ShapesScreen.kt` on Android and `ShapesView.swift` on iOS.

Approov has a package and an SDK for each platform, so the tutorial changes a few lines in each app. The URL and the API key are in the shared code, so steps 7 to 9 change them once for both apps.
</details>

## Set up Approov

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/part-setup-dark.svg">
  <img alt="You add the packages in build.gradle.kts and in Xcode, change MainActivity.kt, ContentView.swift and CustomHttpClient.kt, and run approov api -add and approov forcepass -getDevKey in the terminal, so the Approov cloud knows your API and your app." src="readme-images/part-setup-light.svg">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-2-dark.svg">
  <img alt="Step 2 of 9, set up Approov. Changes: build.gradle.kts, Xcode." src="readme-images/step-2-light.svg">
</picture>

### Add the packages

**Android:** uncomment the `STEP 2` line in `shapes-app/shared/build.gradle.kts` and in `shapes-app/androidApp/build.gradle.kts`, then select **Sync Now**:

```kotlin
implementation("io.approov:service.okhttp:3.7.2")
```

**iOS:** in Xcode, choose **File > Add Package Dependencies...** and enter:

```text
https://github.com/approov/approov-service-nsurlsession.git
```

Choose the rule **Up to Next Major Version** from `3.7.0` and select **Add Package**. Add the `ApproovNSURLSession` product to the `iosApp` target. The package brings in the Approov SDK 3.7.0.

<details>
<summary>Why two Gradle files</summary>

The shared module's Android code gives Ktor the client from the package, in step 6. The Android app starts Approov, in step 4. Each module needs the package for its own code.
</details>

<details>
<summary>Using CocoaPods instead</summary>

`shapes-app/iosApp/Podfile` lists the package and the SDK. Run `pod install` in the `shapes-app/iosApp` folder, then open `iosApp.xcworkspace` instead of the project. In step 4, use `import approov_service_nsurlsession` instead of the two imports: CocoaPods puts the whole package in one module. More in the [package README](https://github.com/approov/approov-service-nsurlsession#cocoapods).
</details>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-3-dark.svg">
  <img alt="Step 3 of 9, set up Approov. Changes: terminal." src="readme-images/step-3-light.svg">
</picture>

### Tell Approov about the API

```sh
approov api -add shapes.approov.io
```

<details>
<summary>Why</summary>

The package adds an Approov token only to requests to domains you add here. Approov signs tokens for `shapes.approov.io` with a key the Shapes API knows, so the API can check them.
</details>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-4-dark.svg">
  <img alt="Step 4 of 9, set up Approov. Changes: MainActivity.kt, ContentView.swift." src="readme-images/step-4-light.svg">
</picture>

### Start Approov when the app starts

Uncomment the `STEP 4` lines. Replace `<enter-your-config-string-here>` with your config string.

**Android**, in `MainActivity.kt`:

```kotlin
import io.approov.service.okhttp.ApproovService
...
        ApproovService.initialize(getApplicationContext(), "<enter-your-config-string-here>")
```

**iOS**, in `ContentView.swift`:

```swift
import ApproovNSURLSessionObjC
import ApproovNSURLSession
...
        ApproovService.initialize("<enter-your-config-string-here>", error: nil)
```

The config string tells the Approov SDK which account your app belongs to, and holds that account's public key. It looks like `#123456#K/XPlLtfcwnWkzv99Wj5VmAxo4CrU267J1KlQyoz8Qo=`. It is not a secret. If you can't find it, run `approov sdk -getConfigString`.

<details>
<summary>Where to start Approov in your own app</summary>

Approov starts in each app, not in the shared code, because each platform has its own package. `onCreate()` and `viewDidLoad()` run before the first request here. In your own app, start Approov in your `Application` class on Android and in `application(_:didFinishLaunchingWithOptions:)` on iOS, as the package READMEs show: [OkHttp](https://github.com/approov/approov-service-okhttp#initializing), [NSURLSession](https://github.com/approov/approov-service-nsurlsession#initializing).
</details>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-5-dark.svg">
  <img alt="Step 5 of 9, set up Approov. Changes: terminal, MainActivity.kt, ContentView.swift." src="readme-images/step-5-light.svg">
</picture>

### Let your debug build pass

1. Get your account's development key:

    ```sh
    approov forcepass -getDevKey
    ```

2. Uncomment the `STEP 5` lines, under the `STEP 4` line. Replace `<enter-your-dev-key-here>` with the key.

    **Android**, in `MainActivity.kt`:

    ```kotlin
            if (BuildConfig.DEBUG) {
                ApproovService.setDevKey("<enter-your-dev-key-here>")
            }
    ```

    **iOS**, in `ContentView.swift`:

    ```swift
            #if DEBUG
            ApproovService.setDevKey("<enter-your-dev-key-here>")
            #endif
    ```

**Never ship the dev key.** Any app that holds it passes Approov's checks. `BuildConfig.DEBUG` and `#if DEBUG` keep it out of release builds. Don't commit it to a public repo either.

<details>
<summary>Why, and other ways</summary>

Approov gives a valid token only to an app it recognizes. An app on the emulator or the simulator has no signature that Approov can check, so it never passes on its own. The [development key](https://docs.approov.io/operations/app-signing-certificates/development-and-testing/#using-a-development-key) makes a build that holds it pass, on both platforms, also under the debugger. The lines come after `initialize`, because the package can't use the key before the SDK starts.

Other ways:

* On Android, register your debug certificate as a [development certificate](https://docs.approov.io/operations/app-signing-certificates/development-and-testing/): `approov appsigncert -add ~/.android/debug.keystore -storePassword android -autoReg -dev`.
* Force one device to pass. Run the app once with Approov, then run `approov forcepass -addDevice latest`.
* On an iPhone, [register your Apple development certificate](https://docs.approov.io/getting-started/add-app-signing-certificates/).
</details>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-6-dark.svg">
  <img alt="Step 6 of 9, set up Approov. Changes: CustomHttpClient.kt, ContentView.swift." src="readme-images/step-6-light.svg">
</picture>

### Send requests through Approov

**Android:** in `shared/src/androidMain/kotlin/io/approov/shapes/CustomHttpClient.kt`, uncomment the `STEP 6` import and the `STEP 6` line in `getClient()`:

```kotlin
                preconfigured = ApproovService.getOkHttpClient()
```

**iOS:** in `ContentView.swift`, uncomment the three `STEP 6` lines:

```swift
        let delegate = IOSHttpClient.companion.getDelegate()
        let session = ApproovNSURLSession(configuration: .default, delegate: delegate, delegateQueue: OperationQueue.current)
        IOSHttpClient.companion.setSession(pNSURLSession: session!)
```

<details>
<summary>What these lines do</summary>

On Android, Ktor's OkHttp engine now sends requests through the `OkHttpClient` from the package. On iOS, the app gives the shared code an `ApproovNSURLSession`, and Ktor's Darwin engine sends requests through it. `IOSHttpClient` in `shared/src/iosMain` takes the session.

For each request to a domain you added in step 3, the package:

* fetches an Approov token and sends it in the `Approov-Token` header
* checks that the connection goes to the real API, using Approov's [Managed Trust Roots](https://docs.approov.io/security-configuration/dynamic-pinning/#managed-trust-roots), so a proxy can't read or change the request

**Say hello** uses the same client. `/hello` does not check the token.
</details>

## Prove it's your app

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/part-token-dark.svg">
  <img alt="The app proves to the Approov cloud that it is genuine and gets a token. Its request carries the API key, the Approov token and a signature, and the Shapes API checks all three." src="readme-images/part-token-light.svg">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-7-dark.svg">
  <img alt="Step 7 of 9, prove it's your app. Changes: ApplicationApi.kt, run the app." src="readme-images/step-7-light.svg">
</picture>

### Check the Approov token

In `shared/src/commonMain/kotlin/io/approov/shapes/ApplicationApi.kt`, change `v1` to `v3` in `SHAPES_URL`:

```kotlin
    private val SHAPES_URL = "https://shapes.approov.io/v3/shapes/"
```

Run the app and tap **Get shape**. You should see:

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/meter-v3-dark.svg">
  <img alt="Protection meter with API key and Approov on, Signature off" src="readme-images/meter-v3-light.svg">
</picture>

**A copied key is no longer enough.** The v3 endpoint also needs a valid Approov token, and only your app, on a device that passed Approov's checks, gets one. No shape? See [If you don't get a shape](#if-you-dont-get-a-shape).

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-8-dark.svg">
  <img alt="Step 8 of 9, prove it's your app. Changes: MainActivity.kt, ContentView.swift, terminal, ApplicationApi.kt." src="readme-images/step-8-light.svg">
</picture>

### Sign each request

1. Uncomment the `STEP 8` lines: in `MainActivity.kt` the import and the `setServiceMutator` lines, and in `ContentView.swift` the `setServiceMutator` lines.
2. Put each app install's public key in its token, so the API can check signatures:

    ```sh
    approov policy -setInstallPubKey on
    ```

3. In `ApplicationApi.kt`, change `v3` to `v5` in `SHAPES_URL`.

Run the app and tap **Get shape**. You should see:

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/meter-v5-dark.svg">
  <img alt="Protection meter with API key, Approov and Signature all on" src="readme-images/meter-v5-light.svg">
</picture>

<details>
<summary>Why sign requests</summary>

A token proves the app is genuine, but someone who captures a token could attach it to a different request until it expires. A signature covers the request itself, and is made with a key that never leaves this app install: it is held in the Android Keystore or the iOS Secure Enclave. The package adds `Signature` and `Signature-Input` headers to each request that carries a token.

The `STEP 8` lines must come after `initialize`, because `initialize` resets the configuration. If message signing is off for your account, you still get a shape, and the meter says the requests are not signed. More in message signing for [OkHttp](https://github.com/approov/approov-service-okhttp/blob/main/ADVANCED.md#message-signing) and [NSURLSession](https://github.com/approov/approov-service-nsurlsession/blob/main/ADVANCED.md#message-signing).
</details>

## Runtime Secrets

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/part-secret-dark.svg">
  <img alt="Your code sends a placeholder. The Approov package swaps in the real key, which the Approov cloud delivers at runtime as a secure string only to a genuine app, and the Shapes API gets the real key." src="readme-images/part-secret-light.svg">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="readme-images/step-9-dark.svg">
  <img alt="Step 9 of 9, Runtime Secrets. Changes: ApplicationApi.kt, terminal, MainActivity.kt, ContentView.swift." src="readme-images/step-9-light.svg">
</picture>

### Deliver the API key at runtime

Use this when you can't change the API, for example when a third party runs it. With Approov Runtime Secrets, the key no longer ships in your app. Approov stores it as a **secure string** and delivers it at runtime, only to your genuine app.

1. In `ApplicationApi.kt`, change `v5` back to `v1` in `SHAPES_URL`, and replace the API key with a placeholder:

    ```kotlin
        private val SHAPES_API_KEY = "shapes_api_key_placeholder"
    ```

2. Store the real key in Approov as a secure string:

    ```sh
    approov secstrings -addKey shapes_api_key_placeholder -predefinedValue yXClypapWNHIifHUWmBIyPFAm
    ```

3. Uncomment the `STEP 9` line in `MainActivity.kt` and in `ContentView.swift`.

Run the app and tap **Get shape**. You get a shape, **but the key is no longer in the app.** The app sends the placeholder, and the package swaps in the secure string just before the request leaves, only on a device that passed Approov's checks.

<details>
<summary>More about secure strings</summary>

The `STEP 9` line tells the package that the `Api-Key` header holds the name of a [secure string](https://docs.approov.io/backend-integration/secure-strings/). You can use both approaches in one app: tokens for the APIs you run, secure strings for the ones you don't.
</details>

## If you don't get a shape

The card under the shape says what went wrong. Tap the copy button to copy the request ID for support.

<img src="readme-images/shapes-token-missing.png" width="240" alt="The Shapes app on Android showing a token_missing rejection with a hint">

| The card shows | Check |
|---|---|
| `token_missing` | Step 6 is done for the app you run, and `approov api -list` shows `shapes.approov.io` (step 3). On iOS, also check the config string in step 4. |
| `token_signature_invalid` | The device failed Approov's checks. Check the dev key in step 5, and that you run a debug build. |
| `api_key_invalid` | In step 9, check the `secstrings` command and the `STEP 9` line. |
| Not sent, with an ARC | Approov stopped the request. Send the ARC to support, or [decode it](https://docs.approov.io/app-integration/frontend/attestation/#decoding-an-attestation-response-code). |
| Not sent, pinning check | A proxy such as Charles or mitmproxy is intercepting traffic. Turn it off. |

If the Android app stops as soon as it starts, the config string in step 4 is not complete: `initialize` throws when it rejects it. On iOS, `initialize` leaves Approov off instead, so the request goes out without a token. Copy the config string again.

<details>
<summary>Still stuck</summary>

* See why a device failed: turn on the package's debug log, then look for the token line and its `arc` value.
    * Android: run this, then look in logcat under the `ApproovTokenInterceptor` tag. More in [diagnostics](https://github.com/approov/approov-service-okhttp/blob/main/ADVANCED.md#diagnostics).

        ```sh
        adb shell setprop log.tag.ApproovService DEBUG
        ```

    * iOS: add this line after the `STEP 4` line in `ContentView.swift`, then search the Xcode console for `ApproovService`. More in [diagnostics](https://github.com/approov/approov-service-nsurlsession/blob/main/ADVANCED.md#diagnostics).

        ```swift
                ApproovService.setLoggingLevel(.debug)
        ```

* See your account's results with `approov metrics`. They show up within a minute.
* If your device fails your security policy, for example because it is rooted, force the device that fetched a token most recently to pass:

    ```sh
    approov forcepass -addDevice latest
    ```
</details>

## Next: your own app

The Shapes API did the server side for you. For your own app:

1. Add Approov with the package READMEs: [OkHttp](https://github.com/approov/approov-service-okhttp) for Android and [NSURLSession](https://github.com/approov/approov-service-nsurlsession) for iOS. Connect them to Ktor as this app does (see below).
2. [Check Approov tokens on your backend](https://docs.approov.io/getting-started/integrate-backend/). Until your backend checks them, your API is not protected.
3. [Register your release signing certificates](https://docs.approov.io/getting-started/add-app-signing-certificates/).
4. [Go live](https://docs.approov.io/getting-started/go-live/): monitor first, then reject requests without a valid token.

<details>
<summary>Connect the packages to Ktor</summary>

Your shared code keeps its requests. It gets its `HttpClient` from each platform:

```kotlin
// shared/src/commonMain
interface CustomHttpClient {
    fun getClient(): HttpClient
}
internal expect val ApplicationHttpClient: CustomHttpClient

val client = ApplicationHttpClient.getClient()
```

* **Android:** in `shared/src/androidMain`, build the client with the OkHttp engine and `preconfigured = ApproovService.getOkHttpClient()`. Add `io.ktor:ktor-client-okhttp` and `io.approov:service.okhttp` to the `androidMain` dependencies. Copy [CustomHttpClient.kt](shapes-app/shared/src/androidMain/kotlin/io/approov/shapes/CustomHttpClient.kt) from this app.
* **iOS:** in `shared/src/iosMain`, build the client with the Darwin engine and `usePreconfiguredSession(session, delegate)`. Copy [CustomHttpClient.kt](shapes-app/shared/src/iosMain/kotlin/io/approov/shapes/CustomHttpClient.kt) from this app. The Approov package is added to the iOS app, not to the shared module, so your Swift code creates the `ApproovNSURLSession` with the delegate from `IOSHttpClient` and hands it over, as the `STEP 6` lines in [ContentView.swift](shapes-app/iosApp/iosApp/ContentView.swift) do. Do this before the shared code sends its first request.
</details>
