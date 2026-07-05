# Ghidra Plugin Manager

A plugin manager for Ghidra. Users add repository URLs to a config file
(like sources.list for apt); the plugin queries them, checks compatibility
with the installed Ghidra version, and lets you install, update, or
uninstall plugins.

Status: early work in progress.

## Build

Requires a local Ghidra install. Set `GHIDRA_INSTALL_DIR`, then run:

```
gradle
```

The zip is written to `dist/`.

On macOS with Ghidra installed via Homebrew:

```
export GHIDRA_INSTALL_DIR=/opt/homebrew/opt/ghidra/libexec
gradle
```

## Install

1. In Ghidra: `File > Install Extensions`, add the zip from `dist/`.
2. Restart Ghidra.
3. In the Project window: `File > Configure`.
4. Enable `PluginManagerPlugin` (listed under the FRAMEWORK category).
5. Open the panel via `Window > Plugin Manager`.

The plugin is marked as an application-level plugin, so the window is
available in both the project window and inside CodeBrowser.

## Configuration

Repositories are listed in `~/.ghidra/plugin-manager/sources.list`.
See `docs/sources.list.example` for the format.
