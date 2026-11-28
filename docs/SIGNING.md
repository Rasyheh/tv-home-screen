# Release signing

Cozy Home is signed with its **own** keystore, kept **outside the repo**.
Android only lets an app update in place if the new APK has the same signature, so losing this key means uninstalling and starting over (layout and settings lost). Back it up.

## 1. Create the keystore (once, Rasheed runs this and types the passwords)

```powershell
New-Item -ItemType Directory -Force D:\Keys\cozyhome
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -storetype PKCS12 -keystore D:\Keys\cozyhome\cozyhome-release.jks -alias cozyhome -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=Cozy Home"
```

PKCS12 uses one password for both the store and the key: use the same password when asked.

## 2. Tell Gradle where it is (outside the repo)

Add to `%USERPROFILE%\.gradle\gradle.properties` (create it if missing). Double the backslashes:

```properties
cozy.keystore.path=D:\\Keys\\cozyhome\\cozyhome-release.jks
cozy.keystore.password=<your password>
cozy.key.alias=cozyhome
cozy.key.password=<same password>
```

Without these lines `.\gradlew.bat assembleRelease` still works but produces `app-release-unsigned.apk`.

## 3. Back it up

- Copy `cozyhome-release.jks` to a second place (USB stick and/or OneDrive).
- Save the password in your password manager.
- Never commit it: `.gitignore` blocks `*.jks`, `*.keystore` and `keystore.properties`.

## Check

```powershell
.\gradlew.bat assembleRelease
& "D:\ToolsSDKs\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --print-certs app\build\outputs\apk\release\app-release.apk
```
