package com.doordeck.headlessreactnativesdk

import com.doordeck.multiplatform.sdk.KDoordeckFactory
import com.doordeck.multiplatform.sdk.config.SdkConfig
import com.doordeck.multiplatform.sdk.model.data.ApiEnvironment
import com.facebook.react.BaseReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfo
import com.facebook.react.module.model.ReactModuleInfoProvider
import java.util.HashMap

class HeadlessReactNativeSdkPackage : BaseReactPackage() {
  override fun getModule(name: String, reactContext: ReactApplicationContext): NativeModule? {
    return if (name == HeadlessReactNativeSdkModule.NAME) {
      // The Android application context is supplied automatically by the SDK's
      // bundled DoordeckContextProvider (a ContentProvider auto-registered in the
      // AAR manifest), so the bridge no longer sets it explicitly. initialize() is
      // now a suspend fun; use the blocking CompletableFuture variant here.
      //
      // SDK 2.x no longer falls back to production when no API environment is
      // set: build() throws "API environment is required". Name it explicitly.
      val sdkConfig = SdkConfig.Builder()
        .setApiEnvironment(ApiEnvironment.PROD)
        .build()
      HeadlessReactNativeSdkModule(
        reactContext = reactContext,
        doordeckSdk = KDoordeckFactory.initializeAsync(sdkConfig).get()
      )
    } else {
      null
    }
  }

  override fun getReactModuleInfoProvider(): ReactModuleInfoProvider {
    return ReactModuleInfoProvider {
      val moduleInfos: MutableMap<String, ReactModuleInfo> = HashMap()
      moduleInfos[HeadlessReactNativeSdkModule.NAME] = ReactModuleInfo(
        HeadlessReactNativeSdkModule.NAME,
        HeadlessReactNativeSdkModule.NAME,
        false,  // canOverrideExistingModule
        false,  // needsEagerInit
        false,  // isCxxModule
        true // isTurboModule
      )
      moduleInfos
    }
  }
}
