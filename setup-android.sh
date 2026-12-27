set -e
npx cap add android
J=android/app/src/main/java/com/esoccer/game
rm "$J/MainActivity.java"
cp native/*.kt "$J/"
sed -i "s/dependencies {/dependencies {\n        classpath 'org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.21'/" android/build.gradle
sed -i "s/apply plugin: 'com.android.application'/apply plugin: 'com.android.application'\napply plugin: 'org.jetbrains.kotlin.android'/" android/app/build.gradle
printf '\nandroid { kotlinOptions { jvmTarget = "21" } }\n' >> android/app/build.gradle
M=android/app/src/main/AndroidManifest.xml
sed -i 's/<activity/<activity android:screenOrientation="sensorLandscape"/' $M
for p in ACCESS_WIFI_STATE ACCESS_NETWORK_STATE CHANGE_WIFI_MULTICAST_STATE; do
  sed -i "s#</manifest>#<uses-permission android:name=\"android.permission.$p\"/>\n</manifest>#" $M
done
