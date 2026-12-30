-keepclassmembers @kotlinx.serialization.Serializable class ** { *; }

# El esquema a partir de clases y los webhooks del SDK no se usan aquí
-dontwarn com.github.victools.**
-dontwarn com.standardwebhooks.**
-dontwarn io.opentelemetry.**
-dontwarn io.swagger.**
-dontwarn java.lang.management.**
-dontwarn org.slf4j.**
