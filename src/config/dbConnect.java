package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement; // Gikinahanglan para sa RETURN_GENERATED_KEYS

public class dbConnect {

    // -----------------------------------------------------
    // CONNECT TO DATABASE
    // -----------------------------------------------------
    public static Connection connectDB() {
        Connection con = null;
        try {
            Class.forName("org.sqlite.JDBC"); // Load the SQLite JDBC driver
            con = DriverManager.getConnection("jdbc:sqlite:SFM.db"); // Establish connection
            // System.out.println("Connection Successful");
        } catch (Exception e) {
            System.out.println("Connection Failed: " + e.getMessage());
        }
        return con;
    }

    // -----------------------------------------------------
    // ADD RECORD (VOID - Ang imong original function)
    // -----------------------------------------------------
    public void addRecord(String sql, Object... values) {
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < values.length; i++) {
                 if (values[i] instanceof Integer)
                    pstmt.setInt(i + 1, (Integer) values[i]);
                else if (values[i] instanceof Double)
                    pstmt.setDouble(i + 1, (Double) values[i]);
                else if (values[i] instanceof Float)
                    pstmt.setFloat(i + 1, (Float) values[i]);
                else if (values[i] instanceof Long)
                    pstmt.setLong(i + 1, (Long) values[i]);
                else if (values[i] instanceof Boolean)
                    pstmt.setBoolean(i + 1, (Boolean) values[i]);
                else if (values[i] instanceof java.util.Date)
                    pstmt.setDate(i + 1, new java.sql.Date(((java.util.Date) values[i]).getTime()));
                else if (values[i] instanceof java.sql.Date)
                    pstmt.setDate(i + 1, (java.sql.Date) values[i]);
                else if (values[i] instanceof java.sql.Timestamp)
                    pstmt.setTimestamp(i + 1, (java.sql.Timestamp) values[i]);
                else
                    pstmt.setString(i + 1, values[i].toString());
            }

            pstmt.executeUpdate();
            System.out.println("Record added successfully!");
        } catch (SQLException e) {
            System.out.println("Error adding record: " + e.getMessage());
        }
    }
    
    // -----------------------------------------------------
    // ADD RECORD (Returns Generated ID - Gikinahanglan para sa Main Menu)
    // -----------------------------------------------------
    public int addRecordWithIdReturn(String sql, Object... values) {
        int generatedId = -1; 
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            for (int i = 0; i < values.length; i++) {
                if (values[i] == null)
                    pstmt.setNull(i + 1, java.sql.Types.VARCHAR);
                else if (values[i] instanceof Integer)
                    pstmt.setInt(i + 1, (Integer) values[i]);
                else if (values[i] instanceof Double)
                    pstmt.setDouble(i + 1, (Double) values[i]);
                else
                    pstmt.setString(i + 1, values[i].toString());
            }

            pstmt.executeUpdate();
            
            try (ResultSet rs = pstmt.getGeneratedKeys()) {
                if (rs.next()) {
                    generatedId = rs.getInt(1); 
                }
            }
            
            return generatedId;
        } catch (SQLException e) {
            System.out.println("Error adding record: " + e.getMessage());
            return generatedId;
        }
    }

    // -----------------------------------------------------
    // VIEW RECORDS (OLD version - Dili magamit sa main.java)
    // -----------------------------------------------------
    public void viewRecords(String sqlQuery, String[] columnHeaders, String[] columnNames) {
        // ... (This function remains as you provided it, but main.java uses fetchRecords)
    }

    // -----------------------------------------------------
    // UPDATE RECORD (VOID)
    // -----------------------------------------------------
    public void updateRecord(String sql, Object... values) {
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < values.length; i++) {
                if (values[i] instanceof Integer)
                    pstmt.setInt(i + 1, (Integer) values[i]);
                else if (values[i] instanceof Double)
                    pstmt.setDouble(i + 1, (Double) values[i]);
                else if (values[i] instanceof Float)
                    pstmt.setFloat(i + 1, (Float) values[i]);
                else if (values[i] instanceof Long)
                    pstmt.setLong(i + 1, (Long) values[i]);
                else if (values[i] instanceof Boolean)
                    pstmt.setBoolean(i + 1, (Boolean) values[i]);
                else if (values[i] instanceof java.util.Date)
                    pstmt.setDate(i + 1, new java.sql.Date(((java.util.Date) values[i]).getTime()));
                else if (values[i] instanceof java.sql.Date)
                    pstmt.setDate(i + 1, (java.sql.Date) values[i]);
                else if (values[i] instanceof java.sql.Timestamp)
                    pstmt.setTimestamp(i + 1, (java.sql.Timestamp) values[i]);
                else
                    pstmt.setString(i + 1, values[i].toString());
            }

            pstmt.executeUpdate();
            System.out.println("Record updated successfully!");
        } catch (SQLException e) {
            System.out.println("Error updating record: " + e.getMessage());
        }
    }

    // -----------------------------------------------------
    // DELETE RECORD (VOID)
    // -----------------------------------------------------
    public void deleteRecord(String sql, Object... values) {
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < values.length; i++) {
                if (values[i] instanceof Integer)
                    pstmt.setInt(i + 1, (Integer) values[i]);
                else
                    pstmt.setString(i + 1, values[i].toString());
            }

            pstmt.executeUpdate();
            System.out.println("Record deleted successfully!");
        } catch (SQLException e) {
            System.out.println("Error deleting record: " + e.getMessage());
        }
    }

    // -----------------------------------------------------
    // FETCH RECORDS (RETURN AS LIST/MAP - Gikinahanglan para sa Login)
    // -----------------------------------------------------
    public java.util.List<java.util.Map<String, Object>> fetchRecords(String sqlQuery, Object... values) {
        java.util.List<java.util.Map<String, Object>> records = new java.util.ArrayList<>();

        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sqlQuery)) {

            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]);
            }

            ResultSet rs = pstmt.executeQuery();
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            while (rs.next()) {
                java.util.Map<String, Object> row = new java.util.HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    row.put(metaData.getColumnName(i), rs.getObject(i));
                }
                records.add(row);
            }

        } catch (SQLException e) {
            System.out.println("Error fetching records: " + e.getMessage());
        }

        return records;
    }
}