# BLR Spotter release (R8) rules. Most libraries ship their own consumer rules; these cover the rest.

# osmdroid is a map library with some reflective and optional code paths.
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Keep line numbers so a crash reported in Play is readable once the mapping file is uploaded.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
