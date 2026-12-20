#!/bin/sh
set -e
./gradlew build
cp build/libs/lowendboost-1.0.0.jar ./lowendboost-1.0.0.jar
echo "XONG! Bo lowendboost-1.0.0.jar vao thu muc mods cua Minecraft."
