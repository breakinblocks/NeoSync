#!/bin/bash
SRV="D:/NeoSync/server-test"
MC="D:/game/mc/.minecraft"
V="$MC/versions/26.3-NeoForge_26.3.0.99"
NAT="$V/26.3-NeoForge_26.3.0.99-natives"
JAVA="D:/Program Files/Java/jdk-25.0.5.0.3/bin/java.exe"
CP=$(cat D:/NeoSync/classpath.txt)
cd "$SRV" || exit 1
"$JAVA" -XX:StackShadowPages=32 --enable-native-access=ALL-UNNAMED \
  --add-exports java.base/jdk.internal.misc=ALL-UNNAMED \
  "-Djava.library.path=$NAT/java" "-Djna.tmpdir=$NAT/jna" \
  "-Dorg.lwjgl.system.SharedLibraryExtractPath=$NAT/lwjgl" \
  "-Dio.netty.native.workdir=$NAT/netty" \
  -Dminecraft.launcher.brand=workbuddy-server -Dminecraft.launcher.version=1.0 \
  -cp "$CP" -Djava.net.preferIPv6Addresses=system "-DlibraryDirectory=$MC/libraries" \
  --add-opens java.base/java.lang.invoke=ALL-UNNAMED \
  --add-exports jdk.naming.dns/com.sun.jndi.dns=java.naming \
  net.neoforged.fml.startup.Server \
  --fml.neoForgeVersion 26.3.0.90 --fml.mcVersion 26.3 --fml.neoFormVersion 1 \
  nogui
