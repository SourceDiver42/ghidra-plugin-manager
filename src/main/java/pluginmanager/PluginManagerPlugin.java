package pluginmanager;

import ghidra.app.plugin.PluginCategoryNames;
import ghidra.app.plugin.ProgramPlugin;
import ghidra.framework.Application;
import ghidra.framework.plugintool.PluginInfo;
import ghidra.framework.plugintool.PluginTool;
import ghidra.framework.plugintool.util.PluginStatus;
import ghidra.util.Msg;

@PluginInfo(
    status = PluginStatus.STABLE,
    packageName = "PluginManager",
    category = PluginCategoryNames.COMMON,
    shortDescription = "Manage third-party plugins",
    description = "Discover, install, and update Ghidra plugins from configured repositories."
)
public class PluginManagerPlugin extends ProgramPlugin {

    private PluginManagerService service;

    public PluginManagerPlugin(PluginTool tool) {
        super(tool);
    }

    @Override
    protected void init() {
        super.init();
        try {
            service = new PluginManagerService(Application.getApplicationVersion());
            service.checkForUpdates().thenAccept(updates -> {
                if (!updates.isEmpty()) {
                    Msg.info(this, updates.size() + " plugin update(s) available");
                }
            });
        } catch (Exception e) {
            Msg.error(this, "Plugin Manager failed to initialize", e);
        }
    }

    @Override
    protected void dispose() {
        if (service != null) service.dispose();
        super.dispose();
    }
}
