# Local test repository

Fixtures for exercising the plugin manager end to end.

Contents:

- `index.json` -- top-level repo index with one plugin
- `plugins/com.example.hello/manifest.json` -- plugin with two versions
- `plugins/com.example.hello/1.0.0/hello.zip`, `1.1.0/hello.zip` -- fake plugin
  archives (they are not real Ghidra extensions, they just satisfy the
  download + sha256-verify flow)

## Serve it

From the repo root:

```
python3 -m http.server 8000 --directory test-repo
```

## Wire it into the plugin

Either:

```
mkdir -p ~/.ghidra/plugin-manager
echo 'name=local url=http://localhost:8000/index.json type=static enabled=true' \
  >> ~/.ghidra/plugin-manager/sources.list
```

Or in Ghidra, open `Window > Plugin Manager` and click `Add Repository...`
with:

- Name: `local`
- URL:  `http://localhost:8000/index.json`
- Type: `STATIC`

Then click `Refresh`. You should see `com.example.hello` with `Available: 1.1.0`.
Click `Install / Update` -- the zip is downloaded, sha256-verified, and dropped
in `~/.ghidra/extensions/`. The registry entry appears in
`~/.ghidra/plugin-manager/installed.json`.

## Verify

```
cat ~/.ghidra/plugin-manager/installed.json
ls ~/.ghidra/extensions/
```

## Downgrade test

Edit `index.json` to set `"latest": "1.0.0"`, delete
`~/.ghidra/plugin-manager/cache/local/index.json*` to bust the cache, click
`Refresh`. The Available column should switch.

## Uninstall

Select the row and click `Uninstall`. The zip is removed and the registry
entry drops. Restart Ghidra to fully clear extracted state.
