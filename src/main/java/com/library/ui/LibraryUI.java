package com.library.ui;

import com.library.model.Book;
import com.library.security.AuthService;
import com.library.security.Session;
import com.library.service.LibraryService;
import com.library.util.AuditLogger;
import java.awt.*;
import java.awt.event.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.Optional;
import java.util.function.IntFunction;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.*;

public class LibraryUI {

    private static final Color BG_APP = new Color(245, 247, 250);
    private static final Color BG_SIDEBAR = new Color(22, 45, 68);
    private static final Color BG_BUTTON = new Color(34, 63, 94);
    private static final Color BG_BUTTON_HOVER = new Color(50, 89, 132);
    private static final Color TXT_LIGHT = new Color(240, 244, 248);
    private static final Color TXT_DARK = new Color(33, 37, 41);
    private static final Color BORDER_LIGHT = new Color(214, 220, 228);
    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 13);
    private static final DateTimeFormatter LOCKOUT_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DUE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private LibraryService libraryService;
    private JFrame frame;
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField idField, searchField;
    private JLabel statusBar;
    private AuthService authService;
    private Session currentSession;
    private AuthService.Role currentRole;

    public LibraryUI() {
        libraryService = new LibraryService();
        authService = new AuthService();
        showLoginScreen();
    }

    // ---------------- LOGIN ----------------
    private void showLoginScreen() {

        JFrame loginFrame = new JFrame("Library Login");
        loginFrame.setSize(350, 200);
        loginFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loginFrame.setLayout(new GridLayout(5, 1, 10, 10));

        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        JButton loginBtn = new JButton("Login");

        loginFrame.add(new JLabel("Username:"));
        loginFrame.add(username);
        loginFrame.add(new JLabel("Password:"));
        loginFrame.add(password);
        loginFrame.add(loginBtn);

        Runnable submitLogin = () -> {
            String user = username.getText().trim();
            char[] pass = password.getPassword();

            try {
                if (user.isEmpty() || pass.length == 0) {
                    JOptionPane.showMessageDialog(loginFrame, "Username and password are required.");
                    return;
                }

                Optional<Session> session = authService.authenticateSession(user, pass);
                if (session.isPresent()) {
                    currentSession = session.get();
                    currentRole = currentSession.getRole();
                    loginFrame.dispose();
                    buildMainUI();
                } else {
                    Optional<LocalDateTime> lockedUntil = authService.getLockoutUntil(user);
                    if (lockedUntil.isPresent()) {
                        JOptionPane.showMessageDialog(
                                loginFrame,
                                "Account locked until " + LOCKOUT_TIME_FORMAT.format(lockedUntil.get()));
                    } else {
                        JOptionPane.showMessageDialog(loginFrame, "Invalid Credentials");
                    }
                }
            } finally {
                Arrays.fill(pass, '\0');
                password.setText("");
            }
        };

        loginBtn.addActionListener(e -> submitLogin.run());
        password.addActionListener(e -> submitLogin.run());
        loginFrame.getRootPane().setDefaultButton(loginBtn);

        loginFrame.setLocationRelativeTo(null);
        loginFrame.setVisible(true);
        SwingUtilities.invokeLater(username::requestFocusInWindow);
    }

    // ---------------- MAIN UI ----------------
    private void buildMainUI() {

        frame = new JFrame("Library Management System");
        frame.setSize(1000, 600);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(BG_APP);

        // Sidebar
        JPanel sidebar = new JPanel(new GridLayout(8, 1, 10, 10));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
        sidebar.setBackground(BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(200, 0));

        JLabel sideTitle = new JLabel("LIBRARY MENU", JLabel.CENTER);
        sideTitle.setForeground(TXT_LIGHT);
        sideTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        sidebar.add(sideTitle);

        JButton addBtn = createSideButton("Add Book");
        JButton issueBtn = createSideButton("Issue Book");
        JButton returnBtn = createSideButton("Return Book");
        JButton removeBtn = createSideButton("Remove Book");
        JButton dashboardBtn = createSideButton("Dashboard");
        JButton logoutBtn = createSideButton("Logout");
        addBtn.setMnemonic(KeyEvent.VK_A);
        issueBtn.setMnemonic(KeyEvent.VK_I);
        returnBtn.setMnemonic(KeyEvent.VK_R);
        removeBtn.setMnemonic(KeyEvent.VK_D);
        dashboardBtn.setMnemonic(KeyEvent.VK_B);
        logoutBtn.setMnemonic(KeyEvent.VK_L);

        sidebar.add(addBtn);
        sidebar.add(issueBtn);
        sidebar.add(returnBtn);

        if (currentRole == AuthService.Role.ADMIN)
            sidebar.add(removeBtn);

        sidebar.add(dashboardBtn);
        sidebar.add(logoutBtn);

        frame.add(sidebar, BorderLayout.WEST);

        // Table
        model = new DefaultTableModel(new String[]{"ID", "Title", "Author", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Integer.class;
                return String.class;
            }
        };

        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.setRowHeight(30);
        table.setFont(FONT_BODY);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(230, 235, 241));
        table.setSelectionBackground(new Color(217, 232, 250));
        table.setSelectionForeground(TXT_DARK);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getTableHeader().setBackground(new Color(229, 236, 245));
        table.getTableHeader().setForeground(new Color(32, 52, 72));
        table.getTableHeader().setBorder(new EmptyBorder(8, 8, 8, 8));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (e.getValueIsAdjusting()) return;
                int selected = table.getSelectedRow();
                if (selected < 0) return;
                Object selectedId = table.getValueAt(selected, 0);
                if (selectedId != null) {
                    idField.setText(String.valueOf(selectedId));
                }
            }
        });

        // Status coloring
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {

                Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);

                String status = table.getValueAt(row, 3).toString();

                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 253));
                    if (column == 3) {
                        if (status.contains("Available"))
                            c.setForeground(new Color(32, 143, 82));
                        else
                            c.setForeground(new Color(192, 57, 43));
                    } else {
                        c.setForeground(TXT_DARK);
                    }
                }

                return c;
            }
        });

        frame.add(new JScrollPane(table), BorderLayout.CENTER);

        // Top Panel
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        topPanel.setBackground(BG_APP);

        JLabel roleLabel = new JLabel("Library Dashboard  |  Logged in as: " + currentRole);
        roleLabel.setFont(FONT_TITLE);
        roleLabel.setForeground(new Color(24, 55, 84));
        searchField = new JTextField();
        searchField.setFont(FONT_BODY);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        searchField.setToolTipText("Search by title, author, or ID");

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void applySearch() {
                filterTable(searchField.getText());
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                applySearch();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applySearch();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applySearch();
            }
        });

        topPanel.add(roleLabel, BorderLayout.WEST);
        topPanel.add(searchField, BorderLayout.CENTER);

        frame.add(topPanel, BorderLayout.NORTH);

        // Bottom Panel (ID input)
        JPanel bottomPanel = new JPanel(new FlowLayout());
        bottomPanel.setBackground(BG_APP);
        idField = new JTextField(10);
        idField.setFont(FONT_BODY);
        idField.setToolTipText("Book ID (Enter also issues book)");
        bottomPanel.add(new JLabel("Book ID:"));
        bottomPanel.add(idField);

        // Status Bar
        statusBar = new JLabel(" Ready");
        statusBar.setFont(FONT_BODY);
        statusBar.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.add(bottomPanel, BorderLayout.NORTH);
        southPanel.add(statusBar, BorderLayout.SOUTH);
        frame.add(southPanel, BorderLayout.SOUTH);

        refreshTable();

        // ---------------- Button Actions ----------------

        addBtn.addActionListener(e -> {
            if (currentRole != AuthService.Role.ADMIN) {
                statusBar.setText(" Only admins can add books.");
                return;
            }
            String title = JOptionPane.showInputDialog(frame, "Enter Book Title:");
            if (title == null || title.trim().isEmpty()) return;

            String author = JOptionPane.showInputDialog(frame, "Enter Author Name:");
            if (author == null || author.trim().isEmpty()) return;

            try {
                libraryService.addBook(currentSession, title, author);
                refreshTable();
                statusBar.setText(" Book added successfully.");
                idField.requestFocusInWindow();
            } catch (IllegalArgumentException | SecurityException ex) {
                statusBar.setText(" " + ex.getMessage());
            }
        });

        issueBtn.addActionListener(e -> handleId(
                id -> {
                    if (!confirmIssueAction(id)) return false;
                    return libraryService.issueBook(currentSession, id);
                },
                " Book issued successfully.",
                " Cannot issue: invalid ID or already issued."
        ));

        returnBtn.addActionListener(e -> handleId(
                id -> {
                    if (!confirmReturnAction(id)) return false;
                    return libraryService.returnBook(currentSession, id);
                },
                " Book returned successfully.",
                " Cannot return: invalid ID or not currently issued."
        ));

        removeBtn.addActionListener(e -> {
            Integer id = parseBookId();
            if (id == null) return;

                int confirm = JOptionPane.showConfirmDialog(
                        frame,
                        "Are you sure you want to delete this book?",
                        "Confirm Delete",
                        JOptionPane.YES_NO_OPTION);

                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        if (libraryService.removeBook(currentSession, id)) {
                            refreshTable();
                            statusBar.setText(" Book removed.");
                            idField.setText("");
                            idField.requestFocusInWindow();
                        } else {
                            statusBar.setText(" Cannot remove: invalid ID or book is currently issued.");
                        }
                    } catch (SecurityException ex) {
                        statusBar.setText(" " + ex.getMessage());
                    }
                }
        });

        dashboardBtn.addActionListener(e -> {
            long total = libraryService.getAllBooks().size();
            long issued = libraryService.getAllBooks().stream().filter(Book::isIssued).count();
            long available = total - issued;

            JOptionPane.showMessageDialog(frame,
                    "Total Books: " + total +
                            "\nIssued: " + issued +
                            "\nAvailable: " + available,
                    "Dashboard",
                    JOptionPane.INFORMATION_MESSAGE);
        });

        logoutBtn.addActionListener(e -> {
            if (currentSession != null) {
                AuditLogger.log("LOGOUT", "username=" + currentSession.getUsername());
            }
            currentSession = null;
            frame.dispose();
            showLoginScreen();
        });

        idField.addActionListener(e -> issueBtn.doClick());
        installKeyboardShortcuts(addBtn, issueBtn, returnBtn, dashboardBtn, logoutBtn);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        SwingUtilities.invokeLater(searchField::requestFocusInWindow);
    }

    private JButton createSideButton(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(BG_BUTTON);
        btn.setForeground(TXT_LIGHT);
        btn.setFont(FONT_BUTTON);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        btn.setFocusPainted(false);

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(BG_BUTTON_HOVER);
            }

            public void mouseExited(MouseEvent e) {
                btn.setBackground(BG_BUTTON);
            }
        });

        return btn;
    }

    private void handleId(IntFunction<Boolean> action, String successMessage, String failureMessage) {
        Integer id = parseBookId();
        if (id == null) return;

        try {
            if (action.apply(id)) {
                refreshTable();
                statusBar.setText(successMessage);
                idField.setText("");
                idField.requestFocusInWindow();
            } else {
                statusBar.setText(failureMessage);
                idField.requestFocusInWindow();
            }
        } catch (SecurityException ex) {
            statusBar.setText(" " + ex.getMessage());
            idField.requestFocusInWindow();
        }
    }

    private void refreshTable() {
        renderBooks(libraryService.getAllBooks());

        if (statusBar != null)
            statusBar.setText(" " + libraryService.getAllBooks().size() + " books loaded.");
    }

    private void renderBooks(Collection<Book> books) {
        model.setRowCount(0);

        books.forEach(book -> model.addRow(new Object[]{
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getStatus()
                }));
    }

    private void filterTable(String keyword) {
        String term = keyword == null ? "" : keyword.trim();
        if (term.isEmpty()) {
            sorter.setRowFilter(null);
            return;
        }

        final String lowerTerm = term.toLowerCase(Locale.ROOT);
        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                String id = String.valueOf(entry.getValue(0));
                String title = String.valueOf(entry.getValue(1)).toLowerCase(Locale.ROOT);
                String author = String.valueOf(entry.getValue(2)).toLowerCase(Locale.ROOT);
                return id.contains(lowerTerm) || title.contains(lowerTerm) || author.contains(lowerTerm);
            }
        });
    }

    private Integer parseBookId() {
        String input = idField.getText() == null ? "" : idField.getText().trim();
        if (input.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Book ID is required.");
            return null;
        }

        try {
            int id = Integer.parseInt(input);
            if (id <= 0) {
                JOptionPane.showMessageDialog(frame, "Book ID must be a positive number.");
                return null;
            }
            return id;
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(frame, "Invalid Book ID");
            return null;
        }
    }

    private boolean confirmIssueAction(int id) {
        LocalDateTime due = LocalDateTime.now().plusDays(14);
        int choice = JOptionPane.showConfirmDialog(
                frame,
                "Issue book ID " + id + "?\nSuggested due date: " + DUE_DATE_FORMAT.format(due),
                "Confirm Issue",
                JOptionPane.YES_NO_OPTION);
        return choice == JOptionPane.YES_OPTION;
    }

    private boolean confirmReturnAction(int id) {
        int choice = JOptionPane.showConfirmDialog(
                frame,
                "Return book ID " + id + "?",
                "Confirm Return",
                JOptionPane.YES_NO_OPTION);
        return choice == JOptionPane.YES_OPTION;
    }

    private void installKeyboardShortcuts(
            JButton addBtn,
            JButton issueBtn,
            JButton returnBtn,
            JButton dashboardBtn,
            JButton logoutBtn) {

        JRootPane root = frame.getRootPane();
        InputMap inputMap = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = root.getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "focusSearch");
        actionMap.put("focusSearch", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchField.requestFocusInWindow();
                searchField.selectAll();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK), "issueBook");
        actionMap.put("issueBook", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                issueBtn.doClick();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK), "returnBook");
        actionMap.put("returnBook", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                returnBtn.doClick();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), "addBook");
        actionMap.put("addBook", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (currentRole == AuthService.Role.ADMIN) {
                    addBtn.doClick();
                }
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK), "dashboard");
        actionMap.put("dashboard", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dashboardBtn.doClick();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK), "logout");
        actionMap.put("logout", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                logoutBtn.doClick();
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new LibraryUI();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Application startup failed:\n" + ex.getMessage(),
                        "Library App Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
