import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class VehicleRentalGUI extends JFrame {

    JTextField customerField, phoneField, daysField, discountField, rentalIdField;
    JComboBox<String> vehicleBox;
    JTextArea outputArea;

    private static final String DB_URL = "jdbc:sqlite:vehicle_rental.db";


    public VehicleRentalGUI() {

        setTitle("Vehicle Rental Portal");
        setSize(850, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        createTable();

        // Customer Panel
        JPanel customerPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        customerPanel.setBorder(BorderFactory.createTitledBorder("Customer Information"));

        customerPanel.add(new JLabel("Customer Name:"));
        customerField = new JTextField();
        customerPanel.add(customerField);

        customerPanel.add(new JLabel("Phone Number:"));
        phoneField = new JTextField();
        customerPanel.add(phoneField);

        // Vehicle Panel
        JPanel vehiclePanel = new JPanel(new GridLayout(1, 2, 10, 10));
        vehiclePanel.setBorder(BorderFactory.createTitledBorder("Vehicle Selection"));

        vehiclePanel.add(new JLabel("Select Vehicle:"));

        vehicleBox = new JComboBox<>();
        vehicleBox.addItem("Car");
        vehicleBox.addItem("Bike");
        vehicleBox.addItem("Premium Vehicle");
       

        vehiclePanel.add(vehicleBox);

        // Rental Panel
        JPanel rentalPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        rentalPanel.setBorder(BorderFactory.createTitledBorder("Rental Information"));

        rentalPanel.add(new JLabel("Number of Days:"));
        daysField = new JTextField();
        rentalPanel.add(daysField);

        rentalPanel.add(new JLabel("Discount (%):"));
        discountField = new JTextField("0");
        rentalPanel.add(discountField);

        // Record Selection Panel
        JPanel recordPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        recordPanel.setBorder(BorderFactory.createTitledBorder("Record Selection"));

        recordPanel.add(new JLabel("Rental ID (update/delete):"));
        rentalIdField = new JTextField();
        recordPanel.add(rentalIdField);

        // Buttons
        JButton calculateButton = new JButton("Calculate Rent");
        JButton saveButton = new JButton("Save Rental");
        JButton updateButton = new JButton("Update Rental");
        JButton deleteButton = new JButton("Delete Rental");
        JButton historyButton = new JButton("View History");
        JButton clearButton = new JButton("Clear");

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(calculateButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(historyButton);
        buttonPanel.add(clearButton);

        // Output Area
        outputArea = new JTextArea(15, 60);
        outputArea.setEditable(false);

        JScrollPane scrollPane = new JScrollPane(outputArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Rental Summary"));

        // Main Panel
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));

        mainPanel.add(customerPanel);
        mainPanel.add(vehiclePanel);
        mainPanel.add(rentalPanel);
        mainPanel.add(recordPanel);
        mainPanel.add(buttonPanel);
        mainPanel.add(scrollPane);

        add(mainPanel);

        // Actions
        calculateButton.addActionListener(e -> calculateRent());
        saveButton.addActionListener(e -> saveRental());
        updateButton.addActionListener(e -> updateRental());
        deleteButton.addActionListener(e -> deleteRental());
        historyButton.addActionListener(e -> viewHistory());
        clearButton.addActionListener(e -> clearFields());

        setVisible(true);
    }

    // Calculate Rent
    private double calculateRent() {

        try {
 
            String customerName = customerField.getText().trim();
            if (customerName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Enter customer name.");
                return 0;
            }

            if (customerName.matches(".*\\d.*")) {
                JOptionPane.showMessageDialog(this, "Customer name must not contain numbers.");
                return 0;
            }

            String phone = phoneField.getText().trim();
            if (!phone.matches("\\d{10}")) {
                JOptionPane.showMessageDialog(this, "Phone number must be exactly 10 digits.");
                return 0;
            }

            int days = Integer.parseInt(daysField.getText());

            if (days <= 0) {
                JOptionPane.showMessageDialog(this, "Days must be greater than zero.");
                return 0;
            }

            double discount = Double.parseDouble(discountField.getText());

            String vehicle = vehicleBox.getSelectedItem().toString();

            double rate;

            switch (vehicle) {
                case "Car":
                    rate = 2000;
                    break;

                case "Bike":
                    rate = 800;
                    break;
               case "truck":
                    rate = 700;
                    break;
                default:
                    rate = 5000;
            }

            double total = rate * days;
            total = total - (total * discount / 100);

            outputArea.setText(
                    "Customer Name : " + customerField.getText() +
                    "\nPhone Number  : " + phone +
                    "\nVehicle        : " + vehicle +
                    "\nDays           : " + days +
                    "\nDiscount       : " + discount + "%" +
                    "\nTotal Rent     : ₹" + total
            );

            return total;

        } catch (Exception e) {

            JOptionPane.showMessageDialog(this, "Invalid input values.");
            return 0;
        }
    }

    // Create Table
    private void createTable() {

        String sql =
                "CREATE TABLE IF NOT EXISTS rentals (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "customerName TEXT," +
                "phoneNumber TEXT," +
                "vehicleType TEXT," +
                "days INTEGER," +
                "discount REAL," +
                "totalAmount REAL)";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {

            stmt.execute(sql);
            ensurePhoneColumn(conn);

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    private void ensurePhoneColumn(Connection conn) {
        try (ResultSet rs = conn.createStatement().executeQuery("PRAGMA table_info(rentals)")) {
            boolean hasPhone = false;

            while (rs.next()) {
                if ("phoneNumber".equals(rs.getString("name"))) {
                    hasPhone = true;
                    break;
                }
            }

            if (!hasPhone) {
                try (Statement alterStmt = conn.createStatement()) {
                    alterStmt.execute("ALTER TABLE rentals ADD COLUMN phoneNumber TEXT");
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    // Save Rental
    private void saveRental() {

        double total = calculateRent();

        if (total == 0)
            return;

        String sql =
                "INSERT INTO rentals(customerName, phoneNumber, vehicleType, days, discount, totalAmount) VALUES(?,?,?,?,?,?)";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, customerField.getText());
            pst.setString(2, phoneField.getText().trim());
            pst.setString(3, vehicleBox.getSelectedItem().toString());
            pst.setInt(4, Integer.parseInt(daysField.getText()));
            pst.setDouble(5, Double.parseDouble(discountField.getText()));
            pst.setDouble(6, total);

            int rows = pst.executeUpdate();

            if (rows > 0) {
                JOptionPane.showMessageDialog(this, "Rental saved successfully!");
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(this,
                    "Save Error:\n" + e.getMessage());

            e.printStackTrace();
        }
    }

    // Update Rental
    private void updateRental() {

        String idText = rentalIdField.getText().trim();

        if (idText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a Rental ID to update.");
            return;
        }

        try {
            int id = Integer.parseInt(idText);
            double total = calculateRent();

            if (total == 0) {
                return;
            }

            String sql = "UPDATE rentals SET customerName=?, phoneNumber=?, vehicleType=?, days=?, discount=?, totalAmount=? WHERE id=?";

            try (Connection conn = DriverManager.getConnection(DB_URL);
                 PreparedStatement pst = conn.prepareStatement(sql)) {

                pst.setString(1, customerField.getText());
                pst.setString(2, phoneField.getText().trim());
                pst.setString(3, vehicleBox.getSelectedItem().toString());
                pst.setInt(4, Integer.parseInt(daysField.getText()));
                pst.setDouble(5, Double.parseDouble(discountField.getText()));
                pst.setDouble(6, total);
                pst.setInt(7, id);

                int rows = pst.executeUpdate();

                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Rental updated successfully!");
                } else {
                    JOptionPane.showMessageDialog(this, "No rental found with ID " + id);
                }
            }

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Rental ID must be a valid number.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Update Error:\n" + e.getMessage());
            e.printStackTrace();
        }
    }

    // Delete Rental
    private void deleteRental() {

        String idText = rentalIdField.getText().trim();

        if (idText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a Rental ID to delete.");
            return;
        }

        try {
            int id = Integer.parseInt(idText);
            String sql = "DELETE FROM rentals WHERE id=?";

            try (Connection conn = DriverManager.getConnection(DB_URL);
                 PreparedStatement pst = conn.prepareStatement(sql)) {

                pst.setInt(1, id);
                int rows = pst.executeUpdate();

                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Rental deleted successfully!");
                    clearFields();
                    rentalIdField.setText("");
                } else {
                    JOptionPane.showMessageDialog(this, "No rental found with ID " + id);
                }
            }

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Rental ID must be a valid number.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Delete Error:\n" + e.getMessage());
            e.printStackTrace();
        }
    }

    // View History
    private void viewHistory() {

        outputArea.setText("");

        String sql = "SELECT * FROM rentals";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            boolean found = false;

            while (rs.next()) {

                found = true;

                outputArea.append(
                        "ID            : " + rs.getInt("id") + "\n" +
                        "Customer Name : " + rs.getString("customerName") + "\n" +
                        "Phone Number  : " + rs.getString("phoneNumber") + "\n" +
                        "Vehicle Type  : " + rs.getString("vehicleType") + "\n" +
                        "Days          : " + rs.getInt("days") + "\n" +
                        "Discount      : " + rs.getDouble("discount") + "%\n" +
                        "Total Amount  : ₹" + rs.getDouble("totalAmount") + "\n" +
                        "--------------------------------------\n"
                );
            }

            if (!found) {
                outputArea.setText("No rental history found.");
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(this,
                    "History Error:\n" + e.getMessage());

            e.printStackTrace();
        }
    }

    // Clear
    private void clearFields() {

        customerField.setText("");
        phoneField.setText("");
        daysField.setText("");
        discountField.setText("0");
        rentalIdField.setText("");
        outputArea.setText("");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VehicleRentalGUI());
    }
}