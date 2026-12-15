# PDFBox-Android optional JPEG2000 plugin (PDF rendering uses native PDFium)
-dontwarn com.gemalto.jp2.JP2Decoder
-dontwarn com.gemalto.jp2.JP2Encoder

# Keep PDFium JNI bridge classes & native-invoked callbacks intact
-keep class io.legere.pdfiumandroid.** { *; }

# Keep standard PDFBox password encryption handlers without pulling unused PublicKey/BouncyCastle classes
-keep class com.tom_roush.pdfbox.pdmodel.encryption.SecurityHandler { *; }
-keep class com.tom_roush.pdfbox.pdmodel.encryption.SecurityHandlerFactory { *; }
-keep class com.tom_roush.pdfbox.pdmodel.encryption.StandardSecurityHandler { *; }
-keep class com.tom_roush.pdfbox.pdmodel.encryption.ProtectionPolicy { *; }
-keep class com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy { *; }
-keep class com.tom_roush.pdfbox.pdmodel.encryption.StandardDecryptionMaterial { *; }
-keep class com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission { *; }
