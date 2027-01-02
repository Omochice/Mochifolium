# smbj can log in through Kerberos, and its event bus can filter by expressions.
# Android has neither set of classes, and the app uses neither feature.
-dontwarn javax.el.**
-dontwarn org.ietf.jgss.**

# dcerpc reports a malformed reply with an exception that Android does not have.
-dontwarn java.rmi.UnmarshalException

# The event bus of smbj finds its handlers by annotation and creates their callers by reflection.
-keep class net.engio.mbassy.** { *; }
-keepattributes *Annotation*
-keepclassmembers class * {
    @net.engio.mbassy.listener.Handler <methods>;
}

# Commons Compress, as copied by Readium, creates the fields of a ZIP file by reflection.
-keepclassmembers class org.readium.r2.shared.util.zip.compress.archivers.zip.Zip64ExtendedInformationExtraField {
    public <init>();
}
