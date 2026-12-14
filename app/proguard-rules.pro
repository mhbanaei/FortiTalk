# Keep demo engine banner and model classes
-keep class ts.fortitalk.engine.** { *; }
-keep class ts.fortitalk.data.db.** { *; }

# Tink (used by security-crypto) references optional annotation classes
-dontwarn com.google.crypto.tink.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn com.google.protobuf.**
-dontwarn org.conscrypt.**
-dontwarn com.google.android.gms.**
# ts3j + dnsjava (sun.net.spi is desktop-JDK only; Android ignores it)
-dontwarn sun.net.spi.nameservice.**
-dontwarn org.xbill.**
-keep class org.xbill.** { *; }
-keep class com.github.manevolent.ts3j.** { *; }
-dontwarn com.github.manevolent.ts3j.**
-dontwarn org.bouncycastle.**
-dontwarn org.ini4j.**
-dontwarn org.apache.commons.lang.**
