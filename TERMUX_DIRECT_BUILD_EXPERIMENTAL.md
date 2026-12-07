# Building directly inside Termux (experimental, may not work)

Recommended: use the GitHub Actions way (the cloud builds the APK). This file is only for trying it on the phone itself.

Problems you will meet:
1. Gradle + Kotlin + Compose need about 4-6 GB free RAM. Many phones kill Termux while building.
2. Google's Android build tools (aapt2, aapt, zipalign) are made for PC processors (x86). On a phone (ARM) they do not run.
   You need ARM-built copies from the community (search GitHub for "android-sdk-tools aarch64 termux"). I could not verify any download link,
   so I cannot give you one I trust.
3. A first build can take 30 to 90 minutes.

If you still want to try:
    pkg update -y && pkg upgrade -y
    pkg install -y openjdk-17 gradle git wget unzip python
    mkdir -p ~/android-sdk/cmdline-tools && cd ~/android-sdk/cmdline-tools
    wget https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
    unzip commandlinetools-linux-11076708_latest.zip && mv cmdline-tools latest
    export ANDROID_HOME=$HOME/android-sdk
    yes | $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --licenses
    $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager "platforms;android-34"
    cd ~/IndxffAndroid
    echo "sdk.dir=$HOME/android-sdk" > local.properties
    echo "android.aapt2FromMavenOverride=/path/to/your/ARM/aapt2" >> gradle.properties
    python scripts/make_icons.py        # needs: pip install pillow
    gradle :app-user:assembleDebug --no-daemon -Dorg.gradle.jvmargs=-Xmx2g
The APK appears in app-user/build/outputs/apk/debug/.
