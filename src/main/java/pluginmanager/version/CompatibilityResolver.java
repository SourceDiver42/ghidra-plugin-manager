package pluginmanager.version;

import java.util.List;
import java.util.Set;

import pluginmanager.model.PluginManifest;
import pluginmanager.model.PluginVersion;

/**
 * Picks the best installable version for a plugin given the current
 * Ghidra version and the user's allowed release channels.
 */
public final class CompatibilityResolver {

    private final Semver ghidraVersion;
    private final Set<PluginVersion.Channel> allowedChannels;

    public CompatibilityResolver(String ghidraVersion, Set<PluginVersion.Channel> allowedChannels) {
        this.ghidraVersion = Semver.parse(ghidraVersion);
        this.allowedChannels = allowedChannels;
    }

    public PluginVersion pickBest(PluginManifest manifest) {
        PluginVersion best = null;
        for (PluginVersion v : manifest.getVersions()) {
            if (v.isYanked()) continue;
            if (!allowedChannels.contains(v.getChannel())) continue;
            if (!VersionRange.parse(v.getGhidraRange()).matches(ghidraVersion)) continue;
            if (best == null || newer(v, best)) best = v;
        }
        return best;
    }

    public List<PluginVersion> allCompatible(PluginManifest manifest) {
        List<PluginVersion> out = new java.util.ArrayList<>();
        for (PluginVersion v : manifest.getVersions()) {
            if (v.isYanked()) continue;
            if (!allowedChannels.contains(v.getChannel())) continue;
            if (VersionRange.parse(v.getGhidraRange()).matches(ghidraVersion)) out.add(v);
        }
        return out;
    }

    private static boolean newer(PluginVersion a, PluginVersion b) {
        return Semver.parse(a.getVersion()).compareTo(Semver.parse(b.getVersion())) > 0;
    }
}
