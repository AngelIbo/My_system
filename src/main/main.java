package main;

import config.dbConnect;
import java.util.Scanner;
import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;
import java.time.LocalDate; 
import java.util.stream.Collectors;
import main.PasswordUtils; // Ensure this class exists and has hashPassword/verifyPassword methods

public class main {

    private static dbConnect db = new dbConnect();
    private static final Scanner sc = new Scanner(System.in); 
    private static Map<String, Object> currentUser = null; 
    
    
    private static final Map<String, Double> COURSE_FEES = new LinkedHashMap<>();
    
    static {
        COURSE_FEES.put("BSIT", 15000.00); 
        COURSE_FEES.put("BSBA", 13500.00); 
        COURSE_FEES.put("EDUCATION", 12000.00); 
        COURSE_FEES.put("CRIMINOLOGY", 14000.00);
        COURSE_FEES.put("HOSPITALITY", 14500.00); 
        COURSE_FEES.put("BUSINESS ADMINISTRATION", 14000.00); 
        COURSE_FEES.put("TOURISM MANAGEMENT", 13800.00);
    }
    
    public static void main(String[] args) {
        
        while (true) {
            
            // --- MAIN MENU (Before Login) ---
            if (currentUser == null) {
                System.out.println("\n=== Student Fees Management ===");
                System.out.println("1. Register User ");
                System.out.println("2. Login");
                System.out.println("3. Exit");
                System.out.print("Enter choice: ");

                int choice = getValidInt(sc);

                switch (choice) {
                    case 1:
                        addUser(sc); 
                        break;
                    case 2:
                        login(sc);
                        break;
                    case 3:
                        System.out.println("👋 Exiting program...");
                        sc.close();
                        return;
                    default:
                        System.out.println("❌ Invalid choice. Try again.");
                        break;
                }
            } else {
                displayUserMenu(sc);
            }
        }
    }
    
    // =====================================================
    // LOGIN / LOGOUT FUNCTIONS
    // =====================================================
    
    private static void login(Scanner sc) {
        System.out.println("\n--- LOGIN ---");
        System.out.print("Enter Username: ");
        String uname = sc.nextLine();
        System.out.print("Enter Password: ");
        String upass = sc.nextLine();
        
        // ** MODIFIED FOR PASSWORD HASHING **
        String sql = "SELECT id, username, usertype, password FROM users WHERE username = ?";
        List<Map<String, Object>> users = db.fetchRecords(sql, uname);
        
        if (!users.isEmpty()) {
            Map<String, Object> userRecord = users.get(0);
            String storedHash = (String) userRecord.get("password"); 
            
            if (PasswordUtils.verifyPassword(upass, storedHash)) {
                userRecord.remove("password"); 
                currentUser = userRecord;
                System.out.println("✅ Login Successful! Welcome, " + currentUser.get("username") + " (" + currentUser.get("usertype") + ")");
            } else {
                System.out.println("❌ Invalid Username or Password.");
            }
        } else {
            System.out.println("❌ Invalid Username or Password.");
        }
    }
    
    private static void logout() {
        currentUser = null;
        System.out.println("👋 Logged out successfully.");
    }
    
    // =====================================================
    // USER MENU (ADMIN/REGISTRAR/STUDENT)
    // =====================================================
    private static void displayUserMenu(Scanner sc) {
        String userType = (String) currentUser.get("usertype");
        
        System.out.println("\n=== " + userType.toUpperCase() + " MENU ===");
        
        if (userType.equals("admin") || userType.equals("registrar")) {
            // Admin/Registrar Menu
            System.out.println("1. View All Students (Fees and Balances)"); 
            System.out.println("2. Record Payment (Directly adds to balance)"); 
            System.out.println("3. APPROVE PENDING PAYMENTS"); 
            System.out.println("4. View All Payments"); 
            System.out.println("5. Logout"); 
            System.out.print("Enter choice: ");
            
            int choice = getValidInt(sc);
            switch (choice) {
                case 1: viewAllStudents(); break; 
                case 2: recordPayment(sc); break;
                case 3: approvePayments(sc); break; 
                case 4: viewAllPayments(); break; 
                case 5: logout(); break;
                default: System.out.println("❌ Invalid choice. Try again.");
            }
            
        } else if (userType.equals("student")) {
            // Student Menu
            System.out.println("1. View My Fees/Balance"); 
            System.out.println("2. Logout");
            System.out.print("Enter choice: ");
            
            int choice = getValidInt(sc);
            switch (choice) {
                case 1: viewMyFees(); break; 
                case 2: logout(); break;
                default: System.out.println("❌ Invalid choice. Try again.");
            }
        }
    }

