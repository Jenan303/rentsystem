
package rentsystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.*;



public class Admin extends JFrame {
    
    private JTable carTable, rentalTable;
    private JTextArea notificationArea;
    private JButton refreshCarsButton, refreshRentalsButton, markResolvedButton, generateInvoiceButton, markAsReturnedButton, generateReportButton;
    private JButton addCarButton, editCarButton, deleteCarButton, toggleAvailabilityButton;

    
    public Admin() {

        setTitle("Admin Dashboard");
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        JPanel carPanel = new JPanel(new BorderLayout(10, 10));
        
        carTable = new JTable();
        JScrollPane carScrollPane = new JScrollPane(carTable);
        JPanel carButtonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        refreshCarsButton = new JButton("Refresh Cars");
        addCarButton = new JButton("Add Car");
        editCarButton = new JButton("Edit Car");
        deleteCarButton = new JButton("Delete Car");
        toggleAvailabilityButton = new JButton("Toggle Availability");

        carButtonsPanel.add(refreshCarsButton);
        carButtonsPanel.add(addCarButton);
        carButtonsPanel.add(editCarButton);
        carButtonsPanel.add(deleteCarButton);
        carButtonsPanel.add(toggleAvailabilityButton);

        carPanel.add(new JLabel("Car Inventory", JLabel.CENTER), BorderLayout.NORTH);
        carPanel.add(carScrollPane, BorderLayout.CENTER);
        carPanel.add(carButtonsPanel, BorderLayout.SOUTH);

        JPanel rentalPanel = new JPanel(new BorderLayout(10, 10));
        rentalTable = new JTable();
        JScrollPane rentalScrollPane = new JScrollPane(rentalTable);
        JPanel rentalButtonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        refreshRentalsButton = new JButton("Refresh Rentals");
        generateInvoiceButton = new JButton("Generate Invoice");
        markAsReturnedButton = new JButton("Mark as Returned");
        generateReportButton = new JButton("Generate Report");

        rentalButtonsPanel.add(refreshRentalsButton);
        rentalButtonsPanel.add(generateInvoiceButton);
        rentalButtonsPanel.add(markAsReturnedButton);
        rentalButtonsPanel.add(generateReportButton);

        rentalPanel.add(new JLabel("Rental History", JLabel.CENTER), BorderLayout.NORTH);
        rentalPanel.add(rentalScrollPane, BorderLayout.CENTER);
        rentalPanel.add(rentalButtonsPanel, BorderLayout.SOUTH);

        JPanel notificationPanel = new JPanel(new BorderLayout(10, 10));
        notificationArea = new JTextArea(10, 30);
        notificationArea.setEditable(false);
        JScrollPane notificationScrollPane = new JScrollPane(notificationArea);

        markResolvedButton = new JButton("Mark Resolved");

        notificationPanel.add(new JLabel("Notifications", JLabel.CENTER), BorderLayout.NORTH);
        notificationPanel.add(notificationScrollPane, BorderLayout.CENTER);
        notificationPanel.add(markResolvedButton, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, carPanel, rentalPanel);
        splitPane.setDividerLocation(350);

        add(splitPane, BorderLayout.CENTER);
        add(notificationPanel, BorderLayout.EAST);

        refreshCarsButton.addActionListener(new RefreshCarsAction());
        refreshRentalsButton.addActionListener(new RefreshRentalsAction());
        markResolvedButton.addActionListener(new MarkResolvedAction());
        generateInvoiceButton.addActionListener(new GenerateInvoiceAction());
        markAsReturnedButton.addActionListener(new MarkAsReturnedAction());
        generateReportButton.addActionListener(new GenerateReportAction());
        addCarButton.addActionListener(new AddCarAction());
        editCarButton.addActionListener(new EditCarAction());
        deleteCarButton.addActionListener(new DeleteCarAction());
        toggleAvailabilityButton.addActionListener(new ToggleAvailabilityAction());

        loadCars();
        loadRentals();
        loadNotifications();
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void loadCars() {

        DefaultTableModel carModel = new DefaultTableModel(
                new String[]{"CarID", "Brand", "Model", "Year", "Price/Day", "Available"}, 0
        );
        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM Cars")) {

            while (rs.next()) {
                carModel.addRow(new Object[]{

                        rs.getInt("CarID"),
                        rs.getString("Brand"),
                        rs.getString("Model"),
                        rs.getInt("Year"),
                        rs.getDouble("PricePerDay"),
                        rs.getBoolean("Available") ? "Yes" : "No"  });
            }
        } 
        catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading cars: " + e.getMessage());  }

        carTable.setModel(carModel);
    }


