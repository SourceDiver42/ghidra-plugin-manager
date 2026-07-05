package pluginmanager.ui;

import java.awt.BorderLayout;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;

import docking.ComponentProvider;
import ghidra.framework.plugintool.PluginTool;
import ghidra.util.Msg;
import pluginmanager.PluginManagerService;

/**
 * Docking window that lists plugins discovered across all configured repos
 * and lets the user install or update them.
 */
public class PluginManagerProvider extends ComponentProvider {

    private final PluginManagerService service;
    private final PluginRowBuilder rowBuilder;
    private final PluginTableModel model = new PluginTableModel();
    private final JPanel root = new JPanel(new BorderLayout());
    private final JTable table = new JTable(model);
    private final JTextField status = new JTextField(" ");
    private final PluginDetailsPane details;
    private final JTextField filter = new JTextField();
    private final TableRowSorter<PluginTableModel> sorter = new TableRowSorter<>(model);
    private Consumer<PluginRow> installHandler = r -> {};
    private Consumer<PluginRow> uninstallHandler = r -> {};
    private Runnable addRepoHandler = () -> {};
    private Runnable manageReposHandler = () -> {};

    private JButton installButton;
    private JButton uninstallButton;

    public PluginManagerProvider(PluginTool tool, String owner, PluginManagerService service) {
        super(tool, "Plugin Manager", owner);
        this.service = service;
        this.rowBuilder = new PluginRowBuilder(service);
        this.details = new PluginDetailsPane(service.getResolver());
        buildUi();
        setDefaultWindowPosition(docking.WindowPosition.WINDOW);
    }

    public pluginmanager.model.PluginVersion getSelectedVersion() {
        return details.getSelectedVersion();
    }

    public void setInstallHandler(Consumer<PluginRow> handler) {
        this.installHandler = handler;
    }

    public void setUninstallHandler(Consumer<PluginRow> handler) {
        this.uninstallHandler = handler;
    }

    public void setAddRepoHandler(Runnable handler) {
        this.addRepoHandler = handler;
    }

    public void setManageReposHandler(Runnable handler) {
        this.manageReposHandler = handler;
    }

    public void setStatus(String text) {
        SwingUtilities.invokeLater(() -> status.setText(text));
    }

    private void buildUi() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setRowSorter(sorter);

        filter.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e)  { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        JButton refresh = new JButton("Refresh");
        installButton = new JButton("Install / Update");
        uninstallButton = new JButton("Uninstall");
        JButton addRepo = new JButton("Add Repository…");
        JButton manageRepos = new JButton("Manage Repositories…");
        refresh.addActionListener(e -> refreshAsync());
        installButton.addActionListener(e -> installSelected());
        uninstallButton.addActionListener(e -> uninstallSelected());
        addRepo.addActionListener(e -> addRepoHandler.run());
        manageRepos.addActionListener(e -> manageReposHandler.run());
        installButton.setEnabled(false);
        uninstallButton.setEnabled(false);
        toolbar.add(refresh);
        toolbar.add(installButton);
        toolbar.add(uninstallButton);
        toolbar.add(addRepo);
        toolbar.add(manageRepos);

        table.getSelectionModel().addListSelectionListener(e -> {
            updateButtons();
            showDetailsForSelection();
        });

        status.setEditable(false);
        status.setBorder(new EmptyBorder(2, 6, 2, 6));

        JPanel filterRow = new JPanel(new BorderLayout(4, 0));
        filterRow.setBorder(new EmptyBorder(2, 6, 2, 6));
        filterRow.add(new JLabel("Filter:"), BorderLayout.WEST);
        filterRow.add(filter, BorderLayout.CENTER);

        JPanel tableSide = new JPanel(new BorderLayout());
        tableSide.add(filterRow, BorderLayout.NORTH);
        tableSide.add(new JScrollPane(table), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableSide, details);
        split.setResizeWeight(0.55);
        split.setContinuousLayout(true);

        root.add(toolbar, BorderLayout.NORTH);
        root.add(split, BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);
    }

    private void applyFilter() {
        String q = filter.getText().trim();
        if (q.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
        }
    }

    private void showDetailsForSelection() {
        int idx = table.getSelectedRow();
        if (idx < 0) { details.showNone(); return; }
        details.show(model.getRow(table.convertRowIndexToModel(idx)));
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    public void refreshAsync() {
        status.setText("Refreshing…");
        CompletableFuture.supplyAsync(rowBuilder::build).whenComplete((rows, err) -> {
            SwingUtilities.invokeLater(() -> {
                if (err != null) {
                    status.setText("Refresh failed: " + err.getMessage());
                    Msg.error(this, "refresh failed", err);
                    return;
                }
                model.setRows(rows);
                status.setText(rows.size() + " plugin(s) across "
                    + service.getRepositories().size() + " repo(s)");
            });
        });
    }

    private void installSelected() {
        int idx = table.getSelectedRow();
        if (idx < 0) return;
        PluginRow row = model.getRow(table.convertRowIndexToModel(idx));
        if (row.getBest() == null) {
            status.setText("No compatible version to install");
            return;
        }
        installHandler.accept(row);
    }

    private void updateButtons() {
        int idx = table.getSelectedRow();
        if (idx < 0) {
            installButton.setEnabled(false);
            uninstallButton.setEnabled(false);
            return;
        }
        PluginRow row = model.getRow(table.convertRowIndexToModel(idx));
        boolean hasCompatible = row.getBest() != null;
        boolean isInstalled = row.getInstalledVersion() != null;
        boolean upToDate = row.getStatus() == PluginRow.Status.UP_TO_DATE;
        installButton.setEnabled(hasCompatible && !upToDate);
        installButton.setText(isInstalled ? "Update" : "Install");
        uninstallButton.setEnabled(isInstalled);
    }

    private void uninstallSelected() {
        int idx = table.getSelectedRow();
        if (idx < 0) return;
        PluginRow row = model.getRow(table.convertRowIndexToModel(idx));
        if (row.getInstalledVersion() == null) {
            status.setText("Not installed");
            return;
        }
        uninstallHandler.accept(row);
    }
}
