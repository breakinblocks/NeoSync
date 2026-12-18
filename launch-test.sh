#!/bin/bash
V="D:/game/mc/.minecraft/versions/26.3-NeoForge_26.3.0.99"
MC="D:/game/mc/.minecraft"
NAT="$V/26.3-NeoForge_26.3.0.99-natives"
JAVA="D:/Program Files/Java/jdk-25.0.5.0.3/bin/java.exe"
CP=$(cat D:/NeoSync/classpath.txt)
cd "$V" || exit 1
"$JAVA" \
  -XX:HeapDumpPath=MojangTricksIntelDriversForPerformance_javaw.exe_minecraft.exe.heapdump \
  -XX:StackShadowPages=32 \
  --enable-native-access=ALL-UNNAMED \
  --add-exports java.base/jdk.internal.misc=ALL-UNNAMED \
  "-Djava.library.path=$NAT/java" \
  "-Djna.tmpdir=$NAT/jna" \
  "-Dorg.lwjgl.system.SharedLibraryExtractPath=$NAT/lwjgl" \
  "-Dio.netty.native.workdir=$NAT/netty" \
  -Dminecraft.launcher.brand=workbuddy-test \
  -Dminecraft.launcher.version=1.0 \
  -cp "$CP" \
  -Djava.net.preferIPv6Addresses=system \
  "-DlibraryDirectory=$MC/libraries" \
  --add-opens java.base/java.lang.invoke=ALL-UNNAMED \
  --add-exports jdk.naming.dns/com.sun.jndi.dns=java.naming \
  net.neoforged.fml.startup.Client \
  --username TestPlayer \
  --version 26.3-NeoForge_26.3.0.99 \
  --gameDir "$V" \
  --assetsDir "$MC/assets" \
  --assetIndex 34 \
  --uuid 00000000-0000-0000-0000-000000000001 \
  --accessToken 0 \
  --versionType release \
  --fml.neoForgeVersion 26.3.0.90 \
  --fml.mcVersion 26.3 \
  --fml.neoFormVersion 1