    // -----------------------------------------------------
    // ADMIN/REGISTRAR FEATURE: APPROVE PENDING PAYMENTS
    // -----------------------------------------------------
    private static void approvePayments(Scanner sc) {
        System.out.println("\n--- APPROVE PENDING PAYMENTS ---");
        
        String sql = "SELECT p.payment_id, s.student_id, s.fullname, p.amount, p.payment_date, s.amountpaid AS current_paid "
                   + "FROM payments p JOIN students s ON p.student_id = s.student_id "
                   + "WHERE p.payment_status = 'PENDING' ORDER BY p.payment_id ASC";
        
        List<Map<String, Object>> pendingPayments = db.fetchRecords(sql);
        
        if (pendingPayments.isEmpty()) {
            System.out.println("✅ No pending payments to approve.");
            return;
        }

        System.out.println("PENDING PAYMENTS:");
        System.out.printf("%-4s | %-5s | %-20s | %-12s | %s\n", 
                          "ID", "S.ID", "STUDENT NAME", "AMOUNT (₱)", "DATE");
        System.out.println("---------------------------------------------------------------");

        for (Map<String, Object> p : pendingPayments) {
            System.out.printf("%-4s | %-5s | %-20s | ₱%-11.2f | %s\n",
                              p.get("payment_id"), p.get("student_id"), p.get("fullname"), 
                              ((Number) p.get("amount")).doubleValue(), p.get("payment_date"));
        }

        System.out.print("\nEnter Payment ID to APPROVE (or 0 to cancel): ");
        int paymentId = getValidInt(sc);

        if (paymentId == 0) {
            System.out.println("Operation cancelled.");
            return;
        }
        
        Map<String, Object> selectedPayment = pendingPayments.stream()
            .filter(p -> ((Number) p.get("payment_id")).intValue() == paymentId)
            .findFirst()
            .orElse(null);

        if (selectedPayment == null) {
            System.out.println("❌ Error: Invalid or non-pending Payment ID entered.");
            return;
        }

        int studentId = (Integer) selectedPayment.get("student_id");
        double paymentAmount = ((Number) selectedPayment.get("amount")).doubleValue();
        double currentPaid = ((Number) selectedPayment.get("current_paid")).doubleValue();
        double newAmountPaid = currentPaid + paymentAmount;

        // 4. Update the payment status to APPROVED
        String updatePaymentSql = "UPDATE payments SET payment_status = 'APPROVED' WHERE payment_id = ?";
        db.updateRecord(updatePaymentSql, paymentId);

        // 5. Update the student's amountpaid
        String updateStudentSql = "UPDATE students SET amountpaid = ? WHERE student_id = ?";
        db.updateRecord(updateStudentSql, newAmountPaid, studentId);

        System.out.println("\n✅ Payment ID " + paymentId + " for Student ID " + studentId + " APPROVED!");
        System.out.println("   ₱" + paymentAmount + " has been added to their paid amount.");
    }