    private void loadRentals() {

        DefaultTableModel rentalModel = new DefaultTableModel(
                new String[]{ "RentalID","CustomerID", "CarID", "StartDate", "EndDate", "TotalCost"}, 0
        );

        try (Connection conn = Database.getConnection();

             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM Rentals")) {

            while (rs.next()) {
                rentalModel.addRow(new Object[]{

                        rs.getInt("RentalID"),
                        rs.getInt("CustomerID"),
                        rs.getInt("CarID"),
                        rs.getTimestamp("StartDate"),
                        rs.getTimestamp("EndDate"),
                        rs.getDouble("TotalCost") });
            }
        }
        catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading rentals: " + e.getMessage()); }
        rentalTable.setModel(rentalModel);
    }

    private void loadNotifications() {

        notificationArea.setText("");

        String overdueQuery = "SELECT r.CustomerID, c.Model, c.Year, r.EndDate " +
                "FROM Rentals r JOIN Cars c ON r.CarID = c.CarID " +
                "WHERE r.EndDate < CURRENT_TIMESTAMP";

        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(overdueQuery)) {
            notificationArea.append("Overdue Rentals:\n");

      while (rs.next()) {
         notificationArea.append("CustomerID: " + rs.getInt("CustomerID") + ", Car: " + rs.getString("Model") + ", Due Date: " + rs.getTimestamp("EndDate") + "\n");
            }
        } 
        catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading notifications: " + e.getMessage());  }
    }
    

    private class RefreshCarsAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            loadCars(); }
    }


    private class RefreshRentalsAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            loadRentals(); }
    }
    
    
    private class MarkResolvedAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            notificationArea.setText("");
            JOptionPane.showMessageDialog(Admin.this, "All notifications marked as resolved!");}
    }


  private class GenerateInvoiceAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        String rentalIdString = JOptionPane.showInputDialog("Enter RentalID to generate invoice:");

        if (rentalIdString == null) {
            JOptionPane.showMessageDialog(Admin.this, "Operation canceled.");
            return; }
        try {
            int rentalId = Integer.parseInt(rentalIdString);
            String query = "SELECT r.RentalID, CONCAT(c.FirstName, ' ', c.LastName) AS CustomerName, " +
                           "car.Model, r.StartDate, r.EndDate, r.TotalCost, r.OverdueDays, r.Fee " +
                           "FROM Rentals r " +
                           "JOIN Customers c ON r.CustomerID = c.CustomerID " +
                           "JOIN Cars car ON r.CarID = car.CarID " +
                           "WHERE r.RentalID = ?";
            
        try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {
                 stmt.setInt(1, rentalId);

           try (ResultSet rs = stmt.executeQuery()) {
             if (rs.next()) {
                String invoice = String.format("Invoice for RentalID: %d\n" +"Customer Name: %s\n" + "Car Model: %s\n" 
                       +"Start Date: %s\n" +"End Date: %s\n" + "Total Cost: $%.2f\n" +
                        "Overdue Days: %d\n" +"Fee: $%.2f\n" + "Grand Total: $%.2f",

                                rs.getInt("RentalID"),
                                rs.getString("CustomerName"),
                                rs.getString("Model"),
                                rs.getTimestamp("StartDate"),
                                rs.getTimestamp("EndDate"),
                                rs.getDouble("TotalCost"),
                                rs.getInt("OverdueDays"),
                                rs.getDouble("Fee"),
                                rs.getDouble("TotalCost") + rs.getDouble("Fee"));

             JTextArea textArea = new JTextArea(invoice);
             textArea.setEditable(false);
             JOptionPane.showMessageDialog(Admin.this, new JScrollPane(textArea), "Invoice", JOptionPane.INFORMATION_MESSAGE);
            }
                   else {  JOptionPane.showMessageDialog(Admin.this, "Rental not found."); }
                }
            }
        } 
        catch (NumberFormatException ex) { JOptionPane.showMessageDialog(Admin.this, "Invalid RentalID format.");} 
        catch (SQLException ex) {  JOptionPane.showMessageDialog(Admin.this, "Error generating invoice: " + ex.getMessage());
        }

    }

}

    
private class MarkAsReturnedAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        String rentalIdString = JOptionPane.showInputDialog("Enter RentalID of the rental to mark as returned:");

        if (rentalIdString == null) {
            JOptionPane.showMessageDialog(null, "Operation canceled.");
            return;
        }
        try {
            int rentalId = Integer.parseInt(rentalIdString);
            String query = "UPDATE Rentals " + "SET OverdueDays = CASE WHEN CURRENT_DATE > EndDate THEN DATEDIFF(CURRENT_DATE, EndDate) ELSE 0 END, " +
                            "    Fee = CASE WHEN CURRENT_DATE > EndDate THEN (DATEDIFF(CURRENT_DATE, EndDate) * 50) ELSE 0 END " +
                             "WHERE RentalID = ?";

            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setInt(1, rentalId);
                int rowsAffected = stmt.executeUpdate();

                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null, "Rental marked as returned successfully.");} 
                else { JOptionPane.showMessageDialog(null, "Rental not found."); }
            }

        } 
        catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(null, "Invalid RentalID format.");
        } 
        catch (SQLException ex) {
            JOptionPane.showMessageDialog(null, "Error marking rental as returned: " + ex.getMessage());
        }
    }
}

    private class GenerateReportAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        StringBuilder report = new StringBuilder("Rental Report:\n\n");
        report.append("RentalID | Customer Name | Car Model | Start Date | End Date | Total Cost | Overdue Days | Fee | Status\n");

        String query = "SELECT r.RentalID, CONCAT(c.FirstName, ' ', c.LastName) AS CustomerName, " +
                       "car.Model, r.StartDate, r.EndDate, r.TotalCost, r.OverdueDays, r.Fee, " + "CASE " +
                       "  WHEN r.OverdueDays > 0 THEN 'Overdue' " + "  WHEN CURRENT_DATE < r.StartDate THEN 'Pending' " +
                       "  WHEN CURRENT_DATE BETWEEN r.StartDate AND r.EndDate THEN 'Active' " + "  ELSE 'Completed' " +
                       "END AS Status " +  "FROM Rentals r " + "JOIN Customers c ON r.CustomerID = c.CustomerID " +
                       "JOIN Cars car ON r.CarID = car.CarID";

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                report.append(String.format("%-10d | %-15s | %-15s | %-15s | %-15s | %-10.2f | %-12d | %-5.2f | %-10s\n",
                        rs.getInt("RentalID"),
                        rs.getString("CustomerName"),
                        rs.getString("Model"),
                        rs.getTimestamp("StartDate"),
                        rs.getTimestamp("EndDate"),
                        rs.getDouble("TotalCost"),
                        rs.getInt("OverdueDays"),
                        rs.getDouble("Fee"),
                        rs.getString("Status")));
            }

            JTextArea textArea = new JTextArea(report.toString());
            textArea.setEditable(false);
            JOptionPane.showMessageDialog(null, new JScrollPane(textArea), "Rental Report", JOptionPane.INFORMATION_MESSAGE);
        } 
        catch (SQLException ex) {
            JOptionPane.showMessageDialog(null, "Error generating report: " + ex.getMessage());  }
    }}


