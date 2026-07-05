package pluginmanager.ui;

import java.awt.GridLayout;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import docking.DialogComponentProvider;
import pluginmanager.config.RepositorySource;

/**
 * Small modal for entering a new repository.
 */
public class AddRepositoryDialog extends DialogComponentProvider {

    private final JTextField nameField = new JTextField(24);
    private final JTextField urlField = new JTextField(24);
    private final JComboBox<RepositorySource.Type> typeField =
        new JComboBox<>(RepositorySource.Type.values());

    private RepositorySource result;

    public AddRepositoryDialog() {
        super("Add Repository", true, false, true, false);

        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("Name:"));
        form.add(nameField);
        form.add(new JLabel("URL:"));
        form.add(urlField);
        form.add(new JLabel("Type:"));
        form.add(typeField);

        addWorkPanel(form);
        addOKButton();
        addCancelButton();
    }

    public RepositorySource getResult() {
        return result;
    }

    @Override
    protected void okCallback() {
        String name = nameField.getText().trim();
        String url = urlField.getText().trim();
        if (name.isEmpty() || url.isEmpty()) {
            setStatusText("Name and URL are required");
            return;
        }
        result = new RepositorySource(
            name, url,
            (RepositorySource.Type) typeField.getSelectedItem(),
            true);
        close();
    }
}
