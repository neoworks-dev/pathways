# Keep rules for release builds. Add library-specific rules next to a comment
# saying which library needs them.

# ---------------------------------------------------------------------------
# GraphHopper (core:routing)
# ---------------------------------------------------------------------------

# A routing graph stores its "encoded values" (per-road attributes such as car_access) as JSON that
# names the implementing class ("className": "com.graphhopper.routing.ev.RoadClass...") and the
# fields of the instance. Jackson recreates them by class name and field name when a graph is
# opened, so neither may be renamed or removed.
-keep class com.graphhopper.routing.ev.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# GraphHopper reads resource files next to its own classes with Class.getResource("x.txt"): the
# translation tables beside TranslationMap and the landmark region file beside LandmarkStorage
# (it fails to start or to open a graph without them), and version info beside GraphHopper.
# Resource paths are relative to the class's package, so these classes must keep their package
# and name. (Code that is not used is still removed.)
-keepnames class com.graphhopper.GraphHopper
-keepnames class com.graphhopper.util.TranslationMap
-keepnames class com.graphhopper.routing.lm.LandmarkStorage

# Jackson (used by GraphHopper to read the above) finds its serializers and optional modules by name.
-keepnames class com.fasterxml.jackson.** { *; }
-keep class com.fasterxml.jackson.databind.ObjectMapper { public <methods>; protected <methods>; }
-keepclassmembers enum com.fasterxml.jackson.** { *; }

# GraphHopper pulls in code for importing OSM data and reading elevation tiles that the app never
# runs (graphs are built offline by tools/region-builder). These JDK desktop/compiler classes do not
# exist on Android; nothing reachable from the app uses them.
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.lang.model.**
-dontwarn javax.xml.stream.**
-dontwarn org.apache.xmlgraphics.**
-dontwarn java.beans.**
-dontwarn org.w3c.dom.bootstrap.**
