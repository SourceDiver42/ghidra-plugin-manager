# Publishing a plugin via GitHub Releases

If your plugin already lives on GitHub, you do not need to run a
separate index. The manager can walk your Releases page directly.
Users subscribe with `type=github` and your repo URL.

## What the manager expects

For every release you want to be discoverable:

1. A plugin zip attached as a release asset. The filename does not
   matter.
2. A companion `ghidra-manifest.json` attached to the same release,
   describing that one version.

That is the whole contract. Releases without a `ghidra-manifest.json`
are ignored, so you can keep unrelated releases in the same repo
without leaking them into the plugin manager.

## Sidecar shape

`ghidra-manifest.json` is a single-version slice of the full manifest
format. Example:

```json
{
  "schema": 1,
  "id": "org.example.foo",
  "name": "Foo Analyzer",
  "description": "Short pitch for the plugin.",
  "author": "Jane Doe",
  "license": "Apache-2.0",
  "homepage": "https://github.com/janedoe/foo",
  "readme_url": "https://raw.githubusercontent.com/janedoe/foo/main/README.md",
  "version": "1.1.0",
  "ghidra": ">=12.0,<13.0",
  "java": ">=17",
  "artifact": "foo-1.1.0.zip",
  "sha256": "abc123...",
  "size": 918273,
  "released": "2026-07-05"
}
```

`artifact` is resolved against the sidecar's own download URL, so
`foo-1.1.0.zip` will be looked up in the same release's assets. Use an
absolute URL if you host the zip elsewhere.

## Pre-releases

The manager honors GitHub's `prerelease` flag. If a release is marked
as a prerelease and the sidecar does not set `channel` explicitly, the
version is treated as `beta` and hidden from users who have not
opted in.

## Multiple plugins in one repo

If your repo ships more than one plugin, name each sidecar
`ghidra-manifest-<plugin-id>.json`. The manager picks up every
sidecar in a release and groups versions by `id`.

## Automating the sidecar

The easiest workflow is a GitHub Action that fills in `version`,
`sha256`, and `size` from the built artifact. Rough sketch:

```yaml
- name: Build
  run: gradle

- name: Compute sidecar
  run: |
    F=dist/foo-${{ github.ref_name }}.zip
    SHA=$(shasum -a 256 "$F" | awk '{print $1}')
    SIZE=$(wc -c < "$F" | tr -d ' ')
    jq --arg v "${{ github.ref_name }}" --arg sha "$SHA" --argjson size "$SIZE" \
       '.version = $v | .sha256 = $sha | .size = $size' \
       ghidra-manifest.template.json > ghidra-manifest.json

- uses: softprops/action-gh-release@v1
  with:
    files: |
      dist/foo-${{ github.ref_name }}.zip
      ghidra-manifest.json
```

## Rate limits

Unauthenticated calls to the GitHub Releases API are capped at 60
per hour per IP. If you subscribe to many github-type repos this can
bite. Authenticated token support is a planned addition.

## Yanking

Push an updated `ghidra-manifest.json` asset on the affected release
with `"yanked": true` and an optional `yanked_reason`. Clients will
pick it up on the next refresh.
