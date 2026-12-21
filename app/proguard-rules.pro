# R8 runs on every release build (see buildTypes.release in app/build.gradle.kts). The app loads
# no class by name: no Class.forName, no reflective field or method lookup, no serialization
# framework. So there is nothing of ours to keep, and R8 is free to rename the whole app.
#
# What is left is the third-party code that is not entirely visible to R8's static analysis.

# OkHttp asks the running platform for a TLS provider and skips the ones that are absent. R8
# cannot prove they are absent, so it would otherwise stop the build on them.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# OkHttp reads this file by its own name at runtime.
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# org.json is the platform's own implementation, called directly: nothing to keep.
# kotlinx.coroutines is used directly too; its rules ship inside the artifact.
# Compose and Coil ship consumer rules, which R8 applies automatically.

# Line numbers stay, so a stack trace from his phone can be read against mapping.txt.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# The hidden page calls back into this bridge by name, so R8 must not rename its methods.
-keepclassmembers class com.youssef.nazla.data.YtPoToken$Bridge {
    @android.webkit.JavascriptInterface <methods>;
}

# NewPipeExtractor reaches into its own classes by name in places, and R8 cannot see all of
# them. Keeping the library is cheaper than a release build that extracts nothing.
-keep class org.schabi.newpipe.extractor.** { *; }
-dontwarn org.schabi.newpipe.extractor.**
-dontwarn org.mozilla.javascript.**
-dontwarn javax.annotation.**
-dontwarn org.jsoup.**
