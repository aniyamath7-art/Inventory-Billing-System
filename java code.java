

import java.sql.*;
import java.util.*;

public class POSSystem {
 static final String DB_URL = "jdbc:mysql://localhost:3306/pos_system";
 static final String USER = "root";
 static final String PASS = "Niyamath@123";

 public static void main(String[] args) {
     Scanner sc = new Scanner(System.in);
     try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
         while (true) {
             System.out.println("\n1. Add Product\n2. View Inventory\n3. Create Bill\n4. Exit");
             System.out.print("Choose option: ");
             int choice = sc.nextInt();

             switch (choice) {
                 case 1:
                     addProduct(conn, sc);
                     break;
                 case 2:
                     viewInventory(conn);
                     break;
                 case 3:
                     createBill(conn, sc);
                     break;
                 case 4:
                     return;
                 default:
                     System.out.println("Invalid option.");
             }
         }
     } catch (Exception e) {
         e.printStackTrace();
     }
 }

 static void addProduct(Connection conn, Scanner sc) throws SQLException {
     sc.nextLine();
     System.out.print("Enter product name: ");
     String name = sc.nextLine();
     System.out.print("Enter price: ");
     double price = sc.nextDouble();
     System.out.print("Enter quantity: ");
     int qty = sc.nextInt();

     PreparedStatement ps = conn.prepareStatement("INSERT INTO products(name, price, quantity) VALUES (?, ?, ?)");
     ps.setString(1, name);
     ps.setDouble(2, price);
     ps.setInt(3, qty);
     ps.executeUpdate();
     System.out.println("Product added.");
 }

 static void viewInventory(Connection conn) throws SQLException {
     Statement st = conn.createStatement();
     ResultSet rs = st.executeQuery("SELECT * FROM products");
     System.out.printf("%-5s %-20s %-10s %-10s\n", "ID", "Name", "Price", "Quantity");
     while (rs.next()) {
         System.out.printf("%-5d %-20s %-10.2f %-10d\n",
                 rs.getInt("id"), rs.getString("name"), rs.getDouble("price"), rs.getInt("quantity"));
     }
 }

 static void createBill(Connection conn, Scanner sc) throws SQLException {
     List<Integer> productIds = new ArrayList<>();
     List<Integer> quantities = new ArrayList<>();
     double total = 0;

     while (true) {
         System.out.print("Enter Product ID to add to bill (0 to finish): ");
         int pid = sc.nextInt();
         if (pid == 0) break;

         System.out.print("Enter quantity: ");
         int qty = sc.nextInt();

         PreparedStatement ps = conn.prepareStatement("SELECT * FROM products WHERE id = ?");
         ps.setInt(1, pid);
         ResultSet rs = ps.executeQuery();

         if (rs.next()) {
             int stock = rs.getInt("quantity");
             double price = rs.getDouble("price");
             if (stock >= qty) {
                 productIds.add(pid);
                 quantities.add(qty);
                 total += price * qty;
             } else {
                 System.out.println("Not enough stock.");
             }
         } else {
             System.out.println("Product not found.");
         }
     }

     // Save bill to DB
     PreparedStatement ps = conn.prepareStatement("INSERT INTO sales(total_amount) VALUES (?)", Statement.RETURN_GENERATED_KEYS);
     ps.setDouble(1, total);
     ps.executeUpdate();
     ResultSet keys = ps.getGeneratedKeys();
     keys.next();
     int saleId = keys.getInt(1);

     for (int i = 0; i < productIds.size(); i++) {
         int pid = productIds.get(i);
         int qty = quantities.get(i);

         PreparedStatement p1 = conn.prepareStatement("SELECT price FROM products WHERE id = ?");
         p1.setInt(1, pid);
         ResultSet r1 = p1.executeQuery();
         r1.next();
         double price = r1.getDouble("price");

         PreparedStatement ps2 = conn.prepareStatement("INSERT INTO sale_items(sale_id, product_id, quantity, price) VALUES (?, ?, ?, ?)");
         ps2.setInt(1, saleId);
         ps2.setInt(2, pid);
         ps2.setInt(3, qty);
         ps2.setDouble(4, price * qty);
         ps2.executeUpdate();

         PreparedStatement ps3 = conn.prepareStatement("UPDATE products SET quantity = quantity - ? WHERE id = ?");
         ps3.setInt(1, qty);
         ps3.setInt(2, pid);
         ps3.executeUpdate();
     }

     System.out.printf("Total Amount: Rs. %.2f\n", total);
     System.out.println("Bill saved successfully.");
 }
}
