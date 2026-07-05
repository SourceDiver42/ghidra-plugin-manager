package pluginmanager;

import java.util.concurrent.CompletableFuture;

import javax.swing.SwingUtilities;

import docking.DockingWindowManager;
import docking.action.DockingAction;
import docking.action.MenuData;
import ghidra.app.plugin.PluginCategoryNames;
import ghidra.framework.Application;
import ghidra.framework.main.ApplicationLevelPlugin;
import ghidra.framework.options.OptionsChangeListener;
import ghidra.framework.options.ToolOptions;
import ghidra.framework.plugintool.Plugin;
import ghidra.framework.plugintool.PluginInfo;
import ghidra.framework.plugintool.PluginTool;
import ghidra.framework.plugintool.util.PluginStatus;
import ghidra.util.HelpLocation;
import ghidra.util.Msg;
import pluginmanager.config.SourcesWriter;
import pluginmanager.ui.AddRepositoryDialog;
import pluginmanager.ui.ManageRepositoriesDialog;
import pluginmanager.ui.PluginManagerProvider;
import pluginmanager.ui.PluginRow;

@PluginInfo(
    status = PluginStatus.STABLE,
    packageName = "PluginManager",
    category = PluginCategoryNames.FRAMEWORK,
    shortDescription = "Manage third-party plugins",
    description = "Discover, install, and update Ghidra plugins from configured repositories."
)
public class PluginManagerPlugin extends Plugin implements ApplicationLevelPlugin {

    private static final String OPTIONS_NAME = "Plugin Manager";
    private static final String OPT_ALLOW_BETA = "Include beta channel";
    private static final String OPT_VERIFY_SHA = "Verify SHA-256 of downloads";
    private static final String OPT_SOURCES_FILE = "Sources file (read-only)";

    private PluginManagerService service;
    private PluginManagerProvider provider;

    public PluginManagerPlugin(PluginTool tool) {
        super(tool);
    }

    @Override
    protected void init() {
        super.init();
        try {
            service = new PluginManagerService(Application.getApplicationVersion());
            provider = new PluginManagerProvider(tool, getName(), service);
            provider.setInstallHandler(this::installFromUi);
            provider.setUninstallHandler(this::uninstallFromUi);
            provider.setAddRepoHandler(this::showAddRepoDialog);
            provider.setManageReposHandler(this::showManageReposDialog);
            tool.addComponentProvider(provider, false);
            registerOpenAction();
            registerToolOptions();

            service.checkForUpdates().thenAccept(updates -> {
                if (!updates.isEmpty()) {
                    Msg.info(this, updates.size() + " plugin update(s) available");
                }
            });
        } catch (Exception e) {
            Msg.error(this, "Plugin Manager failed to initialize", e);
        }
    }

    private void registerOpenAction() {
        DockingAction open = new DockingAction("Show Plugin Manager", getName()) {
            @Override
            public void actionPerformed(docking.ActionContext context) {
                tool.showComponentProvider(provider, true);
                provider.refreshAsync();
            }
        };
        open.setMenuBarData(new MenuData(new String[] { "File", "Plugin Manager…" }));
        tool.addAction(open);
    }

    private void registerToolOptions() {
        ToolOptions opts = tool.getOptions(OPTIONS_NAME);
        HelpLocation help = new HelpLocation(getName(), "Options");
        opts.registerOption(OPT_ALLOW_BETA, false, help,
            "Also consider beta-channel plugin versions when resolving updates.");
        opts.registerOption(OPT_VERIFY_SHA, true, help,
            "Verify the SHA-256 of downloaded plugin zips against the manifest. "
                + "Turning this off makes installs from repos without checksums work "
                + "but skips tamper detection.");
        opts.registerOption(OPT_SOURCES_FILE,
            PluginManagerPaths.sourcesFile().toString(), help,
            "Path to the repository list. Edit this file directly to add or remove repos, "
                + "or use the Add Repository button in the plugin window.");

        service.setAllowBeta(opts.getBoolean(OPT_ALLOW_BETA, false));
        service.getInstaller().setVerifySha(opts.getBoolean(OPT_VERIFY_SHA, true));

        opts.addOptionsChangeListener((OptionsChangeListener) (options, name, oldV, newV) -> {
            if (OPT_ALLOW_BETA.equals(name)) {
                service.setAllowBeta(Boolean.TRUE.equals(newV));
                provider.refreshAsync();
            } else if (OPT_VERIFY_SHA.equals(name)) {
                service.getInstaller().setVerifySha(Boolean.TRUE.equals(newV));
            }
        });
    }

