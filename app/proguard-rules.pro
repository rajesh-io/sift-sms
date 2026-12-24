# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Hilt
-keepattributes *Annotation*, EnclosingMethod, Signature
-dontwarn dagger.hilt.**

# Preserve stack traces for crash diagnostics (local only)
-keepattributes SourceFile,LineNumberTable