    // -----------------------------------------------------
    // ADMIN/REGISTRAR FEATURE: RECORD PAYMENT (Direct)
    // -----------------------------------------------------
    private static void recordPayment(Scanner sc) {
        System.out.println("\n--- RECORD PAYMENT (Direct) ---");
        System.out.print("Enter Student ID to pay: ");
        int studentId = getValidInt(sc);
        
        String selectSql = "SELECT u.id, s.fullname, s.fee, s.amountpaid FROM users u JOIN students s ON u.id = s.student_id WHERE u.id = ? AND u.usertype = 'student'";
        List<Map<String, Object>> records = db.fetchRecords(selectSql, studentId);
        
        if (records.isEmpty()) {
            System.out.println("❌ Error: Student ID " + studentId + " not found or is not a student.");
            return;
        }
        
        Map<String, Object> student = records.get(0);
        double currentAmountPaid = ((Number) student.get("amountpaid")).doubleValue();
        double totalFee = ((Number) student.get("fee")).doubleValue();
        double balance = totalFee - currentAmountPaid;

        System.out.println("Student: " + student.get("fullname"));
        System.out.println("Total Fee: ₱" + totalFee);
        System.out.println("Current Balance: ₱" + balance);
        
        if (balance <= 0) {
            System.out.println("✅ Student has no outstanding balance. (STATUS: SUCCESS)");
            return;
        }
        
        System.out.print("Enter Amount to Pay: ₱");
        double paymentAmount = getValidDouble(sc);

        if (paymentAmount <= 0) {
            System.out.println("❌ Payment amount must be positive.");
            return;
        }
        
        if (paymentAmount > balance) {
            System.out.println("⚠️ Payment amount exceeds the remaining balance of ₱" + balance + ". Processing maximum balance.");
            paymentAmount = balance;
        }
        
        double newAmountPaid = currentAmountPaid + paymentAmount;
        double newBalance = totalFee - newAmountPaid; 
        
        // 1. Update students table
        String updateStudentSql = "UPDATE students SET amountpaid = ? WHERE student_id = ?";
        db.updateRecord(updateStudentSql, newAmountPaid, studentId);
        
        // 2. Insert into payments history table with APPROVED status
        String paymentInsertSql = "INSERT INTO payments (student_id, amount, payment_date, payment_status) VALUES (?, ?, ?, ?)";
        db.addRecordWithIdReturn(paymentInsertSql, studentId, paymentAmount, LocalDate.now().toString(), "APPROVED");

        System.out.println("✅ Payment of ₱" + paymentAmount + " recorded successfully!");
        System.out.println("New Balance for ID " + studentId + ": ₱" + newBalance);
        
        if (newBalance <= 0) {
            System.out.println("Status: SUCCESS (Fully Paid)");
        } else {
            System.out.println("Status: PENDING (Still has ₱" + newBalance + " remaining)");
        }
    }

    // -----------------------------------------------------
    // ADMIN/REGISTRAR FEATURE: VIEW ALL PAYMENTS 
    // -----------------------------------------------------
    private static void viewAllPayments() {
        String sql = "SELECT p.payment_id, s.fullname, s.course, s.fee, p.amount, p.payment_date, p.payment_status "
                   + "FROM payments p "
                   + "JOIN students s ON p.student_id = s.student_id "
                   + "ORDER BY p.payment_id DESC";

        List<Map<String, Object>> payments = db.fetchRecords(sql);
        
        if (payments.isEmpty()) {
            System.out.println("⚠️ No payment records found in the database.");
            return;
        }

        System.out.println("\n=== All Payment Transactions ===");
        // Print Header 
        System.out.printf("%-4s | %-10s | %-20s | %-20s | %-8s | %-15s | %s\n", 
                          "ID", "DATE", "STUDENT NAME", "COURSE", "TOTAL FEE", "PAYMENT AMOUNT", "STATUS");
        System.out.println("---------------------------------------------------------------------------------------------------------------------");

        for (Map<String, Object> p : payments) {
            double totalFee = p.get("fee") instanceof Number ? ((Number) p.get("fee")).doubleValue() : 0.0;
            double paymentAmount = p.get("amount") instanceof Number ? ((Number) p.get("amount")).doubleValue() : 0.0;

            System.out.printf("%-4s | %-10s | %-20s | %-20s | ₱%-7.2f | ₱%-14.2f | %s\n",
                              p.get("payment_id"), p.get("payment_date"), p.get("fullname"), p.get("course"), totalFee, paymentAmount, p.get("payment_status"));
        }
    }


