# R8 keep rules for release (Section 13). Most libraries ship consumer rules;
# these cover the reflection/serialization seams that R8 can't infer.

# --- Keep line numbers for readable crash reports (mapping file is uploaded) ---
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# --- kotlinx.serialization (type-safe nav routes + any @Serializable) ---
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$Companion Companion;
}
-keepclassmembers class <2> {
    kotlinx.serialization.KSerializer serializer(...);
}
# Our @Serializable navigation routes.
-keep,includedescriptorclasses class com.shivavashi.prana.**$$serializer { *; }

# --- Koin: keep DI entry points (defensive) ---
-keep class org.koin.** { *; }
-keepnames class com.shivavashi.prana.** { *; }

# --- SQLDelight generated database ---
-keep class com.shivavashi.prana.database.** { *; }

# --- kotlinx-datetime / coroutines ship their own rules; nothing extra needed.
