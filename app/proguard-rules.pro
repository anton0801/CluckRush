# kotlinx.serialization ships its own consumer rules; keep the saved-game models readable by name.
-keep,includedescriptorclasses class com.cold.viper.hazel.xanth.game.**$$serializer { *; }
-keepclassmembers class com.cold.viper.hazel.xanth.game.** {
    *** Companion;
}
