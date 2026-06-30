
package rentsystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Rent extends JFrame {
    private JTable rentalsTable;
    private JTextField rentIDF,modelField, yearField, startDateField, endDateField, totalPriceField;
    private JButton calculateButton, confirmButton, cancelButton, refreshButton;
    private int customerID;

    public Rent(String userEmail) {
        this.customerID = getCustomerID(userEmail);

        setTitle("Manage Rentals");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        rentalsTable = new JTable();
        JScrollPane scrollPane = new JScrollPane(rentalsTable);
        add(scrollPane, BorderLayout.CENTER);

        JPanel inputPanel = new JPanel(new GridLayout(6, 3, 10, 10));
         JLabel IDla = new JLabel("RentalID:");
        rentIDF = new JTextField();
        JLabel modelLabel = new JLabel("Model:");
        modelField = new JTextField();
        JLabel yearLabel = new JLabel("Year:");
        yearField = new JTextField();
        JLabel startDateLabel = new JLabel("Start Date (YYYY-MM-DD):");
        startDateField = new JTextField();
        JLabel endDateLabel = new JLabel("End Date (YYYY-MM-DD):");
        endDateField = new JTextField();
        JLabel totalPriceLabel = new JLabel("Total Price:");
        totalPriceField = new JTextField();
        totalPriceField.setEditable(false);
        
        inputPanel.add(IDla);
        inputPanel.add(rentIDF);
        inputPanel.add(modelLabel);
        inputPanel.add(modelField);
        inputPanel.add(yearLabel);
        inputPanel.add(yearField);
        inputPanel.add(startDateLabel);
        inputPanel.add(startDateField);
        inputPanel.add(endDateLabel);
        inputPanel.add(endDateField);
        inputPanel.add(totalPriceLabel);
        inputPanel.add(totalPriceField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        calculateButton = new JButton("Calculate Price");
        confirmButton = new JButton("Confirm Rental");
        cancelButton = new JButton("Cancel Rental");
        refreshButton = new JButton("Refresh Rentals");

        buttonPanel.add(calculateButton);
        buttonPanel.add(confirmButton);
        buttonPanel.add(cancelButton);
        buttonPanel.add(refreshButton);

        JPanel southPanel = new JPanel(new BorderLayout(10, 10));
        southPanel.add(inputPanel, BorderLayout.CENTER);
        southPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(southPanel, BorderLayout.SOUTH);
        
        calculateButton.addActionListener(new CalculateAction());
        confirmButton.addActionListener(new ConfirmAction());
        cancelButton.addActionListener(new CancelAction());
        refreshButton.addActionListener(new RefreshAction());

        loadRentals();
        setLocationRelativeTo(null); 
        setVisible(true);
    }

    private int getCustomerID(String email) {
        String query = "SELECT CustomerID FROM Customers WHERE Email = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("CustomerID");
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error retrieving customer ID: " + e.getMessage());
        }
        return -1; 
    }

    private void loadRentals() {
        DefaultTableModel tableModel = new DefaultTableModel(
                new String[]{"ID", "Car Model", "Year", "Start Date", "End Date", "Total Cost", "Overdue Days", "Fee"}, 0
        );

        String query = "SELECT r.RentalID, c.Model, c.Year, r.StartDate, r.EndDate, r.TotalCost, r.OverdueDays, r.Fee " +
                       "FROM Rentals r " +
                       "JOIN Cars c ON r.CarID = c.CarID " +
                       "WHERE r.CustomerID = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, customerID);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tableModel.addRow(new Object[]{
                            rs.getInt("RentalID"),
                            rs.getString("Model"),
                            rs.getInt("Year"),
                            rs.getTimestamp("StartDate"),
                            rs.getTimestamp("EndDate"),
                            rs.getDouble("TotalCost"),
                            rs.getInt("OverdueDays"),
                            rs.getDouble("Fee") });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading rentals: " + e.getMessage());
        }
        rentalsTable.setModel(tableModel);
    }

    private void calculatePrice() {
        String renID = rentIDF.getText().trim();
        String model = modelField.getText().trim();
        String yearText = yearField.getText().trim();
        String startDateText = startDateField.getText().trim();
        String endDateText = endDateField.getText().trim();

        if (renID.isEmpty() || model.isEmpty() || yearText.isEmpty() || startDateText.isEmpty() || endDateText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all fields.");
            return;
        }

        try {
            int year = Integer.parseInt(yearText);
            LocalDate startDate = LocalDate.parse(startDateText);
            LocalDate endDate = LocalDate.parse(endDateText);
            long rentalDays = ChronoUnit.DAYS.between(startDate, endDate);

            if (rentalDays <= 0) {
                JOptionPane.showMessageDialog(this, "End date must be after start date.");
                return;
            }

            String query = "SELECT PricePerDay, Available FROM Cars WHERE Model = ? AND Year = ?";
            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setString(1, model);
                stmt.setInt(2, year);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        boolean available = rs.getBoolean("Available");
                        if (available) {
                            double pricePerDay = rs.getDouble("PricePerDay");
                            double totalPrice = pricePerDay * rentalDays;
                            totalPriceField.setText(String.format("%.2f", totalPrice));
                        } else {
                            JOptionPane.showMessageDialog(this, "Car not available.");
                        }
                    } else {
                        JOptionPane.showMessageDialog(this, "Car not found.");
                    }
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

   private void confirmRental() {
    String rentID = rentIDF.getText().trim();
    String model = modelField.getText().trim();
    String yearText = yearField.getText().trim();
    String startDateText = startDateField.getText().trim();
    String endDateText = endDateField.getText().trim();
    String totalPriceText = totalPriceField.getText().trim();

    if (model.isEmpty() || yearText.isEmpty() || startDateText.isEmpty() || endDateText.isEmpty() || totalPriceText.isEmpty()) {
        JOptionPane.showMessageDialog(this, "Please fill in all fields.");
        return;
    }

    String message = "By confirming this rental, you agree to the following terms:\n" +
                     "- You are responsible for returning the vehicle on time.\n" +
                     "- Late returns may incur additional fees.\n" +
                     "- You will handle the vehicle with care and follow all safety regulations.\n\n" +
                     "Do you accept these terms and wish to proceed with the rental?";

    int result = JOptionPane.showConfirmDialog(this, message, "Rental Agreement", JOptionPane.YES_NO_OPTION);
    if (result == JOptionPane.NO_OPTION) {
        JOptionPane.showMessageDialog(this, "Rental process canceled.");
        return;
    }

    try {
        int year = Integer.parseInt(yearText);
        LocalDate startDate = LocalDate.parse(startDateText);
        LocalDate endDate = LocalDate.parse(endDateText);
        LocalDate currentDate = LocalDate.now();

        String status = startDate.isAfter(currentDate) ? "pending" : "active";

        String query = "INSERT INTO Rentals (RentalID,CustomerID, CarID, StartDate, EndDate, TotalCost, OverdueDays, Fee) " +
                       "SELECT ?, ?, CarID, ?, ?, ?, 0, 0 FROM Cars WHERE Model = ? AND Year = ? AND Available = 1";

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, rentID);
            stmt.setInt(2, customerID);
            stmt.setTimestamp(3, Timestamp.valueOf(startDate.atStartOfDay()));
            stmt.setTimestamp(4, Timestamp.valueOf(endDate.atStartOfDay()));
            stmt.setDouble(5, Double.parseDouble(totalPriceText));
            stmt.setString(6, model);
            stmt.setInt(7, year);

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                String updateCarStatus = "UPDATE Cars SET Available = 0 WHERE Model = ? AND Year = ?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateCarStatus)) {
                    updateStmt.setString(1, model);
                    updateStmt.setInt(2, year);
                    updateStmt.executeUpdate();
                }

                JOptionPane.showMessageDialog(this, "Rental confirmed!");
                loadRentals();
            } else {
                JOptionPane.showMessageDialog(this, "Car not available or already rented.");
            }
        }
    } catch (Exception e) {
        JOptionPane.showMessageDialog(this, "Error confirming rental: " + e.getMessage());
    }
    
}

