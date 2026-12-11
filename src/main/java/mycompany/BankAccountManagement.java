package mycompany;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class BankAccountManagement extends JFrame {

    private static final BigDecimal MIN_OPENING_DEPOSIT = new BigDecimal("500");
    private static final File STORAGE_FILE = new File("accounts_data.txt");
    private static int nextAccountNumber = 100001;

    private static final Color BG_SOFT = new Color(238, 242, 247);
    private static final Color CARD_WHITE = Color.WHITE;
    private static final Color NAVY_HEADER = new Color(18, 44, 84);
    private static final Color ROYAL_BLUE = new Color(37, 99, 235);
    private static final Color TEAL_BTN = new Color(13, 148, 136);
    private static final Color AMBER_BTN = new Color(217, 119, 6);
    private static final Color SLATE_BTN = new Color(100, 116, 139);
    private static final Color CRIMSON_BTN = new Color(185, 28, 28);

    private static class AccountRecord {
        final String accountNumber;
        final String customerName;
        final String address;
        final String phone;
        final String accountType;
        BigDecimal balance;
        final List<String> history = new ArrayList<>();

        AccountRecord(String accountNumber, String customerName, String address,
                      String phone, String accountType, BigDecimal initialDeposit) {
            this.accountNumber = accountNumber;
            this.customerName = customerName;
            this.address = address;
            this.phone = phone;
            this.accountType = accountType;
            this.balance = initialDeposit;
            this.history.add("Opened with " + formatMoney(initialDeposit));
        }
    }

    private final Set<String> existingAccounts = new HashSet<>();
    private final Map<String, AccountRecord> accountsByNumber = new LinkedHashMap<>();

    private final JLabel accountCountBadge = new JLabel("Active Accounts: 0");
    private final JTextField nameField = createStyledField();
    private final JTextField addressField = createStyledField();
    private final JTextField phoneField = createStyledField();
    private final JComboBox<String> accountTypeBox =
            new JComboBox<>(new String[]{"Savings", "Checking", "Current", "Fixed Deposit"});
    private final JTextField depositField = createStyledField();

    private final JTextField lookupAccountField = createStyledField();
    private final JTextField amountField = createStyledField();
    private final JTextArea accountDisplay = new JTextArea();

    private final DefaultTableModel accountsTableModel = new DefaultTableModel(
            new Object[]{"Account No", "Customer Name", "Phone", "Account Type", "Balance"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public BankAccountManagement() {
        setTitle("H-PARS Bank — Built on Trust");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(820, 650);
        setMinimumSize(new Dimension(740, 580));
        setLocationRelativeTo(null);

        loadAccountsFromFile();

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(BG_SOFT);

        root.add(buildTopBanner(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 13));
        tabs.setBorder(new EmptyBorder(8, 12, 12, 12));
        tabs.addTab("Banking Services", buildMainTab());
        tabs.addTab("Account Directory", buildAccountsListTab());

        root.add(tabs, BorderLayout.CENTER);
        setContentPane(root);

        refreshAccountsTable();
    }

    private JPanel buildTopBanner() {
        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(NAVY_HEADER);
        banner.setBorder(new EmptyBorder(12, 18, 12, 18));

        JPanel titles = new JPanel(new BorderLayout(0, 2));
        titles.setOpaque(false);

        JLabel titleLabel = new JLabel("H-PARS Bank");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);

        JLabel subtitleLabel = new JLabel("Built on Trust");
        subtitleLabel.setFont(new Font("SansSerif", Font.ITALIC, 13));
        subtitleLabel.setForeground(new Color(191, 219, 254));

        titles.add(titleLabel, BorderLayout.NORTH);
        titles.add(subtitleLabel, BorderLayout.SOUTH);

        accountCountBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        accountCountBadge.setForeground(Color.WHITE);
        accountCountBadge.setBackground(new Color(30, 64, 124));
        accountCountBadge.setOpaque(true);
        accountCountBadge.setBorder(new EmptyBorder(6, 12, 6, 12));

        banner.add(titles, BorderLayout.WEST);
        banner.add(accountCountBadge, BorderLayout.EAST);
        return banner;
    }

    private JPanel buildMainTab() {
        JPanel tab = new JPanel(new BorderLayout(12, 12));
        tab.setBackground(BG_SOFT);
        tab.setBorder(new EmptyBorder(8, 4, 4, 4));

        JPanel leftColumn = new JPanel(new BorderLayout(0, 10));
        leftColumn.setOpaque(false);
        leftColumn.setPreferredSize(new Dimension(370, 0));
        leftColumn.add(buildCreateCard(), BorderLayout.CENTER);
        leftColumn.add(buildOperationsCard(), BorderLayout.SOUTH);

        tab.add(leftColumn, BorderLayout.WEST);
        tab.add(buildStatementCard(), BorderLayout.CENTER);
        return tab;
    }

    private JPanel buildCreateCard() {
        JPanel card = createCard("Customer Onboarding  (Min ₹500)");
        card.setLayout(new GridBagLayout());

        accountTypeBox.setFont(new Font("SansSerif", Font.PLAIN, 13));
        accountTypeBox.setBackground(Color.WHITE);

        addRow(card, 0, "Customer Name", nameField);
        addRow(card, 1, "Address", addressField);
        addRow(card, 2, "Phone (10 digits)", phoneField);
        addRow(card, 3, "Account Type", accountTypeBox);
        addRow(card, 4, "Initial Deposit", depositField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        buttons.setOpaque(false);

        JButton clearBtn = createButton("Clear", SLATE_BTN);
        clearBtn.addActionListener(e -> clearForm());

        JButton createBtn = createButton("Open Account", ROYAL_BLUE);
        createBtn.addActionListener(e -> createAccount());

        buttons.add(clearBtn);
        buttons.add(createBtn);

        GridBagConstraints btnGbc = new GridBagConstraints();
        btnGbc.gridx = 0;
        btnGbc.gridy = 5;
        btnGbc.gridwidth = 2;
        btnGbc.anchor = GridBagConstraints.EAST;
        btnGbc.insets = new Insets(10, 4, 2, 4);
        card.add(buttons, btnGbc);

        return card;
    }

    private JPanel buildOperationsCard() {
        JPanel card = createCard("Account Operations");
        card.setLayout(new GridBagLayout());

        lookupAccountField.addActionListener(e -> checkBalance());

        addRow(card, 0, "Account No", lookupAccountField);
        addRow(card, 1, "Amount (₹)", amountField);

        JPanel opsButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        opsButtons.setOpaque(false);

        JButton checkBtn = createButton("Check Balance", ROYAL_BLUE);
        checkBtn.addActionListener(e -> checkBalance());

        JButton depositBtn = createButton("Deposit", TEAL_BTN);
        depositBtn.addActionListener(e -> updateBalance(true));

        JButton withdrawBtn = createButton("Withdraw", AMBER_BTN);
        withdrawBtn.addActionListener(e -> updateBalance(false));

        opsButtons.add(checkBtn);
        opsButtons.add(depositBtn);
        opsButtons.add(withdrawBtn);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.insets = new Insets(8, 4, 2, 4);
        card.add(opsButtons, gbc);

        return card;
    }

    private JPanel buildStatementCard() {
        JPanel card = createCard("Account Summary & Mini Statement");
        card.setLayout(new BorderLayout());

        accountDisplay.setEditable(false);
        accountDisplay.setLineWrap(true);
        accountDisplay.setWrapStyleWord(true);
        accountDisplay.setFont(new Font("SansSerif", Font.PLAIN, 13));
        accountDisplay.setForeground(new Color(30, 41, 59));
        accountDisplay.setBackground(new Color(248, 250, 252));
        accountDisplay.setMargin(new Insets(12, 14, 12, 14));
        accountDisplay.setText("Welcome to H-PARS Bank — Built on Trust.\n\nOpen an account on the left or enter an Account No and click Check Balance.");

        JScrollPane scroll = new JScrollPane(accountDisplay);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225)));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildAccountsListTab() {
        JPanel tab = new JPanel(new BorderLayout(10, 10));
        tab.setBackground(BG_SOFT);
        tab.setBorder(new EmptyBorder(8, 4, 4, 4));

        JPanel card = createCard("H-PARS Bank Account Directory");
        card.setLayout(new BorderLayout(0, 10));

        JTable table = new JTable(accountsTableModel);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.setRowHeight(26);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);

        JButton refreshBtn = createButton("Refresh List", ROYAL_BLUE);
        refreshBtn.addActionListener(e -> refreshAccountsTable());

        JButton resetBtn = createButton("Reset All Data", CRIMSON_BTN);
        resetBtn.addActionListener(e -> resetAllData());

        footer.add(refreshBtn);
        footer.add(resetBtn);

        card.add(scroll, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        tab.add(card, BorderLayout.CENTER);
        return tab;
    }

    private static JPanel createCard(String title) {
        JPanel card = new JPanel();
        card.setBackground(CARD_WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createTitledBorder(
                                BorderFactory.createEmptyBorder(),
                                title,
                                javax.swing.border.TitledBorder.LEFT,
                                javax.swing.border.TitledBorder.TOP,
                                new Font("SansSerif", Font.BOLD, 13),
                                NAVY_HEADER
                        ),
                        new EmptyBorder(6, 10, 10, 10)
                )
        ));
        return card;
    }

    private static void addRow(JPanel panel, int row, String labelText, JComponent field) {
        GridBagConstraints lblGbc = new GridBagConstraints();
        lblGbc.gridx = 0;
        lblGbc.gridy = row;
        lblGbc.anchor = GridBagConstraints.WEST;
        lblGbc.insets = new Insets(5, 4, 5, 10);

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        label.setForeground(new Color(51, 65, 85));
        panel.add(label, lblGbc);

        GridBagConstraints fldGbc = new GridBagConstraints();
        fldGbc.gridx = 1;
        fldGbc.gridy = row;
        fldGbc.weightx = 1.0;
        fldGbc.fill = GridBagConstraints.HORIZONTAL;
        fldGbc.insets = new Insets(5, 4, 5, 4);
        panel.add(field, fldGbc);
    }

    private static JTextField createStyledField() {
        JTextField field = new JTextField();
        field.setFont(new Font("SansSerif", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(148, 163, 184)),
                new EmptyBorder(5, 8, 5, 8)
        ));
        return field;
    }

    private static JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setBorder(new EmptyBorder(7, 12, 7, 12));
        return btn;
    }

    private void createAccount() {
        String name = nameField.getText().trim();
        String address = addressField.getText().trim();
        String phone = phoneField.getText().trim();
        String accountType = (String) accountTypeBox.getSelectedItem();
        String depositText = depositField.getText().trim();

        if (name.isEmpty() || address.isEmpty() || phone.isEmpty() || depositText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all fields.",
                    "Missing Information", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!phone.matches("\\d{10}")) {
            JOptionPane.showMessageDialog(this, "Please enter a valid 10-digit phone number.",
                    "Invalid Contact Number", JOptionPane.ERROR_MESSAGE);
            return;
        }

        BigDecimal deposit;
        try {
            deposit = new BigDecimal(depositText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid number for the initial deposit.",
                    "Invalid Deposit", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (deposit.signum() < 0) {
            JOptionPane.showMessageDialog(this, "Negative amounts are not allowed.",
                    "Negative Amount Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (deposit.compareTo(MIN_OPENING_DEPOSIT) < 0) {
            JOptionPane.showMessageDialog(this,
                    "Minimum initial deposit is " + formatMoney(MIN_OPENING_DEPOSIT) + ".",
                    "Minimum Deposit Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String accountKey = name.toLowerCase() + "|" + accountType.toLowerCase();
        if (existingAccounts.contains(accountKey)) {
            JOptionPane.showMessageDialog(this,
                    "This account already exists for " + name + " (" + accountType + ").",
                    "Account Already Exists", JOptionPane.WARNING_MESSAGE);
            return;
        }

        existingAccounts.add(accountKey);
        String accountNumber = String.valueOf(nextAccountNumber++);
        AccountRecord record = new AccountRecord(accountNumber, name, address, phone, accountType, deposit);
        accountsByNumber.put(accountNumber, record);
        lookupAccountField.setText(accountNumber);

        saveAccountsToFile();
        refreshAccountsTable();
        renderAccountDetails(record, "Account opened at H-PARS Bank!");
    }

    private void checkBalance() {
        String accNo = lookupAccountField.getText().trim();
        if (accNo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter an Account No (e.g., 100001).",
                    "Account Number Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        AccountRecord record = accountsByNumber.get(accNo);
        if (record == null) {
            JOptionPane.showMessageDialog(this, "No account found with account number: " + accNo,
                    "Account Not Found", JOptionPane.WARNING_MESSAGE);
            return;
        }

        renderAccountDetails(record, "Balance Inquiry • Remaining Balance: " + formatMoney(record.balance));
        JOptionPane.showMessageDialog(this,
                "H-PARS Bank — Built on Trust"
                + "\nAccount No: " + record.accountNumber
                + "\nCustomer: " + record.customerName
                + "\nRemaining Balance: " + formatMoney(record.balance),
                "Current Balance", JOptionPane.INFORMATION_MESSAGE);
    }

    private void updateBalance(boolean isDeposit) {
        String accNo = lookupAccountField.getText().trim();
        if (accNo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter an existing Account No first.",
                    "Account Number Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        AccountRecord record = accountsByNumber.get(accNo);
        if (record == null) {
            JOptionPane.showMessageDialog(this, "No account found with account number: " + accNo,
                    "Account Not Found", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String amountText = amountField.getText().trim();
        if (amountText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter an Amount first.",
                    "Amount Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid number for the amount.",
                    "Invalid Amount", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (amount.signum() <= 0) {
            JOptionPane.showMessageDialog(this, "Amount must be greater than zero.",
                    "Invalid Amount Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (isDeposit) {
            record.balance = record.balance.add(amount);
            record.history.add("Deposited " + formatMoney(amount)
                    + " | Remaining Balance: " + formatMoney(record.balance));
            amountField.setText("");
            saveAccountsToFile();
            refreshAccountsTable();
            renderAccountDetails(record, "Deposit successful! Remaining Balance: " + formatMoney(record.balance));
            JOptionPane.showMessageDialog(this,
                    "Deposited " + formatMoney(amount)
                    + "\nRemaining Balance: " + formatMoney(record.balance),
                    "Deposit Successful", JOptionPane.INFORMATION_MESSAGE);
        } else {
            if (amount.compareTo(record.balance) > 0) {
                JOptionPane.showMessageDialog(this,
                        "Insufficient balance. Remaining balance is " + formatMoney(record.balance) + ".",
                        "Insufficient Funds", JOptionPane.ERROR_MESSAGE);
                return;
            }
            record.balance = record.balance.subtract(amount);
            record.history.add("Withdrew " + formatMoney(amount)
                    + " | Remaining Balance: " + formatMoney(record.balance));
            amountField.setText("");
            saveAccountsToFile();
            refreshAccountsTable();
            renderAccountDetails(record, "Withdrawal successful! Remaining Balance: " + formatMoney(record.balance));
            JOptionPane.showMessageDialog(this,
                    "Withdrew " + formatMoney(amount)
                    + "\nRemaining Balance: " + formatMoney(record.balance),
                    "Withdrawal Successful", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void resetAllData() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete all saved H-PARS Bank accounts and transaction history?",
                "Confirm Reset",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice == JOptionPane.YES_OPTION) {
            accountsByNumber.clear();
            existingAccounts.clear();
            nextAccountNumber = 100001;
            if (STORAGE_FILE.exists()) {
                STORAGE_FILE.delete();
            }
            refreshAccountsTable();
            accountDisplay.setText("H-PARS Bank — Built on Trust\n\nAll saved account data has been cleared.");
        }
    }

    private void refreshAccountsTable() {
        accountsTableModel.setRowCount(0);
        for (AccountRecord r : accountsByNumber.values()) {
            accountsTableModel.addRow(new Object[]{
                    r.accountNumber,
                    r.customerName,
                    r.phone,
                    r.accountType,
                    formatMoney(r.balance)
            });
        }
        accountCountBadge.setText("Active Accounts: " + accountsByNumber.size());
    }

    private void saveAccountsToFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(STORAGE_FILE))) {
            for (AccountRecord r : accountsByNumber.values()) {
                List<String> encodedHistory = new ArrayList<>();
                for (String h : r.history) {
                    encodedHistory.add(encode(h));
                }
                String line = String.join(";",
                        encode(r.accountNumber),
                        encode(r.customerName),
                        encode(r.address),
                        encode(r.phone),
                        encode(r.accountType),
                        encode(r.balance.toPlainString()),
                        String.join(",", encodedHistory)
                );
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save account data: " + ex.getMessage(),
                    "File Save Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAccountsFromFile() {
        if (!STORAGE_FILE.exists()) {
            return;
        }
        int maxAccountNum = nextAccountNumber - 1;
        try (BufferedReader reader = new BufferedReader(new FileReader(STORAGE_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(";", -1);
                if (parts.length < 6) {
                    continue;
                }
                String accNo = decode(parts[0]);
                String name = decode(parts[1]);
                String address = decode(parts[2]);
                String phone = decode(parts[3]);
                String type = decode(parts[4]);
                BigDecimal balance = new BigDecimal(decode(parts[5]));

                AccountRecord record = new AccountRecord(accNo, name, address, phone, type, balance);
                record.history.clear();
                if (parts.length >= 7 && !parts[6].isEmpty()) {
                    for (String encItem : parts[6].split(",")) {
                        record.history.add(decode(encItem));
                    }
                }

                accountsByNumber.put(accNo, record);
                existingAccounts.add(name.toLowerCase() + "|" + type.toLowerCase());

                try {
                    int parsedNum = Integer.parseInt(accNo);
                    if (parsedNum > maxAccountNum) {
                        maxAccountNum = parsedNum;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            nextAccountNumber = maxAccountNum + 1;
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not load saved accounts: " + ex.getMessage(),
                    "File Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private void renderAccountDetails(AccountRecord record, String header) {
        StringBuilder sb = new StringBuilder();
        sb.append(header).append("\n\n")
          .append("Account Number: ").append(record.accountNumber).append("\n")
          .append("Customer Name: ").append(record.customerName).append("\n")
          .append("Address: ").append(record.address).append("\n")
          .append("Phone Number: ").append(record.phone).append("\n")
          .append("Account Type: ").append(record.accountType).append("\n")
          .append("Remaining Balance: ").append(formatMoney(record.balance)).append("\n\n")
          .append("Recent Activity:\n");
        for (String item : record.history) {
            sb.append("- ").append(item).append("\n");
        }
        accountDisplay.setText(sb.toString());
        accountDisplay.setCaretPosition(0);
    }

    private void clearForm() {
        nameField.setText("");
        addressField.setText("");
        phoneField.setText("");
        depositField.setText("");
        amountField.setText("");
        accountTypeBox.setSelectedIndex(0);
    }

    private static String formatMoney(BigDecimal value) {
        return NumberFormat.getCurrencyInstance().format(value);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) {
            }
            BankAccountManagement app = new BankAccountManagement();
            app.setVisible(true);
        });
    }
}
