<?php
// Prevent any accidental HTML output or whitespace
ob_start();
error_reporting(0);
ini_set('display_errors', 0);

header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

try {
    // 1. Check if database connection exists
    if (!file_exists('dbcon.php')) {
        throw new Exception("Server Configuration Error: 'dbcon.php' is missing!");
    }
    require_once('dbcon.php');

    // 2. Get Data from Android App
    $name     = $_POST['name'] ?? '';
    $email    = $_POST['email'] ?? '';
    $password = $_POST['password'] ?? '';
    $phone    = $_POST['phone'] ?? '';
    $type     = $_POST['type'] ?? 'customer'; // matches 'customer' or 'partner'

    // 3. Validate required fields
    if (empty($email) || empty($password) || empty($name)) {
        throw new Exception("Required fields missing (Name, Email, or Password)");
    }

    // 4. Determine target table
    $table = ($type === 'partner') ? 'partners' : 'users';

    // 5. Check if Email already exists
    $check = $conn->prepare("SELECT id FROM $table WHERE email = ?");
    if (!$check) {
        throw new Exception("Database error: Table '$table' does not exist.");
    }

    $check->bind_param("s", $email);
    $check->execute();
    if ($check->get_result()->num_rows > 0) {
        throw new Exception("Email address is already registered");
    }
    $check->close();

    // 6. HASH THE PASSWORD (Crucial for security)
    // This turns "123456" into a secure string like "$2y$10$..."
    $hashed_password = password_hash($password, PASSWORD_DEFAULT);

    // 7. Insert into the correct table
    $sql = "INSERT INTO $table (full_name, email, password, phone_number, type) VALUES (?, ?, ?, ?, ?)";
    $stmt = $conn->prepare($sql);
    if (!$stmt) {
        throw new Exception("Database setup error: " . $conn->error);
    }

    $stmt->bind_param("sssss", $name, $email, $hashed_password, $phone, $type);

    if ($stmt->execute()) {
        $new_id = $stmt->insert_id;
        $generated_ref = "";

        // 8. Generate Unique Reference ID for Partners
        if ($type === 'partner') {
            $generated_ref = "PART-" . str_pad($new_id, 4, '0', STR_PAD_LEFT);
            $update = $conn->prepare("UPDATE partners SET ref_id = ? WHERE id = ?");
            $update->bind_param("si", $generated_ref, $new_id); // Fixed: mysqli requires bind_param
            $update->execute();
            $update->close();
        }

        // 9. Success Response
        ob_end_clean();
        echo json_encode([
            "status" => "success",
            "message" => "Registration successful",
            "token" => bin2hex(random_bytes(16)), // Simple login token
            "user" => [
                "id" => (string)$new_id,
                "name" => $name,
                "email" => $email,
                "phone" => $phone,
                "type" => $type,
                "ref_id" => $generated_ref
            ]
        ]);
    } else {
        throw new Exception("Failed to save user: " . $stmt->error);
    }
    $stmt->close();

} catch (Exception $e) {
    // 10. Error Response
    ob_end_clean();
    echo json_encode([
        "status" => "error",
        "message" => $e->getMessage()
    ]);
}

$conn->close();
?>