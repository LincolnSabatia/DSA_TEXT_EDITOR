package org.example;

import com.formdev.flatlaf.FlatLightLaf;
import org.example.dsa.DoubleLinkedList;
import org.example.dsa.Rope;

import javax.swing.*;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SwingTextEditorUI extends JFrame {
//    private static StringBuilder stringBuilder = new StringBuilder();
    private final JTabbedPane tabbedPane;
    private final JTextField searchField, replaceField;
    private final JCheckBox regexCheck, scopeAllCheck;
    private final JButton undoButton, redoButton, findButton, replaceButton, replaceAllButton;
    private final static DoubleLinkedList doubleLinkedList  = new DoubleLinkedList();
    private   static  int index = -1;
    private int tabCounter = 1;

    public SwingTextEditorUI() {
        super("DSA Text Editor");

        // ===== Modern Look =====
        FlatLightLaf.setup();
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("TabbedPane.showTabSeparators", true);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(950, 720);
        setLocationRelativeTo(null);

        tabbedPane = new JTabbedPane(JTabbedPane.TOP);
        tabbedPane.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        tabbedPane.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5)); // Adds spacing around tabs
        add(tabbedPane, BorderLayout.CENTER);

        // ===== Toolbar =====
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        toolBar.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        undoButton = new JButton("⮪ Undo");
        redoButton = new JButton("⮫ Redo");
        undoButton.addActionListener(e -> performUndo());
        redoButton.addActionListener(e -> performRedo());

        JButton newTabButton = new JButton("🗋 New");
        JButton openButton = new JButton("📂 Open");
        JButton saveButton = new JButton("💾 Save");
        JButton closeButton = new JButton("✖ Close");

        newTabButton.addActionListener(e -> addNewTab(null));

        tabbedPane.addChangeListener(e -> {
            int idx = tabbedPane.getSelectedIndex();
            if (idx >= 0 && idx < doubleLinkedList.size()) {
                EditorTab currentEditor = getCurrentEditor();
                if (currentEditor != null) {
                    currentEditor.rope = doubleLinkedList.get(idx);
                    SwingTextEditorUI.index = idx; // update static tracker
                    System.out.println("Switched to tab index: " + idx + ", rope length: " + currentEditor.rope.length());
                }
            }
        });

        openButton.addActionListener(e -> openFileAction());
        saveButton.addActionListener(e -> saveCurrentTab(false));
        closeButton.addActionListener(e -> closeCurrentTab());

        toolBar.add(newTabButton);
        toolBar.add(openButton);
        toolBar.add(saveButton);
        toolBar.addSeparator(new Dimension(10, 0));
        toolBar.add(undoButton);
        toolBar.add(redoButton);
        toolBar.addSeparator(new Dimension(10, 0));
        toolBar.add(closeButton);
        add(toolBar, BorderLayout.NORTH);

        // ===== Search Panel =====
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchField = new JTextField(15);
        replaceField = new JTextField(15);
        regexCheck = new JCheckBox("Regex");
        scopeAllCheck = new JCheckBox("Search All Tabs");

        findButton = new JButton("Find");
        replaceButton = new JButton("Replace");
        replaceAllButton = new JButton("Replace All");

        findButton.addActionListener(e -> findNext());
        replaceButton.addActionListener(e -> replaceCurrent());
        replaceAllButton.addActionListener(e -> replaceAll());

        searchPanel.add(new JLabel("Find:"));
        searchPanel.add(searchField);
        searchPanel.add(findButton);
        searchPanel.add(new JLabel("Replace:"));
        searchPanel.add(replaceField);
        searchPanel.add(replaceButton);
        searchPanel.add(replaceAllButton);
        searchPanel.add(regexCheck);
        searchPanel.add(scopeAllCheck);
        add(searchPanel, BorderLayout.SOUTH);

        // ===== Menu =====
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("File");
        JMenu editMenu = new JMenu("Edit");

        JMenuItem saveAsItem = new JMenuItem("Save As");
        saveAsItem.addActionListener(e -> saveCurrentTab(true));

        fileMenu.add(saveAsItem);
        editMenu.add(new JMenuItem("Preferences"));

        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        setJMenuBar(menuBar);

        // ===== Shortcuts =====
        setupShortcuts();

        // ===== Start with one tab =====
        addNewTab(null);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                confirmCloseAllTabs();
            }
        });
    }
    private void showSearchDialog() {
        JDialog searchDialog = new JDialog(this, "Find", false);
        searchDialog.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));

        JTextField searchBox = new JTextField(20);
        JCheckBox regexBox = new JCheckBox("Regex");
        JButton findNextBtn = new JButton("Find Next");
        JButton closeBtn = new JButton("Close");

        searchDialog.add(new JLabel("Find what:"));
        searchDialog.add(searchBox);
        searchDialog.add(findNextBtn);
        searchDialog.add(regexBox);
        searchDialog.add(closeBtn);

        // Attach action
        findNextBtn.addActionListener(e -> {
            EditorTab editor = getCurrentEditor();
            if (editor != null)
                editor.highlightSearch(searchBox.getText(), regexBox.isSelected());
        });

        closeBtn.addActionListener(e -> searchDialog.dispose());

        searchDialog.setSize(400, 130);
        searchDialog.setLocationRelativeTo(this);
        searchDialog.setVisible(true);
    }


    private void setupShortcuts() {
        InputMap im = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = rootPane.getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "undo");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), "redo");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK), "save");
        am.put("undo", new AbstractAction() { public void actionPerformed(ActionEvent e) { performUndo(); }});
        am.put("redo", new AbstractAction() { public void actionPerformed(ActionEvent e) { performRedo(); }});
        am.put("save", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                saveCurrentTab(false);
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "showFind");
        am.put("showFind", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                showSearchDialog();
            }
        });


    }