    // -----------------------------------------------------
    // STUDENT FEATURE: VIEW MY FEES/BALANCE 
    // -----------------------------------------------------
    private static void viewMyFees() {
        Integer studentId = (Integer) currentUser.get("id");
        
        // SQL now selects s.email
        String sql = "SELECT u.id, s.fullname, s.email, s.course, s.fee, s.amountpaid FROM users u JOIN students s ON u.id = s.student_id WHERE u.id = ?";
        List<Map<String, Object>> records = db.fetchRecords(sql, studentId);

        if (!records.isEmpty()) {
            Map<String, Object> u = records.get(0);
            
            double totalFee = u.get("fee") instanceof Number ? ((Number) u.get("fee")).doubleValue() : 0.0;
            double amountPaid = u.get("amountpaid") instanceof Number ? ((Number) u.get("amountpaid")).doubleValue() : 0.0;
            double balance = totalFee - amountPaid;
            
            String pendingSql = "SELECT SUM(amount) AS pending_total FROM payments WHERE student_id = ? AND payment_status = 'PENDING'";
            List<Map<String, Object>> pendingRecords = db.fetchRecords(pendingSql, studentId);
            double pendingPayment = 0.0;
            if (!pendingRecords.isEmpty() && pendingRecords.get(0).get("pending_total") != null) {
                pendingPayment = ((Number) pendingRecords.get(0).get("pending_total")).doubleValue();
            }

            String status;
            if (balance <= 0) {
                status = "SUCCESS (Fully Paid)";
            } else if (amountPaid > 0 || pendingPayment > 0) {
                status = "PENDING";
            } else {
                status = "UNPAID (No Payments Made)"; 
            }
            
            System.out.println("\n=== My Fee Details ===");
            System.out.println("Student ID: " + u.get("id")); 
            System.out.println("Name: " + u.get("fullname")); 
            System.out.println("Email: " + u.get("email")); // Displaying email
            System.out.println("Course: " + u.get("course")); 
            System.out.println("Total Fee: ₱" + totalFee);
            System.out.println("-------------------------");
            System.out.println("Amount Paid (Approved): ₱" + amountPaid);
            if (pendingPayment > 0) {
                System.out.println("Pending Payment (For Approval): ₱" + pendingPayment);
            }
            System.out.println("Outstanding Balance: ₱" + balance);
            System.out.println("Payment Status: " + status);
        } else {
            System.out.println("❌ Error retrieving your details. Please contact the Registrar.");
        }
    }
    
