#!/bin/bash
# Clean standalone instance: only NeoForge + NeoSync, no other mods.
CLEAN="D:/NeoSync/clean-run"
MC="D:/game/mc/.minecraft"
V="$CLEAN/versions/26.3-NeoForge_26.3.0.99"
NAT="$V/26.3-NeoForge_26.3.0.99-natives"
JAVA="D:/Program Files/Java/jdk-25.0.5.0.3/bin/java.exe"
CP=$(cat D:/NeoSync/classpath.txt)
cd "$CLEAN" || exit 1
"$JAVA" \
  -XX:HeapDumpPath=heapdump.bin \
  -XX:StackShadowPages=32 \
  --enable-native-access=ALL-UNNAMED \
  --add-exports java.base/jdk.internal.misc=ALL-UNNAMED \
  "-Djava.library.path=$NAT/java" \
  "-Djna.tmpdir=$NAT/jna" \
  "-Dorg.lwjgl.system.SharedLibraryExtractPath=$NAT/lwjgl" \
  "-Dio.netty.native.workdir=$NAT/netty" \
  -Dminecraft.launcher.brand=workbuddy-clean-test \
  -Dminecraft.launcher.version=1.0 \
  -cp "$CP" \
  -Djava.net.preferIPv6Addresses=system \
  "-DlibraryDirectory=$MC/libraries" \
  --add-opens java.base/java.lang.invoke=ALL-UNNAMED \
  --add-exports jdk.naming.dns/com.sun.jndi.dns=java.naming \
  net.neoforged.fml.startup.Client \
  --username CleanTest \
  --version 26.3-NeoForge_26.3.0.99 \
  --gameDir "$CLEAN" \
  --assetsDir "$MC/assets" \
  --assetIndex 34 \
  --uuid 00000000-0000-0000-0000-000000000002 \
  --accessToken 0 \
  --quickPlaySingleplayer "新的世界" \
  --versionType release \
  --fml.neoForgeVersion 26.3.0.90 \
  --fml.mcVersion 26.3 \
  --fml.neoFormVersion 1
