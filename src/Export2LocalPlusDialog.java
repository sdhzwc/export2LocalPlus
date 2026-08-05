import com.intellij.icons.AllIcons;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.LangDataKeys;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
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
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public class Export2LocalPlusDialog extends JDialog {

    public static final String JAVA_SUFFIX = ".java";
    private static final String TARGET_PATH = "/target/classes";
    private static final String SRC_PATH = "/src/main/java";
    private static final String RES_PATH = "/src/main/resources";
    private static final String SAVE_PATH_KEY = "export2LocalPlus_path";
    private static final String SAVE_LANGUAGE_KEY = "export2LocalPlus_language";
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

        textField.setEditable(false);
        textField.setText(StringUtils.defaultString(propertiesComponent.getValue(SAVE_PATH_KEY)));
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

        addLabel(panel, destinationLabel, 1);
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
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        label.setForeground(getSecondaryTextColor());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.insets = new Insets(topAligned ? 10 : 14, 0, 0, 18);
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
        expandTreeRows(tree, 3);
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
        showPathsCheckBox.setSelected(false);
        showPathsCheckBox.addActionListener(e -> fileTree.repaint());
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

    private void expandTreeRows(JTree tree, int maxRows) {
        for (int i = 0; i < tree.getRowCount() && i < maxRows; i++) {
            tree.expandRow(i);
        }
    }

    private void chooseSavePath() {
        String savedPath = textField.getText();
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
        String path = textField.getText();
        if (StringUtils.isBlank(path)) {
            destinationPreviewLabel.setText(text("尚未选择导出目录", "No export destination selected"));
        } else {
            destinationPreviewLabel.setText(text("将导出到：", "Export to: ") + path);
        }
    }

    private void onOK() {
        if (StringUtils.isBlank(textField.getText())) {
            Messages.showErrorDialog(this, text("请先选择保存位置。", "Please choose a destination first."), text("导出到本地", "Export to Local"));
            return;
        }

        VirtualFile[] selectedFiles = getCheckedFiles();
        if (selectedFiles.length == 0) {
            Messages.showErrorDialog(this, text("请至少勾选一个需要导出的文件或目录。", "Please select at least one file or folder to export."), text("导出到本地", "Export to Local"));
            return;
        }

        final boolean javaCheckBoxSelected = javaCheckBox.isSelected();
        final boolean classCheckBoxSelected = classCheckBox.isSelected();
        final String savePath = textField.getText();
        final SelectionStats selectedStats = getSelectionStats();

        setWorking(true);
        exportWorker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                exportSelectedFiles(selectedFiles, savePath, javaCheckBoxSelected, classCheckBoxSelected);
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

    private void exportSelectedFiles(VirtualFile[] selectedFiles, String savePath, boolean javaSelected, boolean classSelected) throws IOException {
        ModuleManager moduleManager = ModuleManager.getInstance(event.getProject());
        Module[] modules = moduleManager.getModules();
        int moduleSize = modules.length;

        for (Module module : modules) {
            String projectName = module.getProject().getName();
            String moduleName = module.getName();
            if (moduleSize > 1 && projectName.equals(moduleName)) {
                continue;
            }

            String srcPath = moduleName + SRC_PATH;
            String resPath = moduleName + RES_PATH;
            String exportPath = savePath + "/" + moduleName;

            for (VirtualFile element : selectedFiles) {
                String elementPath = element.getPath();
                if (elementPath.indexOf(moduleName) == -1) {
                    continue;
                }

                exportElement(elementPath, moduleName, srcPath, resPath, exportPath, javaSelected, classSelected);
            }
        }
    }

    private void exportElement(String elementPath, String moduleName, String srcPath, String resPath, String exportPath, boolean javaSelected, boolean classSelected) throws IOException {
        int srcPathPos = elementPath.indexOf(srcPath);
        if (srcPathPos != -1) {
            String packPath = StringUtils.substring(elementPath, srcPathPos + srcPath.length() + 1);
            if (javaSelected) {
                exportJavaSource(elementPath, exportPath + "/src/main/java/" + packPath);
            }
            if (classSelected) {
                exportJavaClass(TARGET_PATH, elementPath, exportPath + TARGET_PATH + "/" + packPath);
            }
            return;
        }

        int resPathPos = elementPath.indexOf(resPath);
        String packPath = StringUtils.substring(elementPath, elementPath.indexOf(moduleName) + moduleName.length() + 1);
        String toResPath = exportPath + "/" + packPath;
        if (resPathPos != -1) {
            if (classSelected) {
                toResPath = (exportPath + "/" + packPath).replace(resPath.replace(moduleName, ""), TARGET_PATH);
                FileUtil.copyFileOrDir(new File(elementPath), new File(toResPath));
            }
            if (javaSelected) {
                toResPath = exportPath + "/" + packPath;
                FileUtil.copyFileOrDir(new File(elementPath), new File(toResPath));
            }
        } else {
            FileUtil.copyFileOrDir(new File(elementPath), new File(toResPath));
        }
    }

    private void exportJavaClass(String targetPath, String elementPath, String packPath) throws IOException {
        String toTargetPath = StringUtils.replace(elementPath, SRC_PATH, targetPath);
        if (toTargetPath.endsWith(JAVA_SUFFIX)) {
            String classPath = StringUtils.substring(toTargetPath, 0, toTargetPath.lastIndexOf("/") + 1);
            final String className = StringUtils.substring(toTargetPath, toTargetPath.lastIndexOf("/") + 1, toTargetPath.lastIndexOf("."));
            String[] list = new File(classPath).list((dir, name) -> name.startsWith(className));
            if (list == null) {
                throw new IOException("Compiled class path does not exist: " + classPath);
            }

            for (String cname : list) {
                String localPath = StringUtils.substring(packPath, 0, packPath.lastIndexOf("/") + 1) + cname;
                FileUtil.copyFileOrDir(new File(classPath + cname), new File(localPath));
            }
        } else {
            FileUtil.copyFileOrDir(new File(toTargetPath), new File(packPath));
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

    private VirtualFile[] getCheckedFiles() {
        List<VirtualFile> files = new ArrayList<>();
        collectCheckedFiles(treeRoot, files);
        return files.toArray(new VirtualFile[0]);
    }

    private void collectCheckedFiles(CheckableFileNode node, List<VirtualFile> files) {
        if (node.getFile() != null && node.isChecked()) {
            files.add(node.getFile());
            return;
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            collectCheckedFiles((CheckableFileNode) node.getChildAt(i), files);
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

        CheckableFileNode node = (CheckableFileNode) component;
        setCheckedRecursively(node, !node.isChecked());
        updateParentCheckedState(node);
        fireNodeChangedRecursively(node);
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
            fileTreeModel.nodeChanged(parent);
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
        fileTreeModel.nodeChanged(node);
        for (int i = 0; i < node.getChildCount(); i++) {
            fireNodeChangedRecursively((CheckableFileNode) node.getChildAt(i));
        }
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
            searchResultLabel.setText(text("输入关键字检索文件名或路径", "Search filenames or paths"));
            previousMatchButton.setEnabled(false);
            nextMatchButton.setEnabled(false);
            fileTree.repaint();
            return;
        }

        collectSearchMatches(treeRoot, new TreePath(treeRoot), searchMatches);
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
        fileTree.repaint();
    }

    private void collectSearchMatches(CheckableFileNode node, TreePath path, List<TreePath> matches) {
        if (node.getFile() != null && isSearchMatch(node)) {
            matches.add(path);
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            CheckableFileNode child = (CheckableFileNode) node.getChildAt(i);
            collectSearchMatches(child, path.pathByAddingChild(child), matches);
        }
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
                setCheckedRecursively(node, true);
                updateParentCheckedState(node);
            }
        }
        fireNodeChangedRecursively(treeRoot);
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
        private boolean checked;

        CheckableFileNode(VirtualFile file, String text, boolean checked) {
            super(file);
            this.file = file;
            this.text = text;
            this.checked = checked;
        }

        VirtualFile getFile() {
            return file;
        }

        boolean isChecked() {
            return checked;
        }

        void setChecked(boolean checked) {
            this.checked = checked;
        }

        @Override
        public String toString() {
            return text;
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
