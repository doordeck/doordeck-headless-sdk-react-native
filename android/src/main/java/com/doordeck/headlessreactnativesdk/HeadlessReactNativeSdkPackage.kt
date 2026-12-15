package com.doordeck.headlessreactnativesdk

import android.content.Context
import android.content.pm.PackageManager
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
        .setApiEnvironment(apiEnvironment(reactContext))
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

  /**
   * The API environment named by the app's `com.doordeck.headless.sdk.API_ENVIRONMENT`
   * manifest meta-data (DEV, STAGING or PROD), or PROD when the app sets none or leaves it blank.
   */
  @Suppress("DEPRECATION")
  private fun apiEnvironment(context: Context): ApiEnvironment {
    // The ApplicationInfoFlags overload needs API 33; minSdk is 30.
    val metaData = context.packageManager
      .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
      .metaData
    // Bundle.get, unlike getString, tells a value that is not a string (android:value="1")
    // from a missing key.
    val raw = metaData?.get(API_ENVIRONMENT_META_DATA) ?: return ApiEnvironment.PROD
    val value = raw as? String
      ?: throw IllegalArgumentException(
        "$API_ENVIRONMENT_META_DATA must be a string, one of $ACCEPTED_ENVIRONMENTS, " +
          "but is ${raw::class.java.simpleName} \"$raw\""
      )
    if (value.isBlank()) return ApiEnvironment.PROD
    return ApiEnvironment.entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
      ?: throw IllegalArgumentException(
        "Unknown $API_ENVIRONMENT_META_DATA \"$value\", expected one of $ACCEPTED_ENVIRONMENTS"
      )
  }

  private companion object {
    const val API_ENVIRONMENT_META_DATA = "com.doordeck.headless.sdk.API_ENVIRONMENT"
    val ACCEPTED_ENVIRONMENTS = ApiEnvironment.entries.joinToString { it.name }
  }
}
