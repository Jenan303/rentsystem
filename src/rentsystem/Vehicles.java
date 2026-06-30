

package rentsystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class Vehicles extends JFrame {
    
    private JTable vehicleTable;
    private JTextArea notificationArea;
    private JTextField modelField, brandField;
    private JButton searchButton, manageRentalsButton, clearNotificationsButton;
    private String userEmail;

    public Vehicles(String userEmail) {
        this.userEmail = userEmail;

        setTitle("Vehicle Browser");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel searchPanel = new JPanel(new GridLayout(1, 5, 10, 10));
        JLabel modelLabel = new JLabel("Model:");
        modelField = new JTextField();
        JLabel brandLabel = new JLabel("Brand:");
        brandField = new JTextField();
        searchButton = new JButton("Search");
        manageRentalsButton = new JButton("Manage Rentals");

        searchPanel.add(modelLabel);
        searchPanel.add(modelField);
        searchPanel.add(brandLabel);
        searchPanel.add(brandField);
        searchPanel.add(searchButton);
        searchPanel.add(manageRentalsButton);

        add(searchPanel, BorderLayout.NORTH);

        vehicleTable = new JTable();
        JScrollPane scrollPane = new JScrollPane(vehicleTable);
        add(scrollPane, BorderLayout.CENTER);

        notificationArea = new JTextArea();
        notificationArea.setEditable(false);
        JScrollPane notificationScrollPane = new JScrollPane(notificationArea);
        notificationScrollPane.setBorder(BorderFactory.createTitledBorder("Notifications"));

        clearNotificationsButton = new JButton("Clear Notifications");
        clearNotificationsButton.addActionListener(new ClearNotificationsAction());

        JPanel notificationPanel = new JPanel(new BorderLayout());
        notificationPanel.add(notificationScrollPane, BorderLayout.CENTER);
        notificationPanel.add(clearNotificationsButton, BorderLayout.SOUTH);

        add(notificationPanel, BorderLayout.EAST);

        loadVehicles("", "");
        loadNotifications();

        searchButton.addActionListener(new SearchAction());
        manageRentalsButton.addActionListener(new ManageRentalsAction());

        setLocationRelativeTo(null); 
        setVisible(true);
    }

    private void loadVehicles(String model, String brand) {
        DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"CarID", "Brand", "Model", "Year", "Price/Day", "Available"}, 0
        );

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT * FROM Cars WHERE Model LIKE ? AND Brand LIKE ?"
             )) {

            stmt.setString(1, "%" + model + "%");
            stmt.setString(2, "%" + brand + "%");

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tableModel.addRow(new Object[]{
                        rs.getInt("CarID"),
                        rs.getString("Brand"),
                        rs.getString("Model"),
                        rs.getInt("Year"),
                        rs.getDouble("PricePerDay"),
                        rs.getBoolean("Available") ? "Yes" : "No"
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading vehicles: " + e.getMessage());
        }
        vehicleTable.setModel(tableModel);
    }

    private void loadNotifications() {
        notificationArea.setText(""); 
        
        addNewRentNotifications();
        addUpcomingRentNotifications();
        addReminderNotifications();
    }

    private void addNewRentNotifications() {
        String query = "SELECT c.Model, c.Brand, r.EndDate FROM Rentals r " +
                       "JOIN Cars c ON r.CarID = c.CarID " +
                       "JOIN Customers cu ON r.CustomerID = cu.CustomerID " +
                       "WHERE cu.Email = ? AND DATE(r.StartDate) = CURDATE()";

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, userEmail);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    notificationArea.append("New Rent:\n");
                    notificationArea.append("Car: " + rs.getString("Brand") + " " + rs.getString("Model") + "\n");
                    notificationArea.append("End Date: " + rs.getTimestamp("EndDate") + "\n\n");
                }
            }
        } catch (SQLException e) {
            notificationArea.append("Error fetching new rent notifications: " + e.getMessage() + "\n");
        }
    }

    private void addUpcomingRentNotifications() {
        String query = "SELECT c.Model, c.Brand, r.StartDate FROM Rentals r " +
                       "JOIN Cars c ON r.CarID = c.CarID " +
                       "JOIN Customers cu ON r.CustomerID = cu.CustomerID " +
                       "WHERE cu.Email = ? AND DATE(r.StartDate) > CURDATE() AND DATE(r.StartDate) <= CURDATE() + INTERVAL 3 DAY";

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, userEmail);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    notificationArea.append("Upcoming Rent:\n");
                    notificationArea.append("Car: " + rs.getString("Brand") + " " + rs.getString("Model") + "\n");
                    notificationArea.append("Start Date: " + rs.getTimestamp("StartDate") + "\n\n");
                }
            }
        } catch (SQLException e) {
            notificationArea.append("Error fetching upcoming rent notifications: " + e.getMessage() + "\n");
        }
    }

    private void addReminderNotifications() {
        String query = "SELECT c.Model, c.Brand, r.EndDate, DATEDIFF(r.EndDate, CURDATE()) AS DaysLeft " +
                       "FROM Rentals r " +
                       "JOIN Cars c ON r.CarID = c.CarID " +
                       "JOIN Customers cu ON r.CustomerID = cu.CustomerID " +
                       "WHERE cu.Email = ? AND DATE(r.EndDate) > CURDATE() AND DATEDIFF(r.EndDate, CURDATE()) <= 3";

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, userEmail);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    notificationArea.append("Reminder:\n");
                    notificationArea.append("Car: " + rs.getString("Brand") + " " + rs.getString("Model") + "\n");
                    notificationArea.append("Ends in: " + rs.getInt("DaysLeft") + " day(s)\n\n");
                }
            }
        } catch (SQLException e) {
            notificationArea.append("Error fetching reminders: " + e.getMessage() + "\n");
        }
    }

    
    private class ClearNotificationsAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            notificationArea.setText(""); 
        }
    }

    private class SearchAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String model = modelField.getText();
            String brand = brandField.getText();
            loadVehicles(model, brand);
        }
    }

    
    private class ManageRentalsAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            new Rent(userEmail).setVisible(true); // Replace with your rental management screen
        }
    }
}

