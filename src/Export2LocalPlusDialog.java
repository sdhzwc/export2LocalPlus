import com.intellij.icons.AllIcons;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.LangDataKeys;
import com.intellij.openapi.actionSystem.PlatformDataKeys;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;
import org.apache.commons.lang3.StringUtils;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;

public class Export2LocalPlusDialog extends JDialog {

    public static final String JAVA_SUFFIX = ".java";
    private static final String TARGET_PATH = "/target/classes";
    private static final String SRC_PATH = "/src/main/java";
    private static final String RES_PATH = "/src/main/resources";
    private static final String SAVE_PATH_KEY = "export2LocalPlus_path";
    private static final String SAVE_LANGUAGE_KEY = "export2LocalPlus_language";
    private static final String SAVE_SHOW_PATHS_KEY = "export2LocalPlus_showPaths";
    private static final String SAVE_DEBUG_LOG_KEY = "export2LocalPlus_debugLogEnabled";
    private static final String DEBUG_LOG_FILE_NAME = "export2LocalPlus-debug.log";
    private static final PropertiesComponent propertiesComponent = PropertiesComponent.getInstance();

    private final AnActionEvent event;
    private final JPanel contentPane;
    private final JButton buttonOK;
    private final JButton buttonCancel;
    private final JTextField textField;
    private final JButton fileChooseBtn;
    private final JCheckBox javaCheckBox;
    private final JCheckBox classCheckBox;
    private final JComboBox<String> languageComboBox;
    private final JLabel titleLabel;
    private final JLabel descriptionLabel;
    private final JLabel exportTypeLabel;
    private final JLabel destinationLabel;
    private final JLabel searchContentLabel;
    private final JLabel exportScopeLabel;
    private final JLabel noteLabel;
    private final JLabel languageLabel;
    private final JProgressBar progressBar;
    private final JLabel statusLabel;
    private final Set<String> sourceExpandedPaths;
    private final CheckableFileNode treeRoot;
    private final DefaultTreeModel fileTreeModel;
    private final JTree fileTree;
    private final JTextField searchField;
    private final JLabel searchResultLabel;
    private final JButton previousMatchButton;
    private final JButton nextMatchButton;
    private final JButton clearSearchButton;
    private final JButton selectAllButton;
    private final JButton clearSelectionButton;
    private final JButton selectMatchesButton;
    private final JCheckBox showPathsCheckBox;
    private final JLabel destinationPreviewLabel;
    private JScrollPane fileTreeScrollPane;

    private List<TreePath> searchMatches = new ArrayList<>();
    private int activeMatchIndex = -1;
    private String activeSearchQuery = "";
    private Language language;

    private SwingWorker<Void, Void> exportWorker;

