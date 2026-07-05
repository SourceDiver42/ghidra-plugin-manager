package pluginmanager.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import pluginmanager.model.PluginManifest;
import pluginmanager.model.PluginVersion;
import pluginmanager.net.HttpFetcher;
import pluginmanager.version.CompatibilityResolver;

/**
 * Right-hand pane that shows metadata for the selected plugin and, when the
 * manifest declares a `readme_url`, fetches and renders it as HTML.
 */
public class PluginDetailsPane extends JPanel {

    private final HttpFetcher http = new HttpFetcher(5000, 15000);
    private final JEditorPane html = new JEditorPane("text/html", "");
    private final DefaultComboBoxModel<PluginVersion> versionModel = new DefaultComboBoxModel<>();
    private final JComboBox<PluginVersion> versionPicker = new JComboBox<>(versionModel);
    private final CompatibilityResolver resolver;

    private String metadataHtml = "";
    private long selectionToken;

    public PluginDetailsPane(CompatibilityResolver resolver) {
        super(new BorderLayout());
        this.resolver = resolver;
        html.setEditable(false);
        html.addHyperlinkListener(e -> {
            if (e.getEventType() == javax.swing.event.HyperlinkEvent.EventType.ACTIVATED) {
                try { java.awt.Desktop.getDesktop().browse(URI.create(e.getURL().toString())); }
                catch (Exception ex) { /* ignore */ }
            }
        });
        versionPicker.setRenderer((list, value, index, sel, focus) -> {
            String label = value == null ? "(none available)" : value.getVersion();
            return new JLabel(label);
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        top.setBorder(new EmptyBorder(2, 6, 2, 6));
        top.add(new JLabel("Version:"));
        top.add(versionPicker);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(html), BorderLayout.CENTER);
        showNone();
    }

    public PluginVersion getSelectedVersion() {
        return (PluginVersion) versionPicker.getSelectedItem();
    }

    public void showNone() {
        selectionToken++;
        metadataHtml = "";
        versionModel.removeAllElements();
        versionPicker.setEnabled(false);
        render("<i>Select a plugin to see details.</i>");
    }

    public void show(PluginRow row) {
        long token = ++selectionToken;
        PluginManifest m = row.getManifest();

        versionModel.removeAllElements();
        List<PluginVersion> compatible = resolver.allCompatible(m);
        for (PluginVersion c : compatible) versionModel.addElement(c);
        versionPicker.setEnabled(!compatible.isEmpty());
        if (row.getBest() != null) versionPicker.setSelectedItem(row.getBest());

        PluginVersion v = row.getBest();
        StringBuilder sb = new StringBuilder();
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
        metadataHtml = sb.toString();

        String readmeUrl = m.getReadmeUrl();
        if (readmeUrl.isEmpty()) {
            render(metadataHtml + "<p><i>No readme provided.</i></p>");
            return;
        }

        render(metadataHtml + "<p><i>Loading readme…</i></p>");
        CompletableFuture.supplyAsync(() -> {
            try {
                HttpFetcher.Result r = http.fetch(readmeUrl, null, null);
                return r.body == null ? "" : HttpFetcher.utf8(r.body);
            } catch (IOException e) {
                return "";
            }
        }).thenAccept(text -> SwingUtilities.invokeLater(() -> {
            if (token != selectionToken) return;   // superseded by a newer selection
            String readmeBlock = text.isEmpty()
                ? "<p><i>Readme unavailable.</i></p>"
                : "<hr><pre style='white-space:pre-wrap;'>" + escape(text) + "</pre>";
            render(metadataHtml + readmeBlock);
        }));
    }

    private void render(String body) {
        html.setText("<html><body style='font-family:sans-serif; padding:8px;'>"
            + body + "</body></html>");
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
