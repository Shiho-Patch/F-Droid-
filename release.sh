#!/bin/bash

./gradlew --no-configuration-cache clean assembleRelease -Drelease_store_file=/home/peter/fdroid-buildstatus.jks -Drelease_store_password="$1" -Drelease_key_alias='key0' -Drelease_key_password="$1"
