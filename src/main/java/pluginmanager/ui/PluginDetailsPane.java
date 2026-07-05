package pluginmanager.ui;

import java.awt.BorderLayout;
import java.io.IOException;
import java.net.URI;
import java.util.concurrent.CompletableFuture;

import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import pluginmanager.model.PluginManifest;
import pluginmanager.model.PluginVersion;
import pluginmanager.net.HttpFetcher;

/**
 * Right-hand pane that shows metadata for the selected plugin and, when the
 * manifest declares a `readme_url`, fetches and renders it as HTML.
 */
public class PluginDetailsPane extends JPanel {

    private final HttpFetcher http = new HttpFetcher(5000, 15000);
    private final JEditorPane html = new JEditorPane("text/html", "");

    public PluginDetailsPane() {
        super(new BorderLayout());
        html.setEditable(false);
        html.addHyperlinkListener(e -> {
            if (e.getEventType() == javax.swing.event.HyperlinkEvent.EventType.ACTIVATED) {
                try { java.awt.Desktop.getDesktop().browse(URI.create(e.getURL().toString())); }
                catch (Exception ex) { /* ignore */ }
            }
        });
        add(new JScrollPane(html), BorderLayout.CENTER);
        showNone();
    }

    public void showNone() {
        html.setText("<html><body style='font-family:sans-serif; padding:8px;'>"
            + "<i>Select a plugin to see details.</i></body></html>");
        html.setCaretPosition(0);
    }

    public void show(PluginRow row) {
        PluginManifest m = row.getManifest();
        PluginVersion v = row.getBest();
        StringBuilder sb = new StringBuilder("<html><body style='font-family:sans-serif; padding:8px;'>");
        sb.append("<h2>").append(escape(m.getName())).append("</h2>");
        sb.append("<p><code>").append(escape(m.getId())).append("</code></p>");
        if (!m.getDescription().isEmpty()) {
            sb.append("<p>").append(escape(m.getDescription())).append("</p>");
        }
        sb.append("<table>");
        row2(sb, "Author",   m.getAuthor());
        row2(sb, "License",  m.getLicense());
        row2(sb, "Homepage", link(m.getHomepage()));
        row2(sb, "Repo",     row.getRepository().getSource().getName());
        row2(sb, "Installed", row.getInstalledVersion() == null ? "not installed" : row.getInstalledVersion());
        if (v != null) {
            row2(sb, "Available",  v.getVersion());
            row2(sb, "Ghidra range", v.getGhidraRange());
            row2(sb, "Java range",   v.getJavaRange());
            row2(sb, "Size",         v.getSize() + " bytes");
            row2(sb, "SHA-256",      v.getSha256().isEmpty() ? "(none)" : v.getSha256());
        } else {
            row2(sb, "Available", "<i>no compatible version</i>");
        }
        sb.append("</table>");
        sb.append("<p><i>Loading readme…</i></p>");
        sb.append("</body></html>");
        html.setText(sb.toString());
        html.setCaretPosition(0);

        if (!m.getReadmeUrl().isEmpty()) {
            String url = m.getReadmeUrl();
            CompletableFuture.supplyAsync(() -> {
                try {
                    HttpFetcher.Result r = http.fetch(url, null, null);
                    return r.body == null ? "" : HttpFetcher.utf8(r.body);
                } catch (IOException e) {
                    return "";
                }
            }).thenAccept(text -> SwingUtilities.invokeLater(() -> appendReadme(text)));
        } else {
            SwingUtilities.invokeLater(() -> appendReadme(""));
        }
    }

    private void appendReadme(String text) {
        String body = html.getText().replace("<p><i>Loading readme…</i></p>",
            text.isEmpty()
                ? "<p><i>No readme provided.</i></p>"
                : "<hr><pre style='white-space:pre-wrap;'>" + escape(text) + "</pre>");
        html.setText(body);
        html.setCaretPosition(0);
    }

    private static void row2(StringBuilder sb, String k, String v) {
        if (v == null || v.isEmpty()) return;
        sb.append("<tr><td><b>").append(escape(k)).append("</b></td><td>").append(v).append("</td></tr>");
    }

    private static String link(String url) {
        if (url == null || url.isEmpty()) return "";
        return "<a href='" + escape(url) + "'>" + escape(url) + "</a>";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
