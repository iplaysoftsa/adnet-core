# Consumer rules for the AdNet SDK.
-keep public class iplayads.BANNER {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
-keep public class com.iplayads.adnet.core.AdNetInterstitialView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public void loadAd(java.lang.String);
    public void close();
}
-keep public class com.iplayads.adnet.core.AdNetBannerView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
-keep class com.iplayads.adnet.core.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