private void addNewTab(File file) {
    EditorTab editor = new EditorTab(file);
    doubleLinkedList.append(editor.getRope());
    JScrollPane scrollPane = new JScrollPane(editor.textPane);
    scrollPane.putClientProperty("editorTab", editor);

    // Create tab title panel (label + close button)
    JPanel tabTitlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
    tabTitlePanel.setOpaque(false);


    String title;
    if (file != null) {
        title = file.getName(); // Use filename if opened from disk
    } else {
        title = "Tab " + tabCounter++; // Auto-number new tabs
    }

    JLabel titleLabel = new JLabel(title);
    JButton closeButton = new JButton("✖");
    closeButton.setMargin(new Insets(0, 4, 0, 4));
    closeButton.setBorderPainted(false);
    closeButton.setFocusPainted(false);
    closeButton.setContentAreaFilled(false);
    closeButton.setToolTipText("Close Tab");

    closeButton.addActionListener(e -> {
        int idx = tabbedPane.indexOfComponent(scrollPane);
        if (idx >= 0) {
            tabbedPane.setSelectedIndex(idx);
            closeCurrentTab();
        }
    });

    tabTitlePanel.add(titleLabel);
    tabTitlePanel.add(closeButton);

    tabbedPane.addTab(editor.getDisplayName(), scrollPane);
    int index = tabbedPane.indexOfComponent(scrollPane);
    tabbedPane.setTabComponentAt(index, tabTitlePanel);
    tabbedPane.setSelectedIndex(index);
}


    private void openFileAction() {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            addNewTab(f);
        }
    }

    private EditorTab getCurrentEditor() {
        JScrollPane sp = (JScrollPane) tabbedPane.getSelectedComponent();
        if (sp == null) return null;
        return (EditorTab) sp.getClientProperty("editorTab");
    }

    private void saveCurrentTab(boolean saveAs) {
        EditorTab editor = getCurrentEditor();
        if (editor != null && editor.save(saveAs)) {
            int idx = tabbedPane.getSelectedIndex();
            JScrollPane sp = (JScrollPane) tabbedPane.getComponentAt(idx);

            // Update stored title panel
            JPanel tabPanel = (JPanel) tabbedPane.getTabComponentAt(idx);
            if (tabPanel != null) {
                for (Component comp : tabPanel.getComponents()) {
                    if (comp instanceof JLabel label) {
                        label.setText(editor.getDisplayName());
                    }
                }
            }

            // Also update the underlying title (for reference)
            tabbedPane.setTitleAt(idx, editor.getDisplayName());
        }
    }


    private void closeCurrentTab() {
        int idx = tabbedPane.getSelectedIndex();
        if (idx >= 0) {
            JScrollPane sp = (JScrollPane) tabbedPane.getComponentAt(idx);
            EditorTab editor = (EditorTab) sp.getClientProperty("editorTab");
            if (editor.isModified()) {
                int res = JOptionPane.showConfirmDialog(this, "Save changes to " + editor.getDisplayName() + "?",
                        "Unsaved Changes", JOptionPane.YES_NO_CANCEL_OPTION);
                if (res == JOptionPane.CANCEL_OPTION) return;
                if (res == JOptionPane.YES_OPTION) saveCurrentTab(false);
            }
            tabbedPane.remove(idx);
        }
    }

    private void confirmCloseAllTabs() {
        boolean noToAll = false;

        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            JScrollPane sp = (JScrollPane) tabbedPane.getComponentAt(i);
            EditorTab editor = (EditorTab) sp.getClientProperty("editorTab");

            if (editor.isModified() && !noToAll) {
                Object[] options = {"Yes", "No", "No to All", "Cancel"};
                int res = JOptionPane.showOptionDialog(this,
                        "Save changes to " + editor.getDisplayName() + "?",
                        "Unsaved Changes",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.WARNING_MESSAGE,
                        null,
                        options,
                        options[0]);

                if (res == 0) editor.save(false);       // Yes
                else if (res == 1) continue;            // No
                else if (res == 2) {                    // No to All
                    noToAll = true;
                    continue;
                } else if (res == 3 || res == JOptionPane.CLOSED_OPTION) return; // Cancel
            }
        }
        dispose();
    }

    private void performUndo() { System.out.println("Undo triggered."); }
    private void performRedo() { System.out.println("Redo triggered."); }

    private void findNext() {
        EditorTab editor = getCurrentEditor();
        if (editor != null) editor.highlightSearch(searchField.getText(), regexCheck.isSelected());
    }

    private void replaceCurrent() {
        EditorTab editor = getCurrentEditor();
        if (editor != null) editor.replaceCurrent(searchField.getText(), replaceField.getText(), regexCheck.isSelected());
    }

    private void replaceAll() {
        EditorTab editor = getCurrentEditor();
        if (editor != null) editor.replaceAll(searchField.getText(), replaceField.getText(), regexCheck.isSelected());
    }

    // ---- Inner Class: EditorTab ----
    private static class EditorTab {
        private final JTextPane textPane;
        private File currentFile;
        private boolean modified = false;
        private  Rope rope = new Rope();
        private StringBuilder stringBuilder = new StringBuilder();

        public Rope getRope() {
            return rope;
        }



        public EditorTab(File file) {
            textPane = new JTextPane();
            textPane.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
            this.currentFile = file;
            textPane.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { modified = true; }
                public void removeUpdate(DocumentEvent e) { modified = true; }
                public void changedUpdate(DocumentEvent e) { modified = true; }
            });

            // When user types, append to Rope and update the display
            textPane.addKeyListener(new KeyAdapter() {
                @Override
                public void keyTyped(KeyEvent e) {
                    e.consume();
//                    int idx = SwingUtilities.getAncestorOfClass(JTabbedPane.class, textPane) instanceof JTabbedPane pane
//                            ? pane.getSelectedIndex() : -1;
//                    if(index != idx)
//                    {
//                        rope = doubleLinkedList.get(idx);
//                        index = idx;
//                    }
                    int caretPos = textPane.getCaretPosition();
                    int ropeWeight = rope.length();
                    if(caretPos >=ropeWeight) {
                        int index = caretPos - ropeWeight;
                        index = Math.max(0, Math.min(index, stringBuilder.length()));
                        stringBuilder.insert(index,e.getKeyChar());
                    }

                    if(stringBuilder.length() == 5)
                    {
                        rope.append(stringBuilder.toString());
                        stringBuilder = new StringBuilder();
                    }
                       // ✅ append to rope
                    textPane.setText(rope.toString()+ stringBuilder.toString());
                    textPane.setCaretPosition(caretPos + 1);

                    printKeyEvent(EditorTab.this, " LENGTH OF ROPE CHARS '" + rope.length() + "'");
//                    textPane.setCaretPosition(rope.length());      // ✅ keep caret at end

                    printKeyEvent(EditorTab.this, " char Typed: '" + e.getKeyChar() + "'");
                }
            });
            // Track keystrokes and caret movement
            textPane.addKeyListener(new KeyAdapter() {
                @Override
                public void keyTyped(KeyEvent e) {
//                    Rope rope = new Rope();
//
//                    rope.append(String.valueOf(e.getKeyChar()));
//                    textPane.setText(rope.toString());
                   // printKeyEvent(EditorTab.this, "Typed: '" + e.getKeyChar() + "'");
                }

                @Override
                public void keyPressed(KeyEvent e) {
                    printKeyEvent(EditorTab.this, "Pressed: " + KeyEvent.getKeyText(e.getKeyCode()));
                }
            });

            textPane.addCaretListener(e ->
                    printKeyEvent(EditorTab.this, "Caret moved to position " + e.getDot()));


            if (file != null) loadFile(file);
        }

        public String getDisplayName() {
            return currentFile != null ? currentFile.getName() : "Untitled";
        }

        public boolean isModified() { return modified; }

        public boolean save(boolean saveAs) {
            try {
                if (currentFile == null || saveAs) {
                    JFileChooser fc = new JFileChooser();
                    if (fc.showSaveDialog(null) == JFileChooser.APPROVE_OPTION)
                        currentFile = fc.getSelectedFile();
                    else return false;
                }
                Files.writeString(currentFile.toPath(), textPane.getText());
                modified = false;
                return true;
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null, "Error saving file: " + ex.getMessage());
                return false;
            }
        }

        public void loadFile(File f) {
            try {
                textPane.setText(Files.readString(f.toPath()));
                modified = false;
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null, "Error loading file: " + ex.getMessage());
            }
        }

        public void highlightSearch(String query, boolean regex) {
            removeHighlights();
            if (query == null || query.isEmpty()) return;
            Highlighter.HighlightPainter painter = new DefaultHighlighter.DefaultHighlightPainter(Color.YELLOW);
            String text = textPane.getText();
            try {
                Pattern pattern = regex ? Pattern.compile(query) : Pattern.compile(Pattern.quote(query));
                Matcher matcher = pattern.matcher(text);
                while (matcher.find()) {
                    textPane.getHighlighter().addHighlight(matcher.start(), matcher.end(), painter);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, "Invalid regex pattern");
            }
        }

        public void removeHighlights() {
            Highlighter h = textPane.getHighlighter();
            for (Highlighter.Highlight hl : h.getHighlights()) h.removeHighlight(hl);
        }

        public void replaceCurrent(String find, String replace, boolean regex) {
            String selected = textPane.getSelectedText();
            if (selected != null && selected.matches(regex ? find : Pattern.quote(find)))
                textPane.replaceSelection(replace);
        }

        public void replaceAll(String find, String replace, boolean regex) {
            System.out.println("replace all");
            String text = textPane.getText();
            textPane.setText(regex ? text.replaceAll(find, replace) : text.replace(find, replace));
        }
    }

    // ---- Line Numbers ----
    private static class LineNumberGutter extends JPanel implements DocumentListener, CaretListener {
        private final JTextPane textPane;

        public LineNumberGutter(JTextPane textPane) {
            this.textPane = textPane;
            textPane.getDocument().addDocumentListener(this);
            textPane.addCaretListener(this);
            setPreferredSize(new Dimension(40, Integer.MAX_VALUE));
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            FontMetrics fm = textPane.getFontMetrics(textPane.getFont());
            int lineHeight = fm.getHeight();
            int startOffset = textPane.viewToModel(new Point(0, 0));
            int endOffset = textPane.viewToModel(new Point(0, textPane.getHeight()));

            try {
                int startLine = textPane.getDocument().getDefaultRootElement().getElementIndex(startOffset) + 1;
                int endLine = textPane.getDocument().getDefaultRootElement().getElementIndex(endOffset) + 1;
                int y = fm.getAscent();
                for (int line = startLine; line <= endLine; line++) {
                    g.drawString(Integer.toString(line), 5, y);
                    y += lineHeight;
                }
            } catch (Exception ignored) {}
        }

        public void insertUpdate(DocumentEvent e) { repaint(); }
        public void removeUpdate(DocumentEvent e) { repaint(); }
        public void changedUpdate(DocumentEvent e) { repaint(); }
        public void caretUpdate(CaretEvent e) { repaint(); }
    }

    public static void main(String[] args) {
        FlatLightLaf.setup();
        SwingUtilities.invokeLater(() -> {
            new SwingTextEditorUI().setVisible(true);
        });

    }

    private static void printKeyEvent(EditorTab editor, String message) {
        // Find which tab this editor belongs to
        for (Frame frame : Frame.getFrames()) {
            if (frame instanceof SwingTextEditorUI mainUI) {
                JTabbedPane tabs = mainUI.tabbedPane;
                for (int i = 0; i < tabs.getTabCount(); i++) {
                    JScrollPane sp = (JScrollPane) tabs.getComponentAt(i);
                    EditorTab tab = (EditorTab) sp.getClientProperty("editorTab");
                    if (tab == editor) {
                        String title = tabs.getTitleAt(i);
                        System.out.println("[Tab " + (i + 1) + " - " + title + "] " + message);
                        return;
                    }
                }
            }
        }
    }

}
