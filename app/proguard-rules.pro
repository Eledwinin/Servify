# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preservar información de líneas para diagnósticos/crash logs legibles
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Atributos requeridos por Retrofit, Gson y genéricos/anotaciones en runtime
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# =========================================================
# 1. Modelos DTO de Servify (Gson / Retrofit)
# Preserva nombres de campos y constructores (incluyendo DTOs sin @SerializedName)
# =========================================================
-keep class com.example.servify.data.model.** { *; }
-keep class com.example.servify.data.api.FotoPortafolioResponse { *; }
-keep class com.example.servify.data.api.SubirFotoResponse { *; }
-keep class com.example.servify.data.api.SuscripcionRequest { *; }
-keep class com.example.servify.data.api.SuscripcionResponse { *; }
-keep class com.example.servify.data.api.AgendaItemResponse { *; }
-keep class com.example.servify.data.api.CrearReporteRequest { *; }
-keep class com.example.servify.data.api.ResponderReporteRequest { *; }
-keep class com.example.servify.data.api.MensajeReporteItem { *; }
-keep class com.example.servify.data.api.ReporteSoporteItem { *; }

# =========================================================
# 2. Socket.IO / Engine.IO (eventos en tiempo real y chat)
# =========================================================
-keep class io.socket.** { *; }
-dontwarn io.socket.**

# =========================================================
# 3. Agora RTC SDK (llamadas / videollamadas JNI)
# =========================================================
-keep class io.agora.** { *; }
-dontwarn io.agora.**

# =========================================================
# 4. OkHttp / Retrofit (advertencias opcionales de plataforma JVM)
# =========================================================
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**