package pluginmanager.version;

/**
 * Minimal semver -- MAJOR.MINOR.PATCH, ignores pre-release/build metadata.
 * Enough for Ghidra version strings like "11.2.1".
 */
public final class Semver implements Comparable<Semver> {

    private final int major;
    private final int minor;
    private final int patch;

    private Semver(int major, int minor, int patch) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
    }

    public static Semver parse(String s) {
        String cleaned = s.trim();
        int dash = cleaned.indexOf('-');
        if (dash >= 0) cleaned = cleaned.substring(0, dash);
        int plus = cleaned.indexOf('+');
        if (plus >= 0) cleaned = cleaned.substring(0, plus);

        String[] parts = cleaned.split("\\.");
        int maj = parts.length > 0 ? Integer.parseInt(parts[0]) : 0;
        int min = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        int pat = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
        return new Semver(maj, min, pat);
    }

    @Override
    public int compareTo(Semver o) {
        if (major != o.major) return Integer.compare(major, o.major);
        if (minor != o.minor) return Integer.compare(minor, o.minor);
        return Integer.compare(patch, o.patch);
    }

    @Override
    public String toString() { return major + "." + minor + "." + patch; }
}
