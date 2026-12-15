const path = require('path');
const { getDefaultConfig, mergeConfig } = require('@react-native/metro-config');
const exclusionList =
  require('metro-config/private/defaults/exclusionList').default;
const pkg = require('../package.json');

const root = path.resolve(__dirname, '..');
const peerModules = Object.keys(pkg.peerDependencies ?? {});

/**
 * Metro configuration
 * https://facebook.github.io/metro/docs/configuration
 *
 * @type {import('metro-config').MetroConfig}
 */
module.exports = mergeConfig(getDefaultConfig(__dirname), {
  watchFolders: [root],
  resolver: {
    // Only one copy of react/react-native should be loaded, so block the
    // root's copies and force resolution to the example's own node_modules.
    blockList: exclusionList(
      peerModules.map(
        (m) =>
          new RegExp(
            `^${path.join(root, 'node_modules', m).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\/.*$`
          )
      )
    ),
    extraNodeModules: peerModules.reduce((acc, name) => {
      acc[name] = path.join(__dirname, 'node_modules', name);
      return acc;
    }, {}),
    // The library itself isn't installed under node_modules. Resolve it to its
    // source entry, so the example always uses live source and does not need
    // a `yarn prepare` build of lib/ first.
    resolveRequest: (context, moduleName, platform) =>
      moduleName === pkg.name
        ? { type: 'sourceFile', filePath: path.join(root, pkg.source) }
        : context.resolveRequest(context, moduleName, platform),
  },
});
