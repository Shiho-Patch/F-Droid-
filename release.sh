#!/bin/bash

# Check if Java 21 is available on PATH
if ! command -v java &> /dev/null; then
    echo "Error: java not found on PATH"
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | head -n 1 | awk -F '"' '{print $2}' | cut -d'.' -f1)
if [ "$JAVA_VERSION" != "21" ]; then
    echo "Error: Java 21 required, but found version $JAVA_VERSION"
    exit 1
fi

java -version

./gradlew --no-configuration-cache clean assembleRelease -Drelease_store_file=/home/peter/fdroid-buildstatus.jks -Drelease_store_password="$1" -Drelease_key_alias='key0' -Drelease_key_password="$1"
