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
See `docs/sources.list.example` for the format, or use the
`Repositories...` button in the plugin window to manage them from
the UI.

## Publishing plugins

Two ways to publish a plugin so the manager can find it:

- `docs/publishing-static-repo.md` for a plain HTTP host
  (GitHub Pages, S3, nginx, whatever).
- `docs/publishing-github-repo.md` for going through GitHub
  Releases with a sidecar manifest.

## Testing locally

`test-repo/` contains a small fixture repository you can serve with
`python3 -m http.server`. See `test-repo/README.md` for the walkthrough.

## Limitations to be aware of

- GitHub Releases discovery uses the unauthenticated API, which is
  capped at 60 requests per hour per IP. Fine for personal use with a
  handful of repos, but a token option is on the list.
- There is no signing yet. The trust boundary is whichever URL you add
  to your sources list. Prefer HTTPS from origins you already trust.
- Cross-plugin dependency resolution is not implemented. Plugins with
  runtime dependencies on other plugins will not have those installed
  automatically.

## License

MIT. See `LICENSE`.
