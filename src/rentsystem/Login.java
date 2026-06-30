
package rentsystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class Login extends JFrame {
    
    private JLabel emailLabel;
    private JLabel passwordLabel;
    private JTextField emailField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JButton signUpButton;

    public Login() {
        
        setTitle("Login or Sign Up");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new GridLayout(4, 2, 10, 10));

        emailLabel = new JLabel("Email:");
        passwordLabel = new JLabel("Password:");
        emailField = new JTextField(20);
        passwordField = new JPasswordField(20);
        loginButton = new JButton("Login");
        signUpButton = new JButton("Sign Up");

        add(emailLabel);
        add(emailField);
        add(passwordLabel);
        add(passwordField);
        add(loginButton);
        add(signUpButton);

        setLocationRelativeTo(null);
        pack();
        setVisible(true);

        loginButton.addActionListener(new LoginAction());
        signUpButton.addActionListener(new SignUpAction());
    }

    //  login section
    private class LoginAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String email = emailField.getText();
            String password = new String(passwordField.getPassword());
             //login as Admin
            if (email.equals("admin@admin.com") && password.equals("12345678")) {
                JOptionPane.showMessageDialog(Login.this, "Welcome Admin!");
                dispose();
                   new Admin().setVisible(true);
                return;
            }
            //login as User
            try (Connection connection = Database.getConnection();
                 PreparedStatement stmt = connection.prepareStatement( "SELECT * FROM customers WHERE Email = ? AND password = ?")) {

                stmt.setString(1, email);
                stmt.setString(2, password); 

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        String firstName = rs.getString("FirstName");
                        String lastName = rs.getString("LastName");
                        JOptionPane.showMessageDialog(Login.this, 
                                "Login successful! Welcome, " + firstName + " " + lastName + ".");
                        dispose();
                        new    Vehicles(email).setVisible(true); 
                    } else {
                        JOptionPane.showMessageDialog(Login.this, 
                                "Invalid email or password!", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(Login.this, 
                        "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // sign-up section
    private class SignUpAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String email = emailField.getText();
            String password = new String(passwordField.getPassword());

            if (!email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
                JOptionPane.showMessageDialog(Login.this, 
                        "Invalid email format!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (password.length() < 8) {
                JOptionPane.showMessageDialog(Login.this, 
                        "Password must be at least 8 characters long!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try (Connection connection = Database.getConnection();
                 PreparedStatement stmt = connection.prepareStatement("INSERT INTO customers (FirstName, LastName, Phone, customerID,Email, Password) VALUES (?, ?, ?, ?, ?, ?)")) {

                String firstName = JOptionPane.showInputDialog("Enter First Name:");
                String lastName = JOptionPane.showInputDialog("Enter Last Name:");
                String phone = JOptionPane.showInputDialog("Enter Phone Number:");
                String ID = JOptionPane.showInputDialog("Enter ID :");
                stmt.setString(1, firstName);
                stmt.setString(2, lastName);
                stmt.setString(3, phone);
                stmt.setString(4, ID);
                stmt.setString(5, email);
                stmt.setString(6, password);

                if (firstName == null || lastName == null || phone == null || ID == null) {
                    JOptionPane.showMessageDialog(Login.this, 
                            "Sign up canceled.", "Info", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }

                stmt.setString(1, firstName);
                stmt.setString(2, lastName);
                stmt.setString(3, phone);
                stmt.setString(4, ID);
                stmt.setString(5, email);

                stmt.executeUpdate();
                JOptionPane.showMessageDialog(Login.this, 
                        "Sign Up successful! You can now log in.");
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(Login.this, 
                        "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

}
