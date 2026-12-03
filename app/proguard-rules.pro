# Keep libsu shell internals and JNI/reflection entry points
-keep class com.topjohnwu.superuser.** { *; }
-dontwarn com.topjohnwu.superuser.**

# Keep Android service/tile entry points
-keep class com.blackrose.iqoobypass.BypassApp { *; }
-keep class com.blackrose.iqoobypass.service.** { *; }
