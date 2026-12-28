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
    implementation("com.github.iplaysoftsa:adnet-core:1.1.0")
}
```

Release `1.1.0` is published from the Git tag `1.1.0`.

## Use a banner

Add the XML view to a layout. Set the placement ID copied from the developer dashboard; the view requests the banner automatically when inflated.

```xml
<FrameLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content">

    <iplayads.BANNER
        android:id="@+id/adnetBanner"
        android:layout_width="match_parent"
        android:layout_height="96dp"
        app:adnetPlacementId="ADP-ID-6576565-88766-67686"
        app:adnetCallToActionText="Install" />
</FrameLayout>
```

The view displays the ad image as a cropped background with a sponsored label and an `Install` call-to-action. Android does not render plain text between custom-view tags, so pass the slot ID and button text through XML attributes instead of writing placeholder text between the tags.

The programmatic API is also available:

```kotlin
findViewById<AdNetBannerView>(R.id.adnetBanner)
    .loadAd("ADP-ID-6576565-88766-67686")
```

Create banner slots in the developer dashboard after the app has been approved. Copy the slot's unique `ADP-ID-...` placement ID; IDs are tied to the approved app and cannot be changed after creation. An optional `AdNetBannerView.AdListener` reports successful loads, no-fill or load errors, and clicks.

## Inventory requirements

Each eligible Firestore document must include:

- `appPackageName`: the host app's application ID
- `placementId`: the requested placement
- `format`: exactly `Banner`
- `imageUrl`: an HTTP or HTTPS image URL
- `adText`: the banner headline
- `adDescription`: a short description displayed under the headline
- `clickUrl`: an HTTP or HTTPS destination URL

The SDK performs a single inventory read for each `loadAd` call and uses the first matching document. It reports request, impression, and click events to Firestore. Country is derived from the device locale and is not verified geolocation; client-reported analytics can be spoofed.

## Build locally

```shell
./gradlew :adnet-core:assembleRelease
```
