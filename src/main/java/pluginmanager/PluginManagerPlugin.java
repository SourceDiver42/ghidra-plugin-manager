package pluginmanager;

import ghidra.app.plugin.PluginCategoryNames;
import ghidra.app.plugin.ProgramPlugin;
import ghidra.framework.plugintool.PluginInfo;
import ghidra.framework.plugintool.PluginTool;
import ghidra.framework.plugintool.util.PluginStatus;

@PluginInfo(
    status = PluginStatus.STABLE,
    packageName = "PluginManager",
    category = PluginCategoryNames.COMMON,
    shortDescription = "Manage third-party plugins",
    description = "Discover, install, and update Ghidra plugins from configured repositories."
)
public class PluginManagerPlugin extends ProgramPlugin {

    public PluginManagerPlugin(PluginTool tool) {
        super(tool);
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    protected void dispose() {
        super.dispose();
    }
}
