import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.actionSystem.KeyboardShortcut;
import com.intellij.openapi.actionSystem.Shortcut;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.keymap.Keymap;
import com.intellij.openapi.keymap.KeymapManager;
import com.intellij.openapi.keymap.ex.KeymapManagerEx;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;

import javax.swing.JButton;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class Export2LocalPlusConfigurable implements Configurable {
    static final String ACTION_ID = "export2LocalPlus.ExportAction";
    static final String SAVE_LANGUAGE_KEY = "export2LocalPlus_language";
    static final String SAVE_DEBUG_LOG_KEY = "export2LocalPlus_debugLogEnabled";

    private static final String DEFAULT_SHORTCUT_TEXT = "Ctrl+Alt+E";
    private static final String DEBUG_LOG_FILE_NAME = "export2LocalPlus-debug.log";

    private JPanel panel;
    private JComboBox<String> languageComboBox;
    private JTextField shortcutField;
    private JButton clearShortcutButton;
    private JCheckBox debugLogCheckBox;
    private KeyStroke shortcut;
    private KeyStroke savedShortcut;
    private String savedLanguageCode;
    private boolean savedDebugLogEnabled;

    @Override
    public String getDisplayName() {
        return "export2LocalPlus";
    }

    @Override
    public JComponent createComponent() {
        if (panel == null) {
            panel = new JPanel(new BorderLayout());
            panel.setBorder(JBUI.Borders.empty(12));
            panel.add(createFormPanel(), BorderLayout.NORTH);
        }
        return panel;
    }

    private JPanel createFormPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0, 0, 10, 10);
        c.anchor = GridBagConstraints.WEST;

        addLabel(form, "Default Language", 0);
        languageComboBox = new JComboBox<>(new String[]{"中文", "English"});
        c.gridx = 1;
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        form.add(languageComboBox, c);

        addLabel(form, "Shortcut", 1);
        shortcutField = new JBTextField();
        shortcutField.setEditable(false);
        shortcutField.setPreferredSize(new Dimension(220, shortcutField.getPreferredSize().height));
        shortcutField.setToolTipText("Click here and press a key combination");
        shortcutField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (isModifierKey(e.getKeyCode())) {
                    return;
                }
                shortcut = KeyStroke.getKeyStroke(e.getKeyCode(), e.getModifiersEx());
                shortcutField.setText(formatShortcut(shortcut));
                e.consume();
            }
        });

        clearShortcutButton = new JButton("Clear");
        clearShortcutButton.addActionListener(e -> {
            shortcut = null;
            shortcutField.setText("");
        });

        JPanel shortcutPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        shortcutPanel.add(shortcutField);
        shortcutPanel.add(Box.createHorizontalStrut(8));
        shortcutPanel.add(clearShortcutButton);
        c.gridx = 1;
        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(shortcutPanel, c);

        c.gridx = 1;
        c.gridy = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        JLabel hintLabel = new JBLabel("Default: " + DEFAULT_SHORTCUT_TEXT + ". You can also change it from Settings > Keymap.");
        form.add(hintLabel, c);

        addLabel(form, "Debug Log", 3);
        debugLogCheckBox = new JCheckBox("Enable debug log");
        c.gridx = 1;
        c.gridy = 3;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(debugLogCheckBox, c);

        c.gridx = 1;
        c.gridy = 4;
        c.fill = GridBagConstraints.HORIZONTAL;
        JLabel logHintLabel = new JBLabel("Log file: " + PathManager.getLogPath() + "/" + DEBUG_LOG_FILE_NAME);
        form.add(logHintLabel, c);

        reset();
        return form;
    }

    private void addLabel(JPanel panel, String text, int row) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.insets = new Insets(0, 0, 10, 12);
        c.anchor = GridBagConstraints.WEST;
        panel.add(new JBLabel(text), c);
    }

    @Override
    public boolean isModified() {
        String currentLanguageCode = languageComboBox.getSelectedIndex() == 0 ? "zh" : "en";
        boolean currentDebugLogEnabled = debugLogCheckBox != null && debugLogCheckBox.isSelected();
        return !currentLanguageCode.equals(savedLanguageCode)
                || !sameShortcut(shortcut, savedShortcut)
                || currentDebugLogEnabled != savedDebugLogEnabled;
    }

    @Override
    public void apply() throws ConfigurationException {
        applyShortcut();
        savedLanguageCode = languageComboBox.getSelectedIndex() == 0 ? "zh" : "en";
        PropertiesComponent.getInstance().setValue(SAVE_LANGUAGE_KEY, savedLanguageCode);
        savedDebugLogEnabled = debugLogCheckBox != null && debugLogCheckBox.isSelected();
        PropertiesComponent.getInstance().setValue(SAVE_DEBUG_LOG_KEY, savedDebugLogEnabled, false);
        savedShortcut = shortcut;
    }

    @Override
    public void reset() {
        savedLanguageCode = PropertiesComponent.getInstance().getValue(SAVE_LANGUAGE_KEY, "zh");
        if (languageComboBox != null) {
            languageComboBox.setSelectedIndex("en".equals(savedLanguageCode) ? 1 : 0);
        }
        savedShortcut = getCurrentShortcut();
        shortcut = savedShortcut;
        if (shortcutField != null) {
            shortcutField.setText(formatShortcut(shortcut));
        }
        savedDebugLogEnabled = PropertiesComponent.getInstance().getBoolean(SAVE_DEBUG_LOG_KEY, false);
        if (debugLogCheckBox != null) {
            debugLogCheckBox.setSelected(savedDebugLogEnabled);
        }
    }

    @Override
    public void disposeUIResources() {
        panel = null;
        languageComboBox = null;
        shortcutField = null;
        clearShortcutButton = null;
        debugLogCheckBox = null;
    }

    private void applyShortcut() throws ConfigurationException {
        Keymap keymap = getWritableKeymap();
        keymap.removeAllActionShortcuts(ACTION_ID);
        if (shortcut != null) {
            keymap.addShortcut(ACTION_ID, new KeyboardShortcut(shortcut, null));
        }
    }

    private Keymap getWritableKeymap() throws ConfigurationException {
        KeymapManager keymapManager = KeymapManager.getInstance();
        if (keymapManager == null) {
            throw new ConfigurationException("Keymap service is not available yet. Please try again.");
        }

        Keymap activeKeymap = keymapManager.getActiveKeymap();
        if (activeKeymap.canModify()) {
            return activeKeymap;
        }

        KeymapManagerEx keymapManagerEx = KeymapManagerEx.getInstanceEx();
        String customKeymapName = activeKeymap.getName() + " (export2LocalPlus)";
        Keymap customKeymap = keymapManagerEx.getKeymap(customKeymapName);
        if (customKeymap == null || !customKeymap.canModify()) {
            customKeymap = activeKeymap.deriveKeymap(customKeymapName);
            keymapManagerEx.getSchemeManager().addScheme(customKeymap);
        }
        keymapManagerEx.setActiveKeymap(customKeymap);
        return customKeymap;
    }

    private KeyStroke getCurrentShortcut() {
        Shortcut[] shortcuts = KeymapManager.getInstance().getActiveKeymap().getShortcuts(ACTION_ID);
        for (Shortcut actionShortcut : shortcuts) {
            if (actionShortcut instanceof KeyboardShortcut) {
                return ((KeyboardShortcut) actionShortcut).getFirstKeyStroke();
            }
        }
        return KeyStroke.getKeyStroke(KeyEvent.VK_E, KeyEvent.CTRL_DOWN_MASK | KeyEvent.ALT_DOWN_MASK);
    }

    private boolean isModifierKey(int keyCode) {
        return keyCode == KeyEvent.VK_CONTROL
                || keyCode == KeyEvent.VK_ALT
                || keyCode == KeyEvent.VK_SHIFT
                || keyCode == KeyEvent.VK_META;
    }

    private boolean sameShortcut(KeyStroke first, KeyStroke second) {
        if (first == null) {
            return second == null;
        }
        return first.equals(second);
    }

    private String formatShortcut(KeyStroke keyStroke) {
        if (keyStroke == null) {
            return "";
        }
        String modifiers = KeyEvent.getModifiersExText(keyStroke.getModifiers());
        String keyText = KeyEvent.getKeyText(keyStroke.getKeyCode());
        return modifiers.length() == 0 ? keyText : modifiers + "+" + keyText;
    }
}
