package pluginmanager;

import java.util.concurrent.CompletableFuture;

import docking.action.DockingAction;
import docking.action.MenuData;
import ghidra.app.plugin.PluginCategoryNames;
import ghidra.framework.Application;
import ghidra.framework.main.ApplicationLevelPlugin;
import ghidra.framework.plugintool.Plugin;
import ghidra.framework.plugintool.PluginInfo;
import ghidra.framework.plugintool.PluginTool;
import ghidra.framework.plugintool.util.PluginStatus;
import ghidra.util.Msg;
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
            tool.addComponentProvider(provider, false);
            registerOpenAction();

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

    private void installFromUi(PluginRow row) {
        provider.setStatus("Installing " + row.getManifest().getId()
            + " " + row.getBest().getVersion() + "…");
        CompletableFuture.runAsync(() -> {
            try {
                service.getInstaller().install(row.getRepository(), row.getManifest(), row.getBest());
                provider.setStatus("Installed. Restart Ghidra to activate.");
                provider.refreshAsync();
            } catch (Exception e) {
                Msg.error(this, "install failed", e);
                provider.setStatus("Install failed: " + e.getMessage());
            }
        });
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