private void cancelRental() {
    int selectedRow = rentalsTable.getSelectedRow();
    if (selectedRow == -1) {
        JOptionPane.showMessageDialog(this, "Please select a rental to cancel.");
        return;
    }

    int rentalID = (int) rentalsTable.getValueAt(selectedRow, 0);
    String query = "DELETE FROM Rentals WHERE RentalID = ?";

    try (Connection conn = Database.getConnection();
         PreparedStatement stmt = conn.prepareStatement(query)) {

        stmt.setInt(1, rentalID);
        int rowsAffected = stmt.executeUpdate();

        if (rowsAffected > 0) {
            String updateCarStatus = "UPDATE Cars SET Available = 1 WHERE CarID = (SELECT CarID FROM Rentals WHERE RentalID = ?)";
            try (PreparedStatement updateStmt = conn.prepareStatement(updateCarStatus)) {
                updateStmt.setInt(1, rentalID);
                updateStmt.executeUpdate();
            }

            JOptionPane.showMessageDialog(this, "Rental canceled successfully.");
            loadRentals();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to cancel the rental.");
        }
    } catch (SQLException e) {
        JOptionPane.showMessageDialog(this, "Error canceling rental: " + e.getMessage());
    }
}

private void refreshRentals() {
    loadRentals();
}
private class CalculateAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        calculatePrice();
    }
}

private class ConfirmAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        confirmRental();
    }
}

private class CancelAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        cancelRental();
    }
}

private class RefreshAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        refreshRentals();
    }
}

}
