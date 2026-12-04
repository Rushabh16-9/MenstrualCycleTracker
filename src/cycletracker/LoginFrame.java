package cycletracker;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class LoginFrame extends JFrame {

    private JTextField txtUsername;
    private JPasswordField txtPassword;

    public LoginFrame() {
        setTitle("Login - Menstrual Cycle & Pregnancy Tracker");
        setSize(440, 320);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        try {
            DatabaseManager.initialize();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not connect to MySQL:\n" + ex.getMessage()
                    + "\n\nCheck your MySQL server and db.properties.",
                    "MySQL Connection Error", JOptionPane.WARNING_MESSAGE);
        }

        JPanel bgPanel = new JPanel(new GridBagLayout()) {
            private Image bgImage = loadBgImage();

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (bgImage != null) {
                    g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
                } else {
                    g.setColor(new Color(248, 244, 246));
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        bgPanel.setBorder(new EmptyBorder(18, 24, 18, 24));
        setContentPane(bgPanel);

        JPanel card = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(255, 255, 255, 225));
                g.fillRect(0, 0, getWidth(), getHeight());
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("User Login"),
                new EmptyBorder(10, 14, 10, 14)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblHeading = new JLabel("Menstrual Cycle & Pregnancy Tracker", SwingConstants.CENTER);
        lblHeading.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblHeading.setForeground(new Color(75, 40, 55));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        card.add(lblHeading, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1;
        card.add(new JLabel("Username:"), gbc);
        txtUsername = new JTextField(16);
        gbc.gridx = 1;
        card.add(txtUsername, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        card.add(new JLabel("Password:"), gbc);
        txtPassword = new JPasswordField(16);
        txtPassword.addActionListener(e -> handleLogin());
        gbc.gridx = 1;
        card.add(txtPassword, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        btnPanel.setOpaque(false);
        JButton btnLogin = new JButton("Login");
        JButton btnRegister = new JButton("Create Account");
        btnLogin.addActionListener(e -> handleLogin());
        btnRegister.addActionListener(e -> openRegisterDialog());
        btnPanel.add(btnLogin);
        btnPanel.add(btnRegister);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        gbc.insets = new Insets(8, 6, 4, 6);
        card.add(btnPanel, gbc);

        JLabel lblHint = new JLabel("Demo account: demo / demo123", SwingConstants.CENTER);
        lblHint.setFont(new Font("SansSerif", Font.ITALIC, 11));
        lblHint.setForeground(Color.DARK_GRAY);
        gbc.gridy = 4;
        gbc.insets = new Insets(2, 6, 2, 6);
        card.add(lblHint, gbc);

        bgPanel.add(card);
    }

    private void handleLogin() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both username and password.",
                    "Login Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            User user = DatabaseManager.authenticate(username, password);
            if (user == null) {
                JOptionPane.showMessageDialog(this, "Invalid username or password.",
                        "Login Failed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            dispose();
            new CycleTrackerApp(user).setVisible(true);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "MySQL error: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openRegisterDialog() {
        JTextField txtRegName = new JTextField(16);
        JTextField txtRegUser = new JTextField(16);
        JPasswordField txtRegPass = new JPasswordField(16);
        JPasswordField txtRegConfirm = new JPasswordField(16);

        JPanel form = new JPanel(new GridLayout(4, 2, 6, 6));
        form.add(new JLabel("Full Name:"));
        form.add(txtRegName);
        form.add(new JLabel("Username:"));
        form.add(txtRegUser);
        form.add(new JLabel("Password (min 4 chars):"));
        form.add(txtRegPass);
        form.add(new JLabel("Confirm Password:"));
        form.add(txtRegConfirm);

        int option = JOptionPane.showConfirmDialog(this, form, "Create New Account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String p1 = new String(txtRegPass.getPassword());
        String p2 = new String(txtRegConfirm.getPassword());
        if (!p1.equals(p2)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match.",
                    "Registration Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            User created = DatabaseManager.registerUser(txtRegUser.getText(), txtRegName.getText(), p1);
            JOptionPane.showMessageDialog(this, "Account created! Logging in as " + created.getFullName() + ".",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            dispose();
            new CycleTrackerApp(created).setVisible(true);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Registration Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "MySQL error: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static Image loadBgImage() {
        try {
            InputStream stream = LoginFrame.class.getResourceAsStream("/cycletracker/bg.jpg");
            if (stream != null) {
                return ImageIO.read(stream);
            }
            File fallback = new File("src/cycletracker/bg.jpg");
            if (fallback.exists()) {
                return ImageIO.read(fallback);
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new LoginFrame().setVisible(true);
        });
    }
}