    // -----------------------------------------------------
    // ADD USER (FINALIZED WITH HASHING & PENDING PAYMENT LOGIC) 
    // -----------------------------------------------------
    private static void addUser(Scanner sc) {
        boolean addMore = true;
        while (addMore) { 
            System.out.println("\n--- REGISTER USER ---");
            
            String utype = null;
            
            // 1. Get and Validate User Type
            utype = getUserTypeChoice(sc);
            if (utype == null) {
                 return; 
            }

            // 2. Get and Validate Username
            String uname = getValidStringInput(sc, "Enter Username (no spaces): ", true);
            if (uname == null || uname.contains(" ")) {
                System.out.println("❌ Username cannot be empty and must not contain spaces. Skipping registration.");
                System.out.print("\nTry adding a user again? (y/n): ");
                String retry = sc.nextLine().toLowerCase().trim();
                addMore = retry.equals("y");
                continue;
            }

            // 3. Get and Validate Password
            String upass = getValidStringInput(sc, "Enter Password: ", false);
            if (upass == null) {
                System.out.println("❌ Password cannot be empty. Skipping registration.");
                System.out.print("\nTry adding a user again? (y/n): ");
                String retry = sc.nextLine().toLowerCase().trim();
                addMore = retry.equals("y");
                continue;
            }
            
            String hashedPassword = PasswordUtils.hashPassword(upass);

            // 4. Insert into users table
            String userSql = "INSERT INTO users (username, usertype, password) VALUES (?, ?, ?)";
            
            int assignedId = db.addRecordWithIdReturn(
                userSql, 
                uname, utype.toLowerCase(), hashedPassword
            );

            if (assignedId == -1) {
                System.out.println("❌ Failed to create user account (Possible duplicate username).");
                db.updateRecord("DELETE FROM users WHERE username = ?", uname);
                System.out.print("\nTry adding a user again? (y/n): ");
                String retry = sc.nextLine().toLowerCase().trim();
                addMore = retry.equals("y");
                continue; 
            }
            
            String fullname = null;
            String email = null; // NEW variable
            String course = null;
            Double totalFee = 0.0;
            Double initialPayment = 0.0;

            if (utype.equals("STUDENT")) {
                
                // 5. Get and Validate Full Name
                fullname = getValidStringInput(sc, "Enter Full Name: ", false);
                if (fullname == null) {
                    System.out.println("❌ Full Name cannot be empty. Deleting user entry and skipping student registration.");
                    db.updateRecord("DELETE FROM users WHERE id = ?", assignedId); 
                    addMore = false;
                    continue;
                }
                
                // 6. Get and Validate Email Address (with @gmail.com enforcement)
                email = getValidEmailInput(sc, "Enter Email (Username only or full @gmail.com): ");
                if (email == null) {
                    System.out.println("❌ Invalid or empty Email Address. Deleting user entry and skipping student registration.");
                    db.updateRecord("DELETE FROM users WHERE id = ?", assignedId); 
                    addMore = false;
                    continue;
                }

                // 7. Numbered Course Selection
                List<String> courseList = COURSE_FEES.keySet().stream().collect(Collectors.toList());
                
                System.out.println("\nAvailable Courses and Fees:");
                for (int i = 0; i < courseList.size(); i++) {
                    String c = courseList.get(i);
                    double f = COURSE_FEES.get(c);
                    System.out.printf("  %d. %-25s : ₱%.2f\n", (i + 1), c, f);
                }
                
                System.out.print("Enter Course Number: ");
                int courseChoice = getValidInt(sc);
                
                if (courseChoice > 0 && courseChoice <= courseList.size()) {
                    course = courseList.get(courseChoice - 1);
                    totalFee = COURSE_FEES.get(course);
                    System.out.println("✅ Selected Course: " + course + " (Total Fee: ₱" + totalFee + ")");
                } else {
                    System.out.println("❌ Invalid course number. Setting Course to N/A and Fee to 0.0.");
                    course = "N/A";
                    totalFee = 0.0;
                }
                
                // 8. Get and Validate Initial Payment
                System.out.print("\nEnter Initial Payment (max ₱" + totalFee + "): ₱");
                initialPayment = getValidDouble(sc);
                
                if (initialPayment < 0) {
                     System.out.println("❌ Initial payment cannot be negative. Setting to 0.");
                     initialPayment = 0.0;
                } else if (initialPayment > totalFee) {
                    System.out.println("⚠️ Warning: Initial payment exceeds total fee. Setting amount paid to total fee.");
                    initialPayment = totalFee;
                }
                
                // 9. Insert initial payment into payments table with PENDING status
                if (initialPayment > 0) {
                    String paymentInsertSql = "INSERT INTO payments (student_id, amount, payment_date, payment_status) VALUES (?, ?, ?, ?)";
                    db.addRecordWithIdReturn(paymentInsertSql, assignedId, initialPayment, LocalDate.now().toString(), "PENDING");
                    
                    System.out.println("⚠️ Initial payment of ₱" + initialPayment + " recorded as PENDING.");
                    System.out.println("   It must be APPROVED by the Registrar/Admin to be applied to the balance.");
                }

                // 10. Insert into students table (includes email)
                String studentSql = "INSERT INTO students (student_id, fullname, email, course, fee, amountpaid) VALUES (?, ?, ?, ?, ?, ?)";
                db.addRecord(studentSql, assignedId, fullname, email, course, totalFee, 0.0); // amountpaid is 0.0 initially

                System.out.println("✅ Student details saved successfully!");
                System.out.println("Assigned ID: " + assignedId); 
                System.out.println("Current Outstanding Balance: ₱" + totalFee); 
                
            } else {
                // Registrar/Admin Account creation done
                System.out.println("✅ User/Staff account created successfully!");
                System.out.println("Assigned ID: " + assignedId); 
            }
            
            // --- LOOP CONTROL ---
            System.out.print("\nAdd another user? (y/n): ");
            String proceed = sc.nextLine().toLowerCase().trim();
            if (proceed.equals("n")) {
                addMore = false; 
            }
        } 
    }

    // -----------------------------------------------------
    // CUSTOM VALIDATION METHODS (UTILITIES)
    // -----------------------------------------------------

