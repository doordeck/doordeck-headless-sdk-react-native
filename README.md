# @doordeck/headless-react-native-sdk

## Overview
The `@doordeck/headless-react-native-sdk` is a lightweight React Native SDK built on top of the Doordeck SDK. This SDK provides a minimal interface for authentication and lock management, focusing on user-facing operations. It enables React Native applications to authenticate users, manage authentication tokens, retrieve lock details, and unlock devices via Doordeck's platform.

## Requirements
- React Native 0.89 or newer.
- Android: `compileSdkVersion` 37 or newer, and the Kotlin Gradle plugin 2.4.10 or newer. The native Doordeck SDK is built with Kotlin 2.5, which the Kotlin 2.3 compiler bundled with React Native 0.89 cannot read, so name a newer plugin in your app's `android/build.gradle` (the example uses 2.5.0):

  ```groovy
  buildscript {
      dependencies {
          classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
      }
  }
  ```
- iOS: an Apple silicon Mac for simulator builds. The native Doordeck SDK no longer ships an x86_64 simulator slice, so exclude `x86_64` when building for the simulator (`EXCLUDED_ARCHS=x86_64`).

## Installation
To install the SDK, ensure you have React Native set up in your project, then add the necessary dependencies:

```sh
npm install @doordeck/headless-react-native-sdk
```

or using yarn:

```sh
yarn add @doordeck/headless-react-native-sdk
```

### iOS
After installing the package, install the pods:

```sh
cd ios && pod install
```

The native Doordeck SDK (`DoordeckSDK`, a dynamic xcframework) is pulled in automatically: `pod install` downloads it from `cdn.doordeck.com`, checks it against a pinned checksum, and CocoaPods links and embeds it into your app — no extra Podfile configuration or build phases are required. `pod install` therefore needs network access to `cdn.doordeck.com` the first time it runs.

The framework is stored inside this package's folder in `node_modules`, not in `Pods`. Run `pod install` again whenever `node_modules` is reinstalled, and if your CI caches `Pods`, either cache `node_modules/@doordeck/headless-react-native-sdk/Frameworks` alongside it or always run `pod install`. Otherwise the build fails because `DoordeckSDK.xcframework` is missing. The SDK works with the default static-library linkage as well as with `use_frameworks!` (both `:static` and `:dynamic`).

### API environment
The SDK talks to the Doordeck production API unless your app names another environment (`DEV`, `STAGING` or `PROD`) in its native configuration. An empty value counts as not set. An unknown value, or one that is not a string, is reported as an error that names the accepted values, rather than falling back to production.

On Android, add a `meta-data` entry to the `<application>` element of your app's `AndroidManifest.xml` (a `src/debug` manifest limits it to debug builds):

```xml
<meta-data
    android:name="com.doordeck.headless.sdk.API_ENVIRONMENT"
    android:value="STAGING" />
```

On iOS, add the `DoordeckApiEnvironment` key to your app's `Info.plist`:

```xml
<key>DoordeckApiEnvironment</key>
<string>STAGING</string>
```

The example app uses `STAGING` in debug builds and production in release builds.

## Usage

### Importing the SDK

Import every single method according to your usage

```javascript
import { login } from '@doordeck/headless-react-native-sdk';
// ...
import { logout } from '@doordeck/headless-react-native-sdk';
```

### Authentication Methods

#### `login(email: string, password: string): Promise<AssistedRegisterEphemeralKeyResponse>`
Logs the user in with their email and password.

> **Note:** If login is performed without verification within the same session, authentication will only persist in runtime memory and will be lost when the app restarts.

```javascript
import { login } from '@doordeck/headless-react-native-sdk';

login("user@example.com", "password123")
  .then(response => console.log("Login successful", response))
  .catch(error => console.error("Login failed", error));
```

#### `setAuthToken(authToken: string): Promise<AssistedRegisterEphemeralKeyResponse>`
Sets an authentication token manually.

> **Note:** Like login, authentication without verification will only persist in runtime memory and will be lost after the app restarts.

```javascript
import { setAuthToken } from '@doordeck/headless-react-native-sdk';

setAuthToken("your-auth-token")
  .then(response => console.log("Token set successfully", response))
  .catch(error => console.error("Error setting token", error));
```

#### `verify(code: string): Promise<void>`
Verifies an ephemeral key registration with a verification code. Upon successful verification, the user ID and authentication context are saved in persistent storage.

```javascript
import { verify } from '@doordeck/headless-react-native-sdk';

verify("123456")
  .then(() => console.log("Verification successful"))
  .catch(error => console.error("Verification failed", error));
```

#### `logout(): Promise<void>`
Logs out the current user and clears the stored authentication context, including removing the persistent user ID.

```javascript
import { logout } from '@doordeck/headless-react-native-sdk';

logout()
  .then(() => console.log("Logged out"))
  .catch(error => console.error("Logout failed", error));
```

### Device and Tile Operations

#### `getLocksBelongingToTile(tileId: string): Promise<TileLocksResponse>`
Retrieves a list of locks associated with a specific tile.

```javascript
import { getLocksBelongingToTile } from '@doordeck/headless-react-native-sdk';

getLocksBelongingToTile("tile-uuid")
  .then(response => console.log("Locks: ", response))
  .catch(error => console.error("Failed to get locks", error));
```

#### `unlockDevice(lockId: string): Promise<void>`
Unlocks a device given its lock ID.

```javascript
import { unlockDevice } from '@doordeck/headless-react-native-sdk';

unlockDevice("lock-uuid")
  .then(() => console.log("Device unlocked"))
  .catch(error => console.error("Unlock failed", error));
```

## Error Handling
Each method returns a `Promise`. If an error occurs, the `catch` block will handle the failure, returning an error object containing an error code and message.

## License
This SDK follows the Doordeck licensing agreement. Ensure compliance with Doordeck's API usage policies before integrating this SDK into your project.

## Support
For additional support, refer to the [Doordeck Developer Documentation](https://developer.doordeck.com/docs/#introduction).