private class AddCarAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        String carIdString = JOptionPane.showInputDialog("Enter carID:");
        String model = JOptionPane.showInputDialog("Enter car model:");
        String brand = JOptionPane.showInputDialog("Enter car brand:");
        String yearString = JOptionPane.showInputDialog("Enter car year:");
        String pricePerDayString = JOptionPane.showInputDialog("Enter price per day:");

        if (model == null || brand == null || yearString == null || pricePerDayString == null) {
            JOptionPane.showMessageDialog(null, "Operation canceled.");
            return;}
        
        try {
            int year = Integer.parseInt(yearString);
            int carId = Integer.parseInt(carIdString);
            double pricePerDay = Double.parseDouble(pricePerDayString);
            String query = "INSERT INTO Cars (CarID,Model, Brand, Year, PricePerDay, Available) VALUES (?,?, ?, ?, ?, ?)";

            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {

                stmt.setInt(1, carId);
                stmt.setString(2, model);
                stmt.setString(3, brand);
                stmt.setInt(4, year);
                stmt.setDouble(5, pricePerDay);
                stmt.setBoolean(6, true); 
                
                int rowsAffected = stmt.executeUpdate();

                if (rowsAffected > 0) { JOptionPane.showMessageDialog(null, "Car added successfully."); } 
                
                else { JOptionPane.showMessageDialog(null, "Failed to add car.");}
            }
        } 
        catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(null, "Invalid year or price format.");
        } 
        catch (SQLException ex) {
            JOptionPane.showMessageDialog(null, "Error adding car: " + ex.getMessage()); }
    }
}

