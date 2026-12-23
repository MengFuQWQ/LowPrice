# Keep enum names: price source and platform keys are persisted as strings.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Room entities are accessed through generated code.
-keep class com.lowprice.app.data.** { *; }
