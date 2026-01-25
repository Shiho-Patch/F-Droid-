#!/bin/bash

export JAVA_HOME=/home/peter/.jdks/corretto-17.0.17
export PATH=$JAVA_HOME/bin:$PATH

./gradlew --no-configuration-cache clean assembleRelease -Drelease_store_file=/home/peter/fdroid-buildstatus.jks -Drelease_store_password="$1" -Drelease_key_alias='key0' -Drelease_key_password="$1"