    private void showManageReposDialog() {
        try {
            var current = service.readAllSources();
            ManageRepositoriesDialog dlg = new ManageRepositoriesDialog(current);
            DockingWindowManager.showDialog(dlg);
            if (!dlg.isConfirmed()) return;
            SourcesWriter.writeAll(PluginManagerPaths.sourcesFile(), dlg.getRepositories());
            service.reloadSources();
            provider.setStatus("Repositories updated");
            provider.refreshAsync();
        } catch (Exception e) {
            Msg.error(this, "manage repositories failed", e);
            provider.setStatus("Manage repositories failed: " + e.getMessage());
        }
    }

    private void showAddRepoDialog() {
        AddRepositoryDialog dlg = new AddRepositoryDialog();
        DockingWindowManager.showDialog(dlg);
        var repo = dlg.getResult();
        if (repo == null) return;
        try {
            SourcesWriter.append(PluginManagerPaths.sourcesFile(), repo);
            service.reloadSources();
            provider.setStatus("Added repository " + repo.getName());
            provider.refreshAsync();
        } catch (Exception e) {
            Msg.error(this, "add repository failed", e);
            provider.setStatus("Add repository failed: " + e.getMessage());
        }
    }

    private void installFromUi(PluginRow row) {
        var picked = provider.getSelectedVersion();
        if (picked == null) picked = row.getBest();
        if (picked == null) {
            provider.setStatus("No compatible version to install");
            return;
        }
        final var version = picked;
        provider.setStatus("Installing " + row.getManifest().getId()
            + " " + version.getVersion() + "…");
        CompletableFuture.runAsync(() -> {
            try {
                service.getInstaller().install(row.getRepository(), row.getManifest(), version);
                provider.setStatus("Installed. Restart Ghidra to activate.");
                provider.refreshAsync();
                SwingUtilities.invokeLater(() -> promptRestart(
                    row.getManifest().getName() + " " + version.getVersion()
                        + " was installed. Restart Ghidra to activate the extension.\n\n"
                        + "Some plugins also need enabling via File > Configure after "
                        + "restart."));
            } catch (Exception e) {
                Msg.error(this, "install failed", e);
                provider.setStatus("Install failed: " + e.getMessage());
            }
        });
    }

    private void promptRestart(String message) {
        Msg.showInfo(this, null, "Restart Required", message);
    }

    private void uninstallFromUi(PluginRow row) {
        String id = row.getManifest().getId();
        provider.setStatus("Uninstalling " + id + "…");
        CompletableFuture.runAsync(() -> {
            try {
                var result = service.getInstaller().uninstall(id);
                provider.setStatus("Uninstalled " + id + " ("
                    + result.removed.size() + " path(s) removed). Restart Ghidra.");
                provider.refreshAsync();
                SwingUtilities.invokeLater(() -> promptRestart(
                    id + " was uninstalled. Restart Ghidra to finish removing the extension."));
            } catch (Exception e) {
                Msg.error(this, "uninstall failed", e);
                provider.setStatus("Uninstall failed: " + e.getMessage());
            }
        });
    }

    @Override
    protected void dispose() {
        if (provider != null) tool.removeComponentProvider(provider);
        if (service != null) service.dispose();
        super.dispose();
    }
}
