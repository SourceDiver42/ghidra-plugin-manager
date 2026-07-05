# Ghidra Plugin Manager

A plugin manager for Ghidra. Users add repository URLs to a config file
(like `sources.list` for apt); the plugin queries them, checks compatibility
with the installed Ghidra version, and lets you install or update plugins.

## Status

Early work in progress.

## Build

Requires a local Ghidra install. Set `GHIDRA_INSTALL_DIR`, then:

```
gradle
```

The zip is written to `dist/`.
