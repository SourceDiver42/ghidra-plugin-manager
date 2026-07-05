package pluginmanager.version;

import java.util.ArrayList;
import java.util.List;

/**
 * Comma-separated list of constraints, all must match.
 * Supported ops: >=, >, <=, <, =, ==. Bare "1.2.3" means "=1.2.3".
 */
public final class VersionRange {

    private final List<Constraint> constraints;

    private VersionRange(List<Constraint> cs) {
        this.constraints = cs;
    }

    public static VersionRange parse(String spec) {
        List<Constraint> cs = new ArrayList<>();
        if (spec == null || spec.trim().isEmpty()) {
            return new VersionRange(cs);
        }
        for (String raw : spec.split(",")) {
            cs.add(Constraint.parse(raw.trim()));
        }
        return new VersionRange(cs);
    }

    public boolean matches(Semver v) {
        for (Constraint c : constraints) {
            if (!c.matches(v)) return false;
        }
        return true;
    }

    private static final class Constraint {
        private final String op;
        private final Semver v;

        private Constraint(String op, Semver v) {
            this.op = op;
            this.v = v;
        }

        static Constraint parse(String s) {
            String op = "=";
            String rest = s;
            String[] prefixes = { ">=", "<=", "==", ">", "<", "=" };
            for (String p : prefixes) {
                if (s.startsWith(p)) {
                    op = p.equals("==") ? "=" : p;
                    rest = s.substring(p.length()).trim();
                    break;
                }
            }
            return new Constraint(op, Semver.parse(rest));
        }

        boolean matches(Semver x) {
            int c = x.compareTo(v);
            switch (op) {
                case ">=": return c >= 0;
                case ">":  return c > 0;
                case "<=": return c <= 0;
                case "<":  return c < 0;
                case "=":  return c == 0;
                default:   return false;
            }
        }
    }
}