    Export2LocalPlusDialog(final AnActionEvent event) {
        this.event = event;
        this.sourceExpandedPaths = collectSourceExpandedPaths();
        this.treeRoot = createFileTreeRoot();
        this.fileTreeModel = new DefaultTreeModel(treeRoot);
        this.fileTree = createFileTree();
        this.language = Language.fromCode(propertiesComponent.getValue(SAVE_LANGUAGE_KEY));
        this.textField = new JBTextField();
        this.searchField = new JBTextField();
        this.searchResultLabel = new JBLabel();
        this.previousMatchButton = new JButton();
        this.nextMatchButton = new JButton();
        this.clearSearchButton = new JButton();
        this.selectAllButton = new JButton();
        this.clearSelectionButton = new JButton();
        this.selectMatchesButton = new JButton();
        this.showPathsCheckBox = new JCheckBox();
        this.destinationPreviewLabel = new JBLabel();
        this.fileChooseBtn = new JButton();
        this.javaCheckBox = new JCheckBox();
        this.classCheckBox = new JCheckBox("", true);
        this.languageComboBox = new JComboBox<>(new String[]{"中文", "English"});
        this.titleLabel = new JBLabel();
        this.descriptionLabel = new JBLabel();
        this.exportTypeLabel = new JBLabel();
        this.destinationLabel = new JBLabel();
        this.searchContentLabel = new JBLabel();
        this.exportScopeLabel = new JBLabel();
        this.noteLabel = new JBLabel();
        this.languageLabel = new JBLabel();
        this.progressBar = new JProgressBar();
        this.statusLabel = new JBLabel();
        this.buttonOK = new JButton();
        this.buttonCancel = new JButton();
        this.contentPane = createContentPane();

        setContentPane(contentPane);
        setModal(true);
        setMinimumSize(new Dimension(880, 620));
        getRootPane().setDefaultButton(buttonOK);
        configureSearchActions();
        configureSelectionActions();
        configureDisplayActions();
        configureLanguageActions();
        applyLanguage();

        textField.setText(StringUtils.defaultString(propertiesComponent.getValue(SAVE_PATH_KEY)));
        textField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateDestinationPreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateDestinationPreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateDestinationPreview();
            }
        });
        updateDestinationPreview();

        buttonOK.addActionListener(e -> onOK());
        buttonCancel.addActionListener(e -> onCancel());
        fileChooseBtn.addActionListener(e -> chooseSavePath());

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                onCancel();
            }
        });

        contentPane.registerKeyboardAction(
                e -> onCancel(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT
        );
    }

    private JPanel createContentPane() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(JBUI.Borders.empty(18, 20, 16, 20));

        root.add(createHeader(), BorderLayout.NORTH);
        root.add(createMainPanel(), BorderLayout.CENTER);
        root.add(createFooter(), BorderLayout.SOUTH);

        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        progressBar.setPreferredSize(new Dimension(160, 6));
        return root;
    }

    private JPanel createHeader() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(JBUI.Borders.empty(0, 0, 16, 0));

        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, titleLabel.getFont().getSize() + 4f));

        descriptionLabel.setForeground(getSecondaryTextColor());

        JPanel topPanel = new JPanel(new BorderLayout(12, 0));
        JPanel languagePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        languagePanel.add(languageLabel);
        languagePanel.add(languageComboBox);
        topPanel.add(titleLabel, BorderLayout.WEST);
        topPanel.add(languagePanel, BorderLayout.EAST);

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(descriptionLabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createMainPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, getSeparatorColor()));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(14, 0, 0, 0);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        addLabel(panel, exportTypeLabel, 0);
        JPanel typePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        typePanel.add(javaCheckBox);
        typePanel.add(Box.createHorizontalStrut(18));
        typePanel.add(classCheckBox);
        c.gridx = 1;
        c.gridy = 0;
        panel.add(typePanel, c);

        addLabel(panel, destinationLabel, 1, true, 14);
        JPanel pathPanel = createDestinationPanel();
        c.gridx = 1;
        c.gridy = 1;
        panel.add(pathPanel, c);

        addLabel(panel, searchContentLabel, 2);
        JPanel searchPanel = createSearchPanel();
        c.gridx = 1;
        c.gridy = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weighty = 0;
        panel.add(searchPanel, c);

        addLabel(panel, exportScopeLabel, 3, true);
        JScrollPane filePanel = createFileTreePanel();
        filePanel.setPreferredSize(new Dimension(640, 300));
        c.gridx = 1;
        c.gridy = 3;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1.0;
        c.insets = new Insets(10, 0, 0, 0);
        panel.add(filePanel, c);

        c.gridx = 1;
        c.gridy = 4;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weighty = 0;
        c.insets = new Insets(8, 0, 14, 0);
        noteLabel.setForeground(getSecondaryTextColor());
        JPanel scopeFooterPanel = new JPanel(new BorderLayout(12, 0));
        JPanel selectionActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        selectionActions.add(showPathsCheckBox);
        selectionActions.add(selectAllButton);
        selectionActions.add(clearSelectionButton);
        selectionActions.add(selectMatchesButton);
        scopeFooterPanel.add(noteLabel, BorderLayout.CENTER);
        scopeFooterPanel.add(selectionActions, BorderLayout.EAST);
        panel.add(scopeFooterPanel, c);

        return panel;
    }

    private JPanel createDestinationPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        JPanel pathPanel = new JPanel(new BorderLayout(8, 0));
        pathPanel.add(textField, BorderLayout.CENTER);
        pathPanel.add(fileChooseBtn, BorderLayout.EAST);

        destinationPreviewLabel.setForeground(getSecondaryTextColor());
        panel.add(pathPanel, BorderLayout.NORTH);
        panel.add(destinationPreviewLabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createSearchPanel() {
        JPanel searchPanel = new JPanel(new BorderLayout(8, 0));
        searchPanel.add(searchField, BorderLayout.CENTER);

        JPanel searchActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        searchActions.add(searchResultLabel);
        searchActions.add(previousMatchButton);
        searchActions.add(nextMatchButton);
        searchActions.add(clearSearchButton);
        searchPanel.add(searchActions, BorderLayout.EAST);

        return searchPanel;
    }

    private JScrollPane createFileTreePanel() {
        fileTreeScrollPane = new JScrollPane(fileTree);
        fileTreeScrollPane.setBorder(BorderFactory.createLineBorder(getSeparatorColor()));
        return fileTreeScrollPane;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setBorder(JBUI.Borders.empty(14, 0, 0, 0));

        JPanel statusPanel = new JPanel();
        statusPanel.setLayout(new BoxLayout(statusPanel, BoxLayout.X_AXIS));
        statusPanel.add(progressBar);
        statusPanel.add(Box.createHorizontalStrut(10));
        statusPanel.add(statusLabel);
        footer.add(statusPanel, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(buttonOK);
        actions.add(buttonCancel);
        footer.add(actions, BorderLayout.EAST);

        return footer;
    }

    private void addLabel(JPanel panel, JLabel label, int row) {
        addLabel(panel, label, row, false);
    }

    private void addLabel(JPanel panel, JLabel label, int row, boolean topAligned) {
        addLabel(panel, label, row, topAligned, topAligned ? 10 : 14);
    }

    private void addLabel(JPanel panel, JLabel label, int row, boolean topAligned, int topInset) {
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        label.setForeground(getSecondaryTextColor());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.insets = new Insets(topInset, 0, 0, 18);
        c.anchor = topAligned ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        panel.add(label, c);
    }

    private CheckableFileNode createFileTreeRoot() {
        CheckableFileNode root = new CheckableFileNode(null, "Selected roots", true);
        for (VirtualFile file : getInitialExportRoots()) {
            root.add(createFileNode(file));
        }
        return root;
    }

    private JTree createFileTree() {
        JTree tree = new JTree(fileTreeModel);
        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.setCellRenderer(new CheckableFileTreeRenderer());
        tree.setToggleClickCount(0);
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                TreePath path = tree.getPathForLocation(e.getX(), e.getY());
                Rectangle pathBounds = path == null ? null : tree.getPathBounds(path);
                if (path != null && pathBounds != null && e.getX() >= pathBounds.x) {
                    toggleTreePath(path);
                }
            }
        });
        tree.registerKeyboardAction(
                e -> toggleTreePath(tree.getSelectionPath()),
                KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0),
                JComponent.WHEN_FOCUSED
        );
        expandInitialTreeState(tree);
        return tree;
    }

    private void configureSearchActions() {
        previousMatchButton.addActionListener(e -> selectRelativeMatch(-1));
        nextMatchButton.addActionListener(e -> selectRelativeMatch(1));
        clearSearchButton.addActionListener(e -> searchField.setText(""));
        searchField.registerKeyboardAction(
                e -> selectRelativeMatch(1),
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
                JComponent.WHEN_FOCUSED
        );
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateSearchResults();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateSearchResults();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateSearchResults();
            }
        });
        updateSearchResults();
    }

    private void configureSelectionActions() {
        selectAllButton.addActionListener(e -> {
            setCheckedRecursively(treeRoot, true);
            fireNodeChangedRecursively(treeRoot);
            updateSelectionStatus();
        });
        clearSelectionButton.addActionListener(e -> {
            setCheckedRecursively(treeRoot, false);
            fireNodeChangedRecursively(treeRoot);
            updateSelectionStatus();
        });
        selectMatchesButton.addActionListener(e -> selectSearchMatches());
    }

    private void configureDisplayActions() {
        showPathsCheckBox.setSelected(propertiesComponent.getBoolean(SAVE_SHOW_PATHS_KEY, false));
        showPathsCheckBox.addActionListener(e -> {
            propertiesComponent.setValue(SAVE_SHOW_PATHS_KEY, showPathsCheckBox.isSelected(), false);
            fileTree.repaint();
        });
    }

    private void configureLanguageActions() {
        languageComboBox.setSelectedIndex(language == Language.ZH ? 0 : 1);
        languageComboBox.addActionListener(e -> {
            language = languageComboBox.getSelectedIndex() == 0 ? Language.ZH : Language.EN;
            propertiesComponent.setValue(SAVE_LANGUAGE_KEY, language.code);
            applyLanguage();
        });
    }

    private void applyLanguage() {
        setTitle(text("导出到本地", "Export to Local"));
        titleLabel.setText(text("导出项目文件", "Export Project Files"));
        descriptionLabel.setText(text(
                "选择导出目录，并在下方按层级勾选需要导出的文件或目录。支持中文文件名检索。",
                "Choose a destination, then select files or folders from the tree. Chinese filenames are searchable."
        ));
        languageLabel.setText(text("语言", "Language"));
        exportTypeLabel.setText(text("导出类型", "Export Type"));
        destinationLabel.setText(text("保存位置", "Destination"));
        searchContentLabel.setText(text("检索内容", "Search"));
        exportScopeLabel.setText(text("导出范围", "Export Scope"));
        noteLabel.setText(text(
                "点击文件或目录切换勾选；空格键也可切换当前节点。导出类型只影响 Maven Java 源码/资源路径。",
                "Click a file or folder to include it; Space toggles the current node. Export type only affects Maven Java source/resource paths."
        ));

        javaCheckBox.setText(text("Java 源码", "Java Source"));
        classCheckBox.setText(text("编译产物", "Compiled Classes"));
        fileChooseBtn.setText(text("选择...", "Choose..."));
        buttonOK.setText(text("开始导出", "Start Export"));
        buttonCancel.setText(text("取消", "Cancel"));
        previousMatchButton.setText(text("上一个", "Previous"));
        nextMatchButton.setText(text("下一个", "Next"));
        clearSearchButton.setText(text("清空", "Clear"));
        showPathsCheckBox.setText(text("显示路径", "Show Paths"));
        selectAllButton.setText(text("全选", "Select All"));
        clearSelectionButton.setText(text("取消全选", "Clear All"));
        selectMatchesButton.setText(text("勾选匹配项", "Select Matches"));
        textField.setToolTipText(text(
                "可手动输入导出目录，也可点击选择",
                "Type an export directory or choose one"
        ));
        searchField.setToolTipText(text(
                "输入中文、英文、文件名或路径片段进行检索",
                "Search by Chinese, English, filename, or path fragment"
        ));

        updateDestinationPreview();
        updateSearchResults();
        updateSelectionStatus();
    }

    @SuppressWarnings("deprecation")
    private VirtualFile[] getInitialExportRoots() {
        VirtualFile[] data = event.getData(LangDataKeys.VIRTUAL_FILE_ARRAY);
        if ((data == null || data.length == 0) && event.getProject() != null) {
            VirtualFile baseDir = event.getProject().getBaseDir();
            data = baseDir == null ? new VirtualFile[0] : new VirtualFile[]{baseDir};
        }
        if (data == null) {
            return new VirtualFile[0];
        }

        List<VirtualFile> roots = new ArrayList<>();
        for (VirtualFile file : data) {
            if (file != null && !hasAncestorInSelection(file, data)) {
                roots.add(file);
            }
        }
        roots.sort(FILE_COMPARATOR);
        return roots.toArray(new VirtualFile[0]);
    }

    private Set<String> collectSourceExpandedPaths() {
        Set<String> paths = new HashSet<>();
        JTree sourceTree = findSourceProjectTree();
        if (sourceTree == null || sourceTree.getModel() == null || sourceTree.getModel().getRoot() == null) {
            return paths;
        }

        Enumeration<TreePath> expandedPaths = sourceTree.getExpandedDescendants(new TreePath(sourceTree.getModel().getRoot()));
        if (expandedPaths == null) {
            return paths;
        }

        while (expandedPaths.hasMoreElements()) {
            TreePath path = expandedPaths.nextElement();
            VirtualFile file = getVirtualFileFromTreePath(path);
            if (file != null && file.isDirectory()) {
                paths.add(file.getPath());
            }
        }
        return paths;
    }

    private JTree findSourceProjectTree() {
        Component component = event.getData(PlatformDataKeys.CONTEXT_COMPONENT);
        JTree tree = findTree(component);
        if (tree != null) {
            return tree;
        }

        if (event.getInputEvent() != null) {
            return findTree(event.getInputEvent().getComponent());
        }
        return null;
    }

    private JTree findTree(Component component) {
        if (component == null) {
            return null;
        }
        if (component instanceof JTree) {
            return (JTree) component;
        }
        if (component instanceof JPopupMenu && ((JPopupMenu) component).getInvoker() != null) {
            JTree invokerTree = findTree(((JPopupMenu) component).getInvoker());
            if (invokerTree != null) {
                return invokerTree;
            }
        }

        Container parent = component.getParent();
        while (parent != null) {
            if (parent instanceof JTree) {
                return (JTree) parent;
            }
            if (parent instanceof JPopupMenu && ((JPopupMenu) parent).getInvoker() != null) {
                JTree invokerTree = findTree(((JPopupMenu) parent).getInvoker());
                if (invokerTree != null) {
                    return invokerTree;
                }
            }
            parent = parent.getParent();
        }
        return null;
    }

    private VirtualFile getVirtualFileFromTreePath(TreePath path) {
        if (path == null) {
            return null;
        }
        return getVirtualFileFromObject(path.getLastPathComponent());
    }

    private VirtualFile getVirtualFileFromObject(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof VirtualFile) {
            return (VirtualFile) value;
        }
        if (value instanceof DefaultMutableTreeNode) {
            VirtualFile file = getVirtualFileFromObject(((DefaultMutableTreeNode) value).getUserObject());
            if (file != null) {
                return file;
            }
        }

        VirtualFile directFile = invokeVirtualFileMethod(value, "getVirtualFile");
        if (directFile != null) {
            return directFile;
        }

        Object nestedValue = invokeObjectMethod(value, "getValue");
        if (nestedValue != value) {
            VirtualFile nestedFile = getVirtualFileFromObject(nestedValue);
            if (nestedFile != null) {
                return nestedFile;
            }
        }
        return invokeVirtualFileMethod(value, "getFile");
    }

    private VirtualFile invokeVirtualFileMethod(Object target, String methodName) {
        Object value = invokeObjectMethod(target, methodName);
        return value instanceof VirtualFile ? (VirtualFile) value : null;
    }

    private Object invokeObjectMethod(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            method.setAccessible(true);
            return method.invoke(target);
        } catch (Exception ignored) {
            return null;
        }
    }

    private boolean hasAncestorInSelection(VirtualFile file, VirtualFile[] selection) {
        for (VirtualFile selected : selection) {
            if (selected != null && selected != file && isAncestor(selected, file)) {
                return true;
            }
        }
        return false;
    }

    private boolean isAncestor(VirtualFile ancestor, VirtualFile file) {
        VirtualFile parent = file.getParent();
        while (parent != null) {
            if (parent.equals(ancestor)) {
                return true;
            }
            parent = parent.getParent();
        }
        return false;
    }

    private CheckableFileNode createFileNode(VirtualFile file) {
        CheckableFileNode node = new CheckableFileNode(file, file.getName(), true);
        if (file.isDirectory()) {
            VirtualFile[] children = file.getChildren();
            Arrays.sort(children, FILE_COMPARATOR);
            for (VirtualFile child : children) {
                node.add(createFileNode(child));
            }
        }
        return node;
    }

    private void collapseAllVisibleRows(JTree tree) {
        for (int i = tree.getRowCount() - 1; i >= 0; i--) {
            tree.collapseRow(i);
        }
    }

    private void expandInitialTreeState(JTree tree) {
        collapseAllVisibleRows(tree);
        for (int i = 0; i < treeRoot.getChildCount(); i++) {
            CheckableFileNode child = (CheckableFileNode) treeRoot.getChildAt(i);
            expandNodeIfSourceExpanded(tree, new TreePath(treeRoot).pathByAddingChild(child));
        }
    }

    private void expandNodeIfSourceExpanded(JTree tree, TreePath path) {
        Object component = path.getLastPathComponent();
        if (!(component instanceof CheckableFileNode)) {
            return;
        }

        CheckableFileNode node = (CheckableFileNode) component;
        if (node.getFile() == null || !node.getFile().isDirectory()) {
            return;
        }
        if (!sourceExpandedPaths.contains(node.getFile().getPath())) {
            return;
        }

        tree.expandPath(path);
        for (int i = 0; i < node.getChildCount(); i++) {
            CheckableFileNode child = (CheckableFileNode) node.getChildAt(i);
            expandNodeIfSourceExpanded(tree, path.pathByAddingChild(child));
        }
    }

    private void chooseSavePath() {
        String savedPath = normalizeDestinationPath(textField.getText());
        File initialDir = StringUtils.isBlank(savedPath)
                ? new File(System.getProperty("user.home"), "Desktop")
                : new File(savedPath);

        JFileChooser fileChooser = new JFileChooser(initialDir);
        fileChooser.setDialogTitle(text("选择导出目录", "Choose Export Destination"));
        fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

        int flag = fileChooser.showOpenDialog(this);
        if (flag == JFileChooser.APPROVE_OPTION) {
            String absolutePath = fileChooser.getSelectedFile().getAbsolutePath();
            textField.setText(absolutePath);
            propertiesComponent.setValue(SAVE_PATH_KEY, absolutePath);
            updateDestinationPreview();
        }
    }

    private void updateDestinationPreview() {
        String path = normalizeDestinationPath(textField.getText());
        if (StringUtils.isBlank(path)) {
            destinationPreviewLabel.setText(text("尚未选择导出目录", "No export destination selected"));
        } else {
            destinationPreviewLabel.setText(text("将导出到：", "Export to: ") + path);
        }
    }

    private void onOK() {
        final String savePath = normalizeDestinationPath(textField.getText());
        if (StringUtils.isBlank(savePath)) {
            Messages.showErrorDialog(this, text("请先选择保存位置。", "Please choose a destination first."), text("导出到本地", "Export to Local"));
            return;
        }

        File destination = new File(savePath);
        if (destination.exists() && !destination.isDirectory()) {
            Messages.showErrorDialog(this, text("保存位置必须是目录。", "The destination must be a directory."), text("导出到本地", "Export to Local"));
            return;
        }
        if (!destination.exists() && !destination.mkdirs()) {
            Messages.showErrorDialog(this, text("无法创建保存目录。", "Could not create the destination directory."), text("导出到本地", "Export to Local"));
            return;
        }
        textField.setText(savePath);

        List<CheckableFileNode> selectedNodes = getCheckedNodes();
        if (selectedNodes.isEmpty()) {
            Messages.showErrorDialog(this, text("请至少勾选一个需要导出的文件或目录。", "Please select at least one file or folder to export."), text("导出到本地", "Export to Local"));
            return;
        }

        final boolean javaCheckBoxSelected = javaCheckBox.isSelected();
        final boolean classCheckBoxSelected = classCheckBox.isSelected();
        final SelectionStats selectedStats = getSelectionStats();
        debugLog("export start savePath=" + savePath
                + ", selectedNodes=" + selectedNodes.size()
                + ", javaSelected=" + javaCheckBoxSelected
                + ", classSelected=" + classCheckBoxSelected
                + ", projectName=" + getProjectName()
                + ", projectPath=" + getProjectPath()
                + ", os=" + System.getProperty("os.name"));

        setWorking(true);
        exportWorker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                exportSelectedNodes(selectedNodes, savePath, javaCheckBoxSelected, classCheckBoxSelected);
                return null;
            }

            @Override
            protected void done() {
                setWorking(false);
                try {
                    get();
                    propertiesComponent.setValue(SAVE_PATH_KEY, savePath);
                    Messages.showInfoMessage(Export2LocalPlusDialog.this, getSuccessMessage(selectedStats, savePath), text("导出到本地", "Export to Local"));
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showExportError(classCheckBoxSelected);
                } catch (ExecutionException e) {
                    showExportError(classCheckBoxSelected);
                }
            }
        };
        exportWorker.execute();
    }

    private void exportSelectedNodes(List<CheckableFileNode> selectedNodes, String savePath, boolean javaSelected, boolean classSelected) throws IOException {
        int failedCount = 0;
        int index = 0;
        for (CheckableFileNode node : selectedNodes) {
            index++;
            try {
                exportNode(node, savePath, javaSelected, classSelected);
            } catch (IOException e) {
                failedCount++;
                VirtualFile file = node.getFile();
                debugLog("export node failed index=" + index
                        + ", file=" + (file == null ? "" : file.getPath())
                        + ", error=" + e.getMessage());
            }
        }
        debugLog("export nodes finished total=" + selectedNodes.size() + ", failed=" + failedCount);
        if (failedCount == selectedNodes.size() && failedCount > 0) {
            throw new IOException("All selected nodes failed to export.");
        }
    }

    private void exportNode(CheckableFileNode node, String savePath, boolean javaSelected, boolean classSelected) throws IOException {
        VirtualFile file = node.getFile();
        if (file == null) {
            return;
        }

        String elementPath = file.getPath();
        String treePath = getExportRelativePath(node);
        if (StringUtils.isBlank(treePath)) {
            debugLog("skip blank export path file=" + elementPath);
            return;
        }

        if (isJavaSourcePath(elementPath)) {
            if (javaSelected) {
                String targetPath = appendLocalPath(savePath, treePath);
                debugLog("copy java source from=" + elementPath + ", to=" + targetPath);
                exportJavaSource(elementPath, targetPath);
            }
            if (classSelected) {
                String targetPath = appendLocalPath(savePath, toCompiledTreePath(treePath, "src/main/java"));
                debugLog("copy java class from=" + elementPath + ", to=" + targetPath);
                exportJavaClass(TARGET_PATH, elementPath, targetPath);
            }
            return;
        }

        if (isResourcePath(elementPath)) {
            if (classSelected) {
                String toResPath = appendLocalPath(savePath, toCompiledTreePath(treePath, "src/main/resources"));
                debugLog("copy resource classpath from=" + elementPath + ", to=" + toResPath);
                FileUtil.copyFileOrDir(new File(elementPath), new File(toResPath));
            }
            if (javaSelected) {
                String toResPath = appendLocalPath(savePath, treePath);
                debugLog("copy resource source from=" + elementPath + ", to=" + toResPath);
                FileUtil.copyFileOrDir(new File(elementPath), new File(toResPath));
            }
        } else {
            String targetPath = appendLocalPath(savePath, treePath);
            debugLog("copy normal from=" + elementPath + ", to=" + targetPath);
            FileUtil.copyFileOrDir(new File(elementPath), new File(targetPath));
        }
    }

    private void exportJavaClass(String targetPath, String elementPath, String packPath) throws IOException {
        String toTargetPath = StringUtils.replace(elementPath, SRC_PATH, targetPath);
        if (toTargetPath.endsWith(JAVA_SUFFIX)) {
            String classPath = StringUtils.substring(toTargetPath, 0, toTargetPath.lastIndexOf("/") + 1);
            final String className = StringUtils.substring(toTargetPath, toTargetPath.lastIndexOf("/") + 1, toTargetPath.lastIndexOf("."));
            String[] list = new File(classPath).list((dir, name) -> name.startsWith(className));
            if (list == null) {
                debugLog("skip missing compiled class path=" + classPath + ", javaFile=" + elementPath);
                return;
            }

            for (String cname : list) {
                File parent = new File(packPath).getParentFile();
                String localPath = parent == null ? cname : new File(parent, cname).getPath();
                try {
                    FileUtil.copyFileOrDir(new File(classPath + cname), new File(localPath));
                } catch (IOException e) {
                    debugLog("skip compiled class copy failed from=" + classPath + cname
                            + ", to=" + localPath
                            + ", error=" + e.getMessage());
                }
            }
        } else {
            File compiledSource = new File(toTargetPath);
            if (!compiledSource.exists()) {
                debugLog("skip missing compiled output from=" + toTargetPath + ", to=" + packPath);
                return;
            }
            FileUtil.copyFileOrDir(compiledSource, new File(packPath));
        }
    }

    private void exportJavaSource(String elementPath, String packPath) throws IOException {
        File srcFrom = new File(elementPath);
        File srcTo = new File(packPath);
        FileUtil.copyFileOrDir(srcFrom, srcTo);
    }

    private void onCancel() {
        if (exportWorker != null && !exportWorker.isDone()) {
            JOptionPane.showMessageDialog(this, text("正在导出，请稍候。", "Export is running. Please wait."), text("导出到本地", "Export to Local"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        dispose();
    }

    private void setWorking(boolean working) {
        progressBar.setVisible(working);
        statusLabel.setText(working ? text("正在导出...", "Exporting...") : text("准备就绪", "Ready"));
        buttonOK.setEnabled(!working);
        buttonCancel.setEnabled(!working);
        fileChooseBtn.setEnabled(!working);
        textField.setEnabled(!working);
        languageComboBox.setEnabled(!working);
        searchField.setEnabled(!working);
        previousMatchButton.setEnabled(!working && !searchMatches.isEmpty());
        nextMatchButton.setEnabled(!working && !searchMatches.isEmpty());
        clearSearchButton.setEnabled(!working);
        showPathsCheckBox.setEnabled(!working);
        selectAllButton.setEnabled(!working);
        clearSelectionButton.setEnabled(!working);
        selectMatchesButton.setEnabled(!working);
        javaCheckBox.setEnabled(!working);
        classCheckBox.setEnabled(!working);
        fileTree.setEnabled(!working);
        if (!working) {
            updateSelectionStatus();
        }
    }

    private void showExportError(boolean classCheckBoxSelected) {
        String errorMsg = text("导出失败。", "Export failed.");
        if (classCheckBoxSelected) {
            errorMsg += text(" 如果勾选了编译产物，请先构建项目后再试。", " If compiled classes are selected, build the project first and try again.");
        }
        Messages.showErrorDialog(this, errorMsg, text("导出到本地", "Export to Local"));
    }

    private String getSuccessMessage(SelectionStats stats, String savePath) {
        return text(
                "导出完成。\n已选择：文件夹 " + stats.folderCount + "，文件 " + stats.fileCount + "\n保存位置：" + savePath,
                "Export completed.\nSelected: " + plural(stats.folderCount, "folder", "folders") + ", " + plural(stats.fileCount, "file", "files") + "\nDestination: " + savePath
        );
    }

    private Color getSecondaryTextColor() {
        Color color = UIManager.getColor("Label.disabledForeground");
        return color == null ? Color.GRAY : color;
    }

    private Color getSeparatorColor() {
        Color color = UIManager.getColor("Separator.foreground");
        return color == null ? new Color(0xD9D9D9) : color;
    }

    private List<CheckableFileNode> getCheckedNodes() {
        List<CheckableFileNode> nodes = new ArrayList<>();
        collectCheckedNodes(treeRoot, nodes);
        return nodes;
    }

    private void collectCheckedNodes(CheckableFileNode node, List<CheckableFileNode> nodes) {
        if (node.getFile() != null && node.isChecked()) {
            nodes.add(node);
            return;
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            collectCheckedNodes((CheckableFileNode) node.getChildAt(i), nodes);
        }
    }

    private void toggleTreePath(TreePath path) {
        if (path == null) {
            return;
        }

        Object component = path.getLastPathComponent();
        if (!(component instanceof CheckableFileNode)) {
            return;
        }

        CheckableFileNode node = ((CheckableFileNode) component).getSourceNode();
        setCheckedRecursively(node, !node.isChecked());
        updateParentCheckedState(node);
        fileTree.repaint();
        updateSelectionStatus();
    }

    private void setCheckedRecursively(CheckableFileNode node, boolean checked) {
        node.setChecked(checked);
        for (int i = 0; i < node.getChildCount(); i++) {
            setCheckedRecursively((CheckableFileNode) node.getChildAt(i), checked);
        }
    }

    private void updateParentCheckedState(CheckableFileNode node) {
        CheckableFileNode parent = (CheckableFileNode) node.getParent();
        while (parent != null) {
            parent.setChecked(hasCheckedChild(parent) && allChildrenChecked(parent));
            parent = (CheckableFileNode) parent.getParent();
        }
    }

    private boolean allChildrenChecked(CheckableFileNode node) {
        for (int i = 0; i < node.getChildCount(); i++) {
            if (!((CheckableFileNode) node.getChildAt(i)).isChecked()) {
                return false;
            }
        }
        return node.getChildCount() > 0;
    }

    private boolean hasCheckedChild(CheckableFileNode node) {
        for (int i = 0; i < node.getChildCount(); i++) {
            if (((CheckableFileNode) node.getChildAt(i)).isChecked()) {
                return true;
            }
        }
        return false;
    }

    private void fireNodeChangedRecursively(CheckableFileNode node) {
        fileTree.repaint();
    }

    private void updateSelectionStatus() {
        SelectionStats stats = getSelectionStats();
        statusLabel.setText(text(
                "已选择：文件夹 " + stats.folderCount + "，文件 " + stats.fileCount,
                "Selected: " + plural(stats.folderCount, "folder", "folders") + ", " + plural(stats.fileCount, "file", "files")
        ));
    }

    private void updateSearchResults() {
        activeSearchQuery = normalizeSearchText(searchField.getText());
        searchMatches = new ArrayList<>();
        activeMatchIndex = -1;

        if (StringUtils.isBlank(activeSearchQuery)) {
            showFullFileTree();
            searchResultLabel.setText(text("输入关键字检索文件名或路径", "Search filenames or paths"));
            previousMatchButton.setEnabled(false);
            nextMatchButton.setEnabled(false);
            return;
        }

        CheckableFileNode filteredRoot = createFilteredTreeRoot();
        fileTreeModel.setRoot(filteredRoot);
        if (searchMatches.isEmpty()) {
            searchResultLabel.setText(text("未找到匹配项", "No matches"));
            previousMatchButton.setEnabled(false);
            nextMatchButton.setEnabled(false);
            fileTree.clearSelection();
        } else {
            activeMatchIndex = 0;
            searchResultLabel.setText("1 / " + searchMatches.size());
            previousMatchButton.setEnabled(searchMatches.size() > 1);
            nextMatchButton.setEnabled(searchMatches.size() > 1);
            revealMatch(activeMatchIndex);
        }
        expandAllVisibleRows();
        fileTree.repaint();
    }

    private void showFullFileTree() {
        if (fileTreeModel.getRoot() != treeRoot) {
            fileTreeModel.setRoot(treeRoot);
        }
        expandInitialTreeState(fileTree);
        fileTree.clearSelection();
        fileTree.repaint();
    }

    private CheckableFileNode createFilteredTreeRoot() {
        CheckableFileNode filteredRoot = createFilteredTreeNode(treeRoot, null);
        return filteredRoot == null ? new CheckableFileNode(null, "Selected roots", true) : filteredRoot;
    }

    private CheckableFileNode createFilteredTreeNode(CheckableFileNode sourceNode, TreePath parentPath) {
        CheckableFileNode displayNode = CheckableFileNode.createDisplayNode(sourceNode);
        TreePath displayPath = parentPath == null ? new TreePath(displayNode) : parentPath.pathByAddingChild(displayNode);

        for (int i = 0; i < sourceNode.getChildCount(); i++) {
            CheckableFileNode child = (CheckableFileNode) sourceNode.getChildAt(i);
            CheckableFileNode displayChild = createFilteredTreeNode(child, displayPath);
            if (displayChild != null) {
                displayNode.add(displayChild);
            }
        }

        boolean selfMatched = sourceNode.getFile() != null && isSearchMatch(sourceNode);
        if (selfMatched) {
            searchMatches.add(displayPath);
        }
        if (sourceNode == treeRoot || selfMatched || displayNode.getChildCount() > 0) {
            return displayNode;
        }
        return null;
    }

    private boolean isSearchMatch(CheckableFileNode node) {
        if (StringUtils.isBlank(activeSearchQuery)) {
            return false;
        }
        VirtualFile file = node.getFile();
        if (file == null) {
            return false;
        }
        String searchableText = file.getName() + " " + file.getPath();
        return normalizeSearchText(searchableText).contains(activeSearchQuery);
    }

    private void selectRelativeMatch(int direction) {
        if (searchMatches.isEmpty()) {
            return;
        }
        activeMatchIndex = (activeMatchIndex + direction + searchMatches.size()) % searchMatches.size();
        searchResultLabel.setText((activeMatchIndex + 1) + " / " + searchMatches.size());
        revealMatch(activeMatchIndex);
        fileTree.repaint();
    }

    private void selectSearchMatches() {
        if (StringUtils.isBlank(activeSearchQuery)) {
            Messages.showInfoMessage(this, text("请先输入检索内容。", "Enter search text first."), text("导出范围", "Export Scope"));
            return;
        }
        if (searchMatches.isEmpty()) {
            Messages.showInfoMessage(this, text("当前没有匹配项可勾选。", "There are no matches to select."), text("导出范围", "Export Scope"));
            return;
        }

        setCheckedRecursively(treeRoot, false);
        for (TreePath path : searchMatches) {
            Object component = path.getLastPathComponent();
            if (component instanceof CheckableFileNode) {
                CheckableFileNode node = (CheckableFileNode) component;
                CheckableFileNode sourceNode = node.getSourceNode();
                setCheckedRecursively(sourceNode, true);
                updateParentCheckedState(sourceNode);
            }
        }
        fileTree.repaint();
        updateSelectionStatus();
    }

    private void revealMatch(int index) {
        TreePath path = searchMatches.get(index);
        fileTree.expandPath(path.getParentPath());
        fileTree.setSelectionPath(path);
        fileTree.scrollPathToVisible(path);
        if (fileTreeScrollPane != null) {
            fileTreeScrollPane.getHorizontalScrollBar().setValue(0);
        }
    }

    private void refreshTreeDisplay() {
        fileTreeModel.reload();
        if (StringUtils.isBlank(activeSearchQuery)) {
            expandInitialTreeState(fileTree);
        } else {
            expandAllVisibleRows();
        }
        fileTree.repaint();
    }

    private String normalizeDestinationPath(String value) {
        String path = StringUtils.defaultString(value).trim();
        if (StringUtils.isBlank(path)) {
            return "";
        }
        if ((path.startsWith("\"") && path.endsWith("\"")) || (path.startsWith("'") && path.endsWith("'"))) {
            path = path.substring(1, path.length() - 1).trim();
        }
        if (path.startsWith("file:")) {
            try {
                path = new File(new URI(path)).getPath();
            } catch (IllegalArgumentException | URISyntaxException ignored) {
                path = path.replaceFirst("^file:/+", "");
            }
        }
        path = expandWindowsEnvironmentVariables(path);
        if (path.startsWith("~/") || path.startsWith("~\\") || path.equals("~")) {
            path = System.getProperty("user.home") + path.substring(1);
        }
        return path;
    }

    private String expandWindowsEnvironmentVariables(String path) {
        int start = path.indexOf('%');
        while (start >= 0) {
            int end = path.indexOf('%', start + 1);
            if (end < 0) {
                break;
            }
            String key = path.substring(start + 1, end);
            String value = System.getenv(key);
            if (value != null) {
                path = path.substring(0, start) + value + path.substring(end + 1);
                start = path.indexOf('%', start + value.length());
            } else {
                start = path.indexOf('%', end + 1);
            }
        }
        return path;
    }

    private String appendLocalPath(String basePath, String relativePath) {
        String path = StringUtils.defaultString(relativePath).replace('/', File.separatorChar).replace('\\', File.separatorChar);
        while (path.startsWith(File.separator)) {
            path = path.substring(1);
        }
        return new File(basePath, path).getPath();
    }

    @SuppressWarnings("deprecation")
    private String getExportRelativePath(CheckableFileNode node) {
        VirtualFile file = node.getFile();
        String projectPath = getProjectPath();
        String projectName = getProjectName();
        if (file != null && StringUtils.isNotBlank(projectPath)) {
            String filePath = normalizeVirtualPath(file.getPath());
            String normalizedProjectPath = normalizeVirtualPath(projectPath);
            boolean projectMatched = isSameOrUnderPath(filePath, normalizedProjectPath);
            debugLog("relative path check rawFile=" + file.getPath()
                    + ", rawProject=" + projectPath
                    + ", normalizedFile=" + filePath
                    + ", normalizedProject=" + normalizedProjectPath
                    + ", fileKey=" + getPathCompareKey(filePath)
                    + ", projectKey=" + getPathCompareKey(normalizedProjectPath)
                    + ", matched=" + projectMatched
                    + ", projectName=" + projectName);
            if (projectMatched) {
                String relativePath = filePath.length() == normalizedProjectPath.length()
                        ? ""
                        : filePath.substring(normalizedProjectPath.length() + 1);
                String exportPath = StringUtils.isBlank(relativePath)
                        ? projectName
                        : projectName + "/" + relativePath;
                debugLog("relative path result=" + exportPath);
                return exportPath;
            }

            String projectParentPath = getParentVirtualPath(normalizedProjectPath);
            boolean projectParentMatched = isSameOrUnderPath(filePath, projectParentPath);
            debugLog("relative path parent check parentProject=" + projectParentPath
                    + ", parentKey=" + getPathCompareKey(projectParentPath)
                    + ", matched=" + projectParentMatched);
            if (projectParentMatched) {
                String relativePath = filePath.length() == projectParentPath.length()
                        ? ""
                        : filePath.substring(projectParentPath.length() + 1);
                String exportPath = ensureProjectNamePrefix(relativePath);
                debugLog("relative path parent result=" + exportPath);
                return exportPath;
            }
        }
        String fallbackPath = ensureProjectNamePrefix(getTreeRelativePath(node));
        debugLog("relative path fallback treePath=" + fallbackPath
                + ", file=" + (file == null ? "" : file.getPath())
                + ", projectPath=" + projectPath);
        return fallbackPath;
    }

    @SuppressWarnings("deprecation")
    private String getProjectPath() {
        if (event.getProject() == null) {
            return "";
        }
        String basePath = event.getProject().getBasePath();
        if (StringUtils.isNotBlank(basePath)) {
            return basePath;
        }
        VirtualFile baseDir = event.getProject().getBaseDir();
        return baseDir == null ? "" : baseDir.getPath();
    }

    @SuppressWarnings("deprecation")
    private String getProjectName() {
        if (event.getProject() == null) {
            return "";
        }
        String projectPath = getProjectPath();
        if (StringUtils.isNotBlank(projectPath)) {
            String normalizedProjectPath = normalizeVirtualPath(projectPath);
            int nameStart = normalizedProjectPath.lastIndexOf('/');
            String name = nameStart < 0 ? normalizedProjectPath : normalizedProjectPath.substring(nameStart + 1);
            if (StringUtils.isNotBlank(name)) {
                return name;
            }
        }
        VirtualFile baseDir = event.getProject().getBaseDir();
        return baseDir == null ? event.getProject().getName() : baseDir.getName();
    }

    private String getParentVirtualPath(String path) {
        String normalized = normalizeVirtualPath(path);
        int separatorIndex = normalized.lastIndexOf('/');
        if (separatorIndex <= 0) {
            return "";
        }
        if (separatorIndex == 2 && normalized.matches("^[A-Za-z]:/.*")) {
            return normalized.substring(0, separatorIndex + 1);
        }
        return normalized.substring(0, separatorIndex);
    }

    private String ensureProjectNamePrefix(String relativePath) {
        String projectName = getProjectName();
        String path = StringUtils.defaultString(relativePath);
        if (StringUtils.isBlank(projectName) || StringUtils.isBlank(path)) {
            return path;
        }

        String normalizedPath = path.replace('\\', '/');
        String pathKey = isWindowsOs() ? normalizedPath.toLowerCase(Locale.ROOT) : normalizedPath;
        String projectNameKey = isWindowsOs() ? projectName.toLowerCase(Locale.ROOT) : projectName;
        if (pathKey.equals(projectNameKey) || pathKey.startsWith(projectNameKey + "/")) {
            return path;
        }
        return projectName + "/" + normalizedPath;
    }

    private String normalizeVirtualPath(String path) {
        String normalized = StringUtils.defaultString(path).replace('\\', '/').trim();
        if (normalized.startsWith("file://")) {
            normalized = normalized.substring("file://".length());
        }
        if (normalized.matches("^/[A-Za-z]:/.*")) {
            normalized = normalized.substring(1);
        }
        while (normalized.length() > 1 && normalized.endsWith("/") && !normalized.matches("^[A-Za-z]:/$")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private boolean isSameOrUnderPath(String path, String parentPath) {
        if (StringUtils.isBlank(path) || StringUtils.isBlank(parentPath)) {
            return false;
        }
        String pathKey = getPathCompareKey(path);
        String parentKey = getPathCompareKey(parentPath);
        return pathKey.equals(parentKey) || pathKey.startsWith(parentKey + "/");
    }

    private String getPathCompareKey(String path) {
        String normalized = normalizeVirtualPath(path);
        if (isWindowsPath(normalized) || isWindowsOs()) {
            return normalized.toLowerCase(Locale.ROOT);
        }
        return normalized;
    }

    private boolean isWindowsPath(String path) {
        return path.matches("^[A-Za-z]:/.*") || path.startsWith("//");
    }

    private boolean isWindowsOs() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private void debugLog(String message) {
        if (!propertiesComponent.getBoolean(SAVE_DEBUG_LOG_KEY, false)) {
            return;
        }

        File logFile = new File(PathManager.getLogPath(), DEBUG_LOG_FILE_NAME);
        File parent = logFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return;
        }

        try (FileWriter writer = new FileWriter(logFile, true)) {
            writer.write(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date()));
            writer.write(" [export2LocalPlus] ");
            writer.write(message);
            writer.write(System.lineSeparator());
        } catch (IOException ignored) {
        }
    }

    private String getTreeRelativePath(CheckableFileNode node) {
        List<String> names = new ArrayList<>();
        CheckableFileNode current = node;
        while (current != null && current != treeRoot) {
            VirtualFile file = current.getFile();
            names.add(0, file == null ? current.toString() : file.getName());
            current = (CheckableFileNode) current.getParent();
        }
        return StringUtils.join(names, "/");
    }

    private boolean isJavaSourcePath(String path) {
        return isPathUnder(path, SRC_PATH);
    }

    private boolean isResourcePath(String path) {
        return isPathUnder(path, RES_PATH);
    }

    private boolean isPathUnder(String path, String parentPath) {
        return path.endsWith(parentPath) || path.contains(parentPath + "/");
    }

    private String toCompiledTreePath(String treePath, String sourceFolder) {
        int sourceFolderIndex = treePath.indexOf(sourceFolder);
        if (sourceFolderIndex < 0) {
            return treePath;
        }
        return treePath.substring(0, sourceFolderIndex)
                + "target/classes"
                + treePath.substring(sourceFolderIndex + sourceFolder.length());
    }

    private void expandAllVisibleRows() {
        for (int i = 0; i < fileTree.getRowCount(); i++) {
            fileTree.expandRow(i);
        }
    }

    private boolean isActiveMatch(CheckableFileNode node) {
        if (activeMatchIndex < 0 || activeMatchIndex >= searchMatches.size()) {
            return false;
        }
        Object activeNode = searchMatches.get(activeMatchIndex).getLastPathComponent();
        return activeNode == node;
    }

    private static String normalizeSearchText(String value) {
        return StringUtils.defaultString(value).trim().toLowerCase(Locale.ROOT);
    }

    private SelectionStats getSelectionStats() {
        SelectionStats stats = new SelectionStats();
        collectSelectionStats(treeRoot, stats);
        return stats;
    }

    private void collectSelectionStats(CheckableFileNode node, SelectionStats stats) {
        VirtualFile file = node.getFile();
        if (file != null && node.isChecked()) {
            if (file.isDirectory()) {
                stats.folderCount++;
            } else {
                stats.fileCount++;
            }
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            collectSelectionStats((CheckableFileNode) node.getChildAt(i), stats);
        }
    }

    private String text(String zh, String en) {
        return language == Language.ZH ? zh : en;
    }

    private String plural(int count, String singular, String plural) {
        return count + " " + (count == 1 ? singular : plural);
    }

    private static final Comparator<VirtualFile> FILE_COMPARATOR = (first, second) -> {
        if (first.isDirectory() != second.isDirectory()) {
            return first.isDirectory() ? -1 : 1;
        }
        return first.getName().compareToIgnoreCase(second.getName());
    };

    private enum Language {
        ZH("zh"),
        EN("en");

        private final String code;

        Language(String code) {
            this.code = code;
        }

        private static Language fromCode(String code) {
            return EN.code.equals(code) ? EN : ZH;
        }
    }

    private static class SelectionStats {
        private int folderCount;
        private int fileCount;
    }

    private static class CheckableFileNode extends DefaultMutableTreeNode {
        private final VirtualFile file;
        private final String text;
        private final CheckableFileNode sourceNode;
        private boolean checked;

        CheckableFileNode(VirtualFile file, String text, boolean checked) {
            super(file);
            this.file = file;
            this.text = text;
            this.checked = checked;
            this.sourceNode = null;
        }

        private CheckableFileNode(CheckableFileNode sourceNode) {
            super(sourceNode.getFile());
            this.file = sourceNode.getFile();
            this.text = sourceNode.toString();
            this.checked = false;
            this.sourceNode = sourceNode.getSourceNode();
        }

        static CheckableFileNode createDisplayNode(CheckableFileNode sourceNode) {
            return new CheckableFileNode(sourceNode);
        }

        CheckableFileNode getSourceNode() {
            return sourceNode == null ? this : sourceNode;
        }

        VirtualFile getFile() {
            return getSourceNode().file;
        }

        boolean isChecked() {
            return getSourceNode().checked;
        }

        void setChecked(boolean checked) {
            getSourceNode().checked = checked;
        }

        @Override
        public String toString() {
            return getSourceNode().text;
        }
    }

    private class CheckableFileTreeRenderer extends JPanel implements javax.swing.tree.TreeCellRenderer {
        private final JCheckBox checkBox = new JCheckBox();
        private final DefaultTreeCellRenderer label = new DefaultTreeCellRenderer();

        CheckableFileTreeRenderer() {
            super(new BorderLayout(6, 0));
            setOpaque(true);
            checkBox.setOpaque(false);
            checkBox.setPreferredSize(new Dimension(22, 22));
            checkBox.setMinimumSize(new Dimension(22, 22));
            label.setOpaque(false);
            label.setBorder(JBUI.Borders.empty(3, 2));
            add(checkBox, BorderLayout.WEST);
            add(label, BorderLayout.CENTER);
        }

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus) {
            boolean highlighted = value instanceof CheckableFileNode
                    && (isActiveMatch((CheckableFileNode) value) || selected);
            Component renderer = label.getTreeCellRendererComponent(tree, value, highlighted, expanded, leaf, row, hasFocus);
            if (renderer instanceof JLabel && value instanceof CheckableFileNode) {
                CheckableFileNode node = (CheckableFileNode) value;
                JLabel rendererLabel = (JLabel) renderer;
                VirtualFile file = node.getFile();
                rendererLabel.setIcon(file == null ? null : getNodeIcon(file));
                rendererLabel.setText(file == null ? node.toString() : createNodeText(file, highlighted || selected));
                checkBox.setSelected(node.isChecked());
            }

            checkBox.setEnabled(tree.isEnabled());
            Color background = tree.getBackground();
            if (value instanceof CheckableFileNode && isActiveMatch((CheckableFileNode) value)) {
                background = getTreeSelectionBackground(tree);
            } else if (value instanceof CheckableFileNode && isSearchMatch((CheckableFileNode) value)) {
                background = getSearchMatchBackground(tree);
            } else if (selected) {
                background = getTreeSelectionBackground(tree);
            }
            setBackground(background);
            return this;
        }

        private Icon getNodeIcon(VirtualFile file) {
            if (file.isDirectory()) {
                return AllIcons.Nodes.Folder;
            }

            Icon icon = file.getFileType().getIcon();
            return icon == null ? AllIcons.FileTypes.Any_type : icon;
        }

        private String createNodeText(VirtualFile file, boolean selected) {
            String name = escapeHtml(file.getName());
            String text = file.isDirectory() ? "<b>" + name + "</b>" : name;
            if (!showPathsCheckBox.isSelected()) {
                return "<html>" + text + "</html>";
            }

            String path = "<font color=\"" + toHtmlColor(getPathTextColor(selected)) + "\">"
                    + escapeHtml(file.getPath())
                    + "</font>";
            if (file.isDirectory()) {
                return "<html><b>" + name + "</b>&nbsp;&nbsp;" + path + "</html>";
            }
            return "<html>" + name + "&nbsp;&nbsp;" + path + "</html>";
        }

        private Color getPathTextColor(boolean selected) {
            if (selected) {
                Color color = label.getTextSelectionColor();
                if (color == null) {
                    color = UIManager.getColor("Tree.selectionForeground");
                }
                return color == null ? label.getForeground() : color;
            }

            Color color = getSecondaryTextColor();
            return color == null ? label.getForeground() : color;
        }

        private String toHtmlColor(Color color) {
            if (color == null) {
                return "#808080";
            }
            String rgb = Integer.toHexString(color.getRGB() & 0xFFFFFF);
            while (rgb.length() < 6) {
                rgb = "0" + rgb;
            }
            return "#" + rgb;
        }

        private Color getTreeSelectionBackground(JTree tree) {
            Color color = label.getBackgroundSelectionColor();
            if (color == null) {
                color = UIManager.getColor("Tree.selectionBackground");
            }
            return color == null ? tree.getBackground() : color;
        }

        private Color getSearchMatchBackground(JTree tree) {
            Color color = UIManager.getColor("SearchMatch.startBackground");
            if (color == null) {
                color = UIManager.getColor("SearchResult.background");
            }
            if (color == null) {
                color = UIManager.getColor("TextField.selectionBackground");
            }
            return color == null ? tree.getBackground() : color;
        }

        private String escapeHtml(String value) {
            return StringUtils.defaultString(value)
                    .replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;");
        }
    }
}
