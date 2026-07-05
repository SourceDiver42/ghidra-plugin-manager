# Publishing a static repository

A static repository is any HTTP host that serves a few JSON files and
the plugin zips. There is no server-side code involved. GitHub Pages,
an S3 bucket, or an nginx behind your firewall will all work.

## Directory layout

```
<repo-root>/
  index.json
  plugins/
    <plugin-id>/
      manifest.json
      1.0.0/
        <plugin>.zip
      1.1.0/
        <plugin>.zip
```

The plugin id is a stable identifier you pick, usually reverse-DNS style
(`org.example.tools.foo`). Do not reuse ids once they are published.

## index.json

Small file, cheap to poll. Clients hit this on refresh.

```json
{
  "schema": 1,
  "name": "example",
  "updated": "2026-07-05T00:00:00Z",
  "plugins": [
    {
      "id": "org.example.foo",
      "latest": "1.1.0",
      "path": "plugins/org.example.foo/manifest.json"
    }
  ]
}
```

`path` is resolved relative to the URL of `index.json`. You can also
use an absolute URL if you want to point at a manifest hosted somewhere
else (a GitHub release, a mirror, etc.).

## manifest.json

Full history of a plugin, one entry per version, newest first.

```json
{
  "id": "org.example.foo",
  "name": "Foo Analyzer",
  "description": "Short pitch for the plugin.",
  "author": "Jane Doe",
  "homepage": "https://example.org/foo",
  "license": "Apache-2.0",
  "readme_url": "README.md",
  "versions": [
    {
      "version": "1.1.0",
      "ghidra": ">=12.0,<13.0",
      "java": ">=17",
      "artifact": "1.1.0/foo.zip",
      "sha256": "abc123...",
      "size": 918273,
      "released": "2026-07-05",
      "channel": "stable"
    }
  ]
}
```

Notes:

- `ghidra` is a comma-separated list of version constraints. All must
  match. Supported operators are `>=`, `>`, `<=`, `<`, `=`.
- `artifact` is resolved against the URL of `manifest.json`, so the
  path here is usually a relative one. Absolute URLs are fine too if
  you host the zip on a different origin.
- `sha256` is optional but strongly recommended. Clients will verify
  every download unless the user opts out.
- `channel` is `stable`, `beta`, or `dev`. Anything not `stable` is
  hidden by default.
- `readme_url` is optional. If present, the manager fetches and shows
  it in the details pane when a user selects the plugin.

## Yanking a version

Republish the manifest with `"yanked": true` on the affected version.

```json
{
  "version": "1.0.5",
  "yanked": true,
  "yanked_reason": "Crashes on Ghidra 12.1 startup",
  ...
}
```

The manager refuses fresh installs of yanked versions, warns users
who already have them, and skips them when resolving `latest`.

## Serving

Any static file host works. During development:

```
python3 -m http.server 8000 --directory .
```

Then set the client's repo URL to `http://localhost:8000/index.json`.

If you use ETag or Last-Modified headers on your host, the client will
send conditional requests and short-circuit on 304, which keeps the
polling cheap.

## Signing

Not yet supported. The trust boundary is whatever URL the user
subscribes to. If that matters for your users, ship your repo over
HTTPS from a domain they already trust.
