# Keep demo engine banner and model classes
-keep class ts.fortytwo.engine.** { *; }
-keep class ts.fortytwo.data.db.** { *; }

# Tink (used by security-crypto) references optional annotation classes
-dontwarn com.google.crypto.tink.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn com.google.protobuf.**
-dontwarn org.conscrypt.**
-dontwarn com.google.android.gms.**
