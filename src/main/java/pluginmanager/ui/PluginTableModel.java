package pluginmanager.ui;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

public class PluginTableModel extends AbstractTableModel {

    private static final String[] COLS = {
        "Name", "Installed", "Available", "Status", "Repository"
    };

    private final List<PluginRow> rows = new ArrayList<>();

    public void setRows(List<PluginRow> newRows) {
        rows.clear();
        rows.addAll(newRows);
        fireTableDataChanged();
    }

    public PluginRow getRow(int index) {
        return rows.get(index);
    }

    @Override public int getRowCount()    { return rows.size(); }
    @Override public int getColumnCount() { return COLS.length; }
    @Override public String getColumnName(int c) { return COLS[c]; }

    @Override
    public Object getValueAt(int row, int col) {
        PluginRow r = rows.get(row);
        switch (col) {
            case 0: return r.getManifest().getName();
            case 1: return r.getInstalledVersion() == null ? "--" : r.getInstalledVersion();
            case 2: return r.getBest() == null ? "--" : r.getBest().getVersion();
            case 3: return prettyStatus(r.getStatus());
            case 4: return r.getRepository().getSource().getName();
            default: return "";
        }
    }

    private static String prettyStatus(PluginRow.Status s) {
        switch (s) {
            case NOT_INSTALLED:     return "not installed";
            case UP_TO_DATE:        return "up to date";
            case UPDATE_AVAILABLE:  return "update available";
            case INCOMPATIBLE:      return "incompatible";
            default:                return "";
        }
    }
}
