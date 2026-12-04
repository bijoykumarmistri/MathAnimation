# Keep Math animation serializable models and reflection dependencies
-keep class com.bkm.mathanimation.model.** { *; }
-keepclassmembers class com.bkm.mathanimation.model.** { *; }

# JLatexMath rules
-keep class ru.noties.jlatexmath.** { *; }
-dontwarn ru.noties.jlatexmath.**

# Exp4j rules
-keep class net.objecthunter.exp4j.** { *; }
-dontwarn net.objecthunter.exp4j.**
