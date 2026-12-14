# Keep OpenCV native JNI methods
-keep class org.opencv.** { *; }
-dontwarn org.opencv.**

# Keep Room entities & DAOs
-keep class com.patchgraph.data.db.** { *; }
