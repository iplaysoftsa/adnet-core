# AdNet Android SDK

`adnet-core` is a banner-ad view for Android apps. It reads the public inventory from the `iplayAds/main/publicAds` Cloud Firestore collection.

## Requirements

- Android `minSdk` 24 or newer
- Firestore rules that permit reads of `iplayAds/{workspaceId}/publicAds`

The SDK connects to the iPlay Ads Firebase project through its own named Firebase app, independently of the host app's default Firebase configuration. The host app can keep its own Firebase project and does not need to add a `google-services.json` just for iPlay Ads. The SDK does not use Firebase Storage or Cloud Functions.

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
    implementation("com.github.iplaysoftsa:adnet-core:1.2.18")
}
```

The library version is `1.2.18`; publish it using the matching Git tag.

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
        android:layout_margin="10dp"
        android:background="@android:color/transparent"
        app:adnetPlacementId="ADP-ID-1020051-16091-91519"
        app:adnetCallToActionText="Install" />
</FrameLayout>
```

The banner has a transparent default background, 12dp rounded corners, staggered headline, description, and button entrance animations. Image ads gently zoom in and out while displayed and rotate every eight seconds when multiple ads are available; videos play muted and advance after playback completes (or reaches the playback limit). It displays an image or video behind a sponsored label and an `Install` call-to-action. Video is detected from the existing `imageUrl` when its path ends in `.mp4`; use a publicly accessible MP4 encoded with H.264. Android does not render plain text between custom-view tags, so pass the slot ID and button text through XML attributes instead of writing placeholder text between the tags.

The SDK remains compatible with Android API 24 and newer. Image requests are resized to the banner bounds, and low-RAM devices use smaller video track/buffer targets and skip the continuous image zoom effect. For the widest device support and smooth playback, provide reasonably sized H.264 videos (up to 720p; 360p is preferable for low-RAM devices).

The programmatic API is also available:

```kotlin
findViewById<AdNetBannerView>(R.id.adnetBanner)
    .loadAd("ADP-ID-1020051-16091-91519")
```

Create banner slots in the developer dashboard after the app has been approved. Copy the slot's unique `ADP-ID-...` placement ID; IDs are tied to the approved app and cannot be changed after creation. An optional `AdNetBannerView.AdListener` reports successful loads, no-fill or load errors, and clicks.

## Inventory requirements

Each eligible Firestore document must include:

- `appPackageName`: the host app's application ID
- `placementId`: the requested placement
- `format`: exactly `Banner`
- `imageUrl`: an HTTP or HTTPS image URL or an MP4 video URL encoded with H.264
- `adText`: the banner headline
- `adDescription`: a short description displayed under the headline
- `clickUrl`: an HTTP or HTTPS destination URL

The SDK performs a single inventory read for each `loadAd` call, shuffles matching ads, and rotates through them without repeating an ad consecutively. It reports request, impression, and click events to Firestore. Country is derived from the device locale and is not verified geolocation; client-reported analytics can be spoofed.

## Build locally

```shell
./gradlew :adnet-core:assembleRelease
```