    private static String getUserTypeChoice(Scanner sc) {
        String utype = null;
        boolean validType = false;

        while (!validType) {
            System.out.println("\nPlease select user type:");
            System.out.println("1. Student");
            System.out.println("2. Registrar");
            System.out.println("3. Admin");
            System.out.print("Enter choice (1-3): ");
            
            int typeChoice = getValidInt(sc);
            
            switch (typeChoice) {
                case 1: utype = "STUDENT"; validType = true; break;
                case 2: utype = "REGISTRAR"; validType = true; break;
                case 3: utype = "ADMIN"; validType = true; break;
                default: System.out.println("❌ Invalid choice. Please enter 1, 2, or 3.");
            }
        }
        return utype;
    }
    
    private static String getValidStringInput(Scanner sc, String prompt, boolean checkNoSpaces) {
        String input = null;
        while(true) {
            System.out.print(prompt);
            input = sc.nextLine().trim();
            
            if (input.isEmpty()) {
                return null;
            }
            if (checkNoSpaces && input.contains(" ")) {
                System.out.println("❌ Input cannot contain spaces. Try again.");
                continue;
            }
            return input;
        }
    }

    // UPDATED UTILITY METHOD FOR EMAIL VALIDATION (Enforces @gmail.com)
    private static String getValidEmailInput(Scanner sc, String prompt) {
        String input = null;
        String finalEmail = null;
        
        while(true) {
            System.out.print(prompt);
            input = sc.nextLine().trim();
            
            if (input.isEmpty()) {
                return null; 
            }
            
            if (input.contains("@")) {
                // If they entered a full email (e.g., juan@yahoo.com)
                if (!input.contains(".")) {
                    System.out.println("❌ Invalid full email format. Must contain '.'. Try again.");
                    continue;
                }
                
                // ENFORCEMENT: Check if the entered domain is exactly @gmail.com
                if (!input.toLowerCase().endsWith("@gmail.com")) {
                    System.out.println("⚠️ Error: You must use an @gmail.com address.");
                    continue;
                }
                
                finalEmail = input; // Use the full email they provided
                
            } else {
                // If they only entered the username (e.g., juandecruz), append @gmail.com
                finalEmail = input + "@gmail.com";
                System.out.println("-> Using Email: " + finalEmail);
            }
            
            return finalEmail;
        }
    }

    private static int getValidInt(Scanner sc) {
        while (!sc.hasNextInt()) {
            System.out.print("Invalid input. Please enter a number: ");
            sc.next();
        }
        int value = sc.nextInt();
        sc.nextLine(); 
        return value;
    }

    private static double getValidDouble(Scanner sc) {
        while (!sc.hasNextDouble()) {
            System.out.print("Invalid input. Please enter a valid amount: ");
            sc.next();
        }
        double value = sc.nextDouble();
        sc.nextLine(); 
        return value;
    }

    // -----------------------------------------------------
    // ADMIN/REGISTRAR FEATURE: VIEW ALL STUDENTS (FIXED)
    // -----------------------------------------------------
    private static void viewAllStudents() {
        String sql = "SELECT student_id, fullname, course, fee, amountpaid, (fee - amountpaid) AS balance FROM students ORDER BY student_id ASC";
        
        List<Map<String, Object>> students = db.fetchRecords(sql);
        
        if (students.isEmpty()) {
            System.out.println("⚠️ No student records found in the database.");
            return;
        }

        System.out.println("\n=== All Students (Fees and Balances) ===");
        // Print Header 
        System.out.printf("%-5s | %-20s | %-20s | %-10s | %-10s | %s\n", 
                          "ID", "NAME", "COURSE", "TOTAL FEE", "PAID AMOUNT", "BALANCE");
        System.out.println("----------------------------------------------------------------------------------");

        for (Map<String, Object> s : students) {
            double totalFee = s.get("fee") instanceof Number ? ((Number) s.get("fee")).doubleValue() : 0.0;
            double amountPaid = s.get("amountpaid") instanceof Number ? ((Number) s.get("amountpaid")).doubleValue() : 0.0;
            double balance = s.get("balance") instanceof Number ? ((Number) s.get("balance")).doubleValue() : 0.0;

            String status = balance <= 0 ? "SUCCESS" : "PENDING";
            
            System.out.printf("%-5s | %-20s | %-20s | ₱%-9.2f | ₱%-9.2f | ₱%-7.2f (%s)\n",
                              s.get("student_id"), s.get("fullname"), s.get("course"), totalFee, amountPaid, balance, status);
        }
    }
}