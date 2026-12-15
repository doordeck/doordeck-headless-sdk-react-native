# Applied to every app that minifies its release build with R8. The Doordeck SDK
# AAR ships no consumer rules of its own.

# The SDK registers BouncyCastle's security provider by class name, which R8
# cannot follow, so it strips the provider classes. The SDK then fails at start
# with "BKS not found" (or "No System TLS") and every call fails.
-keep class org.bouncycastle.jcajce.provider.** { *; }
-keep class org.bouncycastle.jce.provider.** { *; }

# Tink, which the SDK uses, refers to Error Prone annotations that are not on
# every app's classpath; without this R8 can stop on the missing classes.
-dontwarn com.google.errorprone.annotations.**
