package pluginmanager.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

import docking.DialogComponentProvider;
import docking.DockingWindowManager;
import pluginmanager.config.RepositorySource;

/**
 * Lets the user toggle-enable or remove configured repositories.
 * OK returns the mutated list; the plugin persists it back to sources.list.
 */
public class ManageRepositoriesDialog extends DialogComponentProvider {

    private final Model tableModel;
    private boolean confirmed;

    public ManageRepositoriesDialog(List<RepositorySource> repos) {
        super("Manage Repositories", true, false, true, false);

        List<RepositorySource> working = new ArrayList<>(repos);
        this.tableModel = new Model(working);

        JTable table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(3).setMaxWidth(60);

        JButton add = new JButton("Add…");
        add.addActionListener(e -> {
            AddRepositoryDialog dlg = new AddRepositoryDialog();
            DockingWindowManager.showDialog(dlg);
            RepositorySource created = dlg.getResult();
            if (created != null) tableModel.add(created);
        });

        JButton remove = new JButton("Remove");
        remove.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r < 0) return;
            tableModel.remove(r);
        });

        JPanel content = new JPanel(new BorderLayout(6, 6));
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel side = new JPanel();
        side.add(add);
        side.add(remove);
        content.add(side, BorderLayout.SOUTH);

        addWorkPanel(content);
        addOKButton();
        addCancelButton();
    }

    public boolean isConfirmed() { return confirmed; }
    public List<RepositorySource> getRepositories() { return tableModel.repos; }

    @Override
    protected void okCallback() {
        confirmed = true;
        close();
    }

    private static class Model extends AbstractTableModel {
        private static final String[] COLS = { "Name", "URL", "Type", "Enabled" };
        private final List<RepositorySource> repos;

        Model(List<RepositorySource> repos) { this.repos = repos; }

        void add(RepositorySource r) {
            repos.add(r);
            int idx = repos.size() - 1;
            fireTableRowsInserted(idx, idx);
        }

        void remove(int idx) {
            repos.remove(idx);
            fireTableRowsDeleted(idx, idx);
        }

        @Override public int getRowCount()    { return repos.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int c) { return COLS[c]; }

        @Override public Class<?> getColumnClass(int c) {
            return c == 3 ? Boolean.class : String.class;
        }

        @Override public boolean isCellEditable(int r, int c) {
            return c == 3;
        }

        @Override
        public Object getValueAt(int r, int c) {
            RepositorySource repo = repos.get(r);
            switch (c) {
                case 0: return repo.getName();
                case 1: return repo.getUrl();
                case 2: return repo.getType().name().toLowerCase();
                case 3: return repo.isEnabled();
                default: return "";
            }
        }

        @Override
        public void setValueAt(Object v, int r, int c) {
            if (c != 3) return;
            RepositorySource old = repos.get(r);
            repos.set(r, new RepositorySource(
                old.getName(), old.getUrl(), old.getType(), Boolean.TRUE.equals(v)));
            fireTableCellUpdated(r, c);
        }
    }
}