private class EditCarAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        String carIdString = JOptionPane.showInputDialog("Enter CarID of the car to edit:");

        if (carIdString == null) {
            JOptionPane.showMessageDialog(null, "Operation canceled.");
            return;  }

        try {
            int carId = Integer.parseInt(carIdString);
            String fetchQuery = "SELECT Model, Brand, Year, PricePerDay FROM Cars WHERE CarID = ?";

         try (Connection conn = Database.getConnection();
             PreparedStatement fetchStmt = conn.prepareStatement(fetchQuery)) {
             fetchStmt.setInt(1, carId);

           try (ResultSet rs = fetchStmt.executeQuery()) {
              if (rs.next()) {

                String model = JOptionPane.showInputDialog("Enter new car model:", rs.getString("Model"));
                String brand = JOptionPane.showInputDialog("Enter new car brand:", rs.getString("Brand"));
                String yearString = JOptionPane.showInputDialog("Enter new car year:", rs.getInt("Year"));
                String pricePerDayString = JOptionPane.showInputDialog("Enter new price per day:", rs.getDouble("PricePerDay"));

              if (model == null || brand == null || yearString == null || pricePerDayString == null) {
                  JOptionPane.showMessageDialog(null, "Operation canceled.");
                       return;}

                int year = Integer.parseInt(yearString);
                double pricePerDay = Double.parseDouble(pricePerDayString);
                String updateQuery = "UPDATE Cars SET Model = ?, Brand = ?, Year = ?, PricePerDay = ? WHERE CarID = ?";

          try (PreparedStatement updateStmt = conn.prepareStatement(updateQuery)) {
                updateStmt.setString(1, model);
                updateStmt.setString(2, brand);
                updateStmt.setInt(3, year);
                updateStmt.setDouble(4, pricePerDay);
                updateStmt.setInt(5, carId);

             int rowsAffected = updateStmt.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null,"Car details updated successfully."); }
                else {
                    JOptionPane.showMessageDialog(null,"Failed to update car details.");   }
         }
       }
              else {   JOptionPane.showMessageDialog(null, "Car not found.");  }
                }
            }
        } 
        catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(null, "Invalid CarID, year, or price format."); 
        } 
        catch (SQLException ex) {
            JOptionPane.showMessageDialog(null, "Error editing car: " + ex.getMessage());
         }
    }
}


private class DeleteCarAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        String carIdString = JOptionPane.showInputDialog("Enter CarID of the car to delete:");

        if (carIdString == null) {
            JOptionPane.showMessageDialog(null,  "Operation canceled.");
            return;  }

        try {
          int carId = Integer.parseInt(carIdString);
          String query = "DELETE FROM Cars WHERE CarID = ?";

          try (Connection conn = Database.getConnection();
              PreparedStatement stmt = conn.prepareStatement(query)) {

                stmt.setInt(1, carId);
                int rowsAffected = stmt.executeUpdate();

                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null,  "Car deleted successfully.");
                }
                else { JOptionPane.showMessageDialog(null,  "Car not found or already deleted.");  }
            }
        }
        catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(null,  "Invalid CarID format.");
        } 
        catch (SQLException ex) {
            JOptionPane.showMessageDialog(null, "Error deleting car: " + ex.getMessage());
        }
    }
}

    private class ToggleAvailabilityAction implements ActionListener {
    @Override
    public void actionPerformed(ActionEvent e) {
        String carIdString = JOptionPane.showInputDialog("Enter CarID of the car to toggle availability:");

        if (carIdString == null) {
            JOptionPane.showMessageDialog(null, "Operation canceled.");
            return;
        }

        try {

            int carId = Integer.parseInt(carIdString);
            String query = "UPDATE Cars SET Available = NOT Available WHERE CarID = ?";

            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setInt(1, carId);
                int rowsAffected = stmt.executeUpdate();

                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null, "Car availability toggled successfully."); 
                } 
                else {  JOptionPane.showMessageDialog(null, "Car not found."); }
            }
        } 
        catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(null, "Invalid CarID format.");
        } 
        catch (SQLException ex) {
            JOptionPane.showMessageDialog(null, "Error toggling availability: " + ex.getMessage());
        }
    }
}    
    }
