# Room & Entities protection for R8 Release Minification
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep class com.suzhang.app.data.local.** { *; }
-dontwarn androidx.room.paging.**
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
