require "json"

package = JSON.parse(File.read(File.join(__dir__, "package.json")))

# Native Doordeck SDK for iOS. Keep the version in step with doordeckSdkVersion
# in android/build.gradle. The checksum is the SHA-256 of the zip, the same value
# doordeck-headless-sdk-spm publishes as `checksum` in its Package.swift.
doordeck_sdk_version = "2.16.0"
doordeck_sdk_sha256 = "7ffaaacaabca0c3a8224ceca9dc42063c08f464868a04b31af2549a884b3bc78"
doordeck_sdk_url = "https://cdn.doordeck.com/xcframework/v#{doordeck_sdk_version}/DoordeckSDK.xcframework.zip"
# Relative to this file. Outside ios/ so the framework's headers are not swept
# into source_files, and not listed in package.json "files", so never published.
doordeck_sdk_dir = "Frameworks"

ensure_doordeck_sdk = lambda do
  require "digest"
  require "fileutils"
  require "tmpdir"

  dir = File.join(__dir__, doordeck_sdk_dir)
  framework = File.join(dir, "DoordeckSDK.xcframework")
  stamp = File.join(dir, ".doordeck-sdk-sha256")
  return if File.directory?(framework) && File.exist?(stamp) && File.read(stamp).strip == doordeck_sdk_sha256

  log = defined?(Pod::UI) ? Pod::UI.method(:puts) : method(:puts)
  log.call "[Doordeck] Downloading DoordeckSDK #{doordeck_sdk_version} from #{doordeck_sdk_url}"

  Dir.mktmpdir("doordeck-sdk") do |tmp|
    zip = File.join(tmp, "DoordeckSDK.xcframework.zip")
    system("curl", "--fail", "--silent", "--show-error", "--location", "--retry", "3", "--output", zip, doordeck_sdk_url) or
      raise "[Doordeck] Could not download #{doordeck_sdk_url}"

    actual = Digest::SHA256.file(zip).hexdigest
    unless actual == doordeck_sdk_sha256
      raise "[Doordeck] Checksum mismatch for #{doordeck_sdk_url}: expected #{doordeck_sdk_sha256}, got #{actual}"
    end

    system("unzip", "-q", zip, "-d", tmp) or raise "[Doordeck] Could not unpack #{zip}"
    unpacked = File.join(tmp, "DoordeckSDK.xcframework")
    raise "[Doordeck] #{doordeck_sdk_url} does not contain DoordeckSDK.xcframework" unless File.directory?(unpacked)

    FileUtils.mkdir_p(dir)
    FileUtils.rm_rf(framework)
    FileUtils.mv(unpacked, framework)
    File.write(stamp, "#{doordeck_sdk_sha256}\n")
  end
end

Pod::Spec.new do |s|
  s.name         = "HeadlessReactNativeSdk"
  s.version      = package["version"]
  s.summary      = package["description"]
  s.homepage     = package["homepage"]
  s.license      = package["license"]
  s.authors      = package["author"]

  s.platforms    = { :ios => min_ios_version_supported }
  s.source       = { :git => "https://github.com/doordeck/doordeck-headless-sdk-react-native.git", :tag => "#{s.version}" }

  s.source_files = "ios/**/*.{h,m,mm,cpp,swift}"
  s.private_header_files = "ios/**/*.h"
  s.preserve_paths = "ios/**/*.{h,m,mm,swift}"

  # The native Doordeck SDK is a binary xcframework. It is published for SPM
  # only (doordeck/doordeck-headless-sdk-spm) - the DoordeckSDK pod stopped at
  # 0.224.0 - so it is fetched here from the same CDN location the SPM package
  # points at, checked against a pinned checksum, and vendored.
  #
  # Vendoring (as opposed to RN's spm_dependency) is deliberate: CocoaPods both
  # LINKS and EMBEDS vendored dynamic frameworks in every linkage mode (static
  # libraries, `use_frameworks! :linkage => :static` and `:dynamic`), whereas
  # spm_dependency only links - consumers crashed at launch with "dyld: Library
  # not loaded: @rpath/DoordeckSDK.framework/DoordeckSDK" unless they hand-rolled
  # an embed build phase, and static linkage was unsupported by RN's SPM
  # integration. The module is "DoordeckSDK", so the Swift bridge imports it as
  # before.
  #
  # The download runs here, while the podspec is evaluated, because this library
  # is installed as a development pod (`:path` into node_modules) and CocoaPods
  # does not run `prepare_command` for those.
  ensure_doordeck_sdk.call
  s.vendored_frameworks = "#{doordeck_sdk_dir}/DoordeckSDK.xcframework"
  s.libraries = "c++"

  # Install all React Native dependencies (React-Core, RCT-Folly, RCTRequired,
  # RCTTypeSafety, ReactCommon, codegen, New Architecture flags, etc.) via the
  # official helper. This resolves the correct spec sources for the installed RN
  # version — replacing the hand-maintained dependency list, which broke on RN
  # 0.86 (`Unable to find a specification for RCT-Folly`).
  install_modules_dependencies(s)
end
