# AdNet Android SDK

`adnet-core` is a banner-ad view for Android apps. It reads the public inventory from the `iplayAds/main/publicAds` Cloud Firestore collection.

## Requirements

- Android `minSdk` 24 or newer
- Firebase initialized in the host app using the Google services Gradle plugin and its own `google-services.json`
- Firestore rules that permit reads of `iplayAds/{workspaceId}/publicAds`

The SDK does not need Firebase Storage or Cloud Functions. Keep app-specific `google-services.json` files out of source control.

Apply the Google services plugin to the host application module and place its matching `google-services.json` in that module's directory. Firebase app initialization is then performed by the host app.

## Install from JitPack

Add JitPack to the host app's `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Add the SDK dependency:

```kotlin
dependencies {
    implementation("com.github.iplaysoftsa.adnet-core:adnet-core:1.0.0")
}
```

The first published release will use the Git tag `1.0.0`.

## Use a banner

Add the view to a layout:

```xml
<com.iplayads.adnet.core.AdNetBannerView
    android:id="@+id/adnetBanner"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
```

Load a placement:

```kotlin
findViewById<AdNetBannerView>(R.id.adnetBanner).loadAd("home_banner")
```

An optional `AdNetBannerView.AdListener` reports successful loads, no-fill or load errors, and clicks.

## Inventory requirements

Each eligible Firestore document must include:

- `appPackageName`: the host app's application ID
- `placementId`: the requested placement
- `format`: exactly `Banner`
- `imageUrl`: an HTTP or HTTPS image URL
- `clickUrl`: an HTTP or HTTPS destination URL

The SDK performs a single inventory read for each `loadAd` call and uses the first matching document. It does not auto-refresh or report impressions/clicks to a server.

## Build locally

```shell
./gradlew :adnet-core:assembleRelease
```
