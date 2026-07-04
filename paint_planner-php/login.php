<?php
// Prevent any accidental HTML output
ob_start();
error_reporting(0);
ini_set('display_errors', 0);

header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

try {
    if (!file_exists('dbcon.php')) {
        throw new Exception("File 'dbcon.php' is missing on your server!");
    }
    require_once('dbcon.php');

    $email = $_POST['email'] ?? '';
    $password = $_POST['password'] ?? '';

    if (empty($email) || empty($password)) {
        throw new Exception("Email and password required");
    }

    $found = false;
    $user_data = null;

    // Check Users table
    $stmt = $conn->prepare("SELECT * FROM users WHERE email = ?");
    if ($stmt) {
        $stmt->bind_param("s", $email);
        $stmt->execute();
        $res = $stmt->get_result();
        if ($res->num_rows > 0) {
            $row = $res->fetch_assoc();
            if (password_verify($password, $row['password'])) {
                $user_data = $row;
                $user_data['type'] = 'customer';
                $found = true;
            }
        }
        $stmt->close();
    }

    // Check Partners table if not found in Users
    if (!$found) {
        $stmt = $conn->prepare("SELECT * FROM partners WHERE email = ?");
        if ($stmt) {
            $stmt->bind_param("s", $email);
            $stmt->execute();
            $res = $stmt->get_result();
            if ($res->num_rows > 0) {
                $row = $res->fetch_assoc();
                if (password_verify($password, $row['password'])) {
                    $user_data = $row;
                    $user_data['type'] = 'partner';
                    $found = true;
                }
            }
            $stmt->close();
        }
    }

    if ($found) {
        // Validation: Block partner login if not approved
        if ($user_data['type'] === 'partner') {
            $status = $user_data['approval_status'] ?? 'Pending';
            if (strtolower($status) !== 'approved' && strtolower($status) !== 'accepted') {
                throw new Exception("Your account is pending approval. Please wait for admin to accept your registration.");
            }
        }

        ob_end_clean();
        echo json_encode([
            "status" => "success",
            "message" => "Login successful",
            "token" => bin2hex(random_bytes(16)),
            "user" => [
                "id" => $user_data['id'],
                "name" => $user_data['full_name'],
                "email" => $user_data['email'],
                "phone" => $user_data['phone_number'],
                "type" => $user_data['type'],
                "status" => $user_data['approval_status'] ?? 'Accepted', // Default for customers
                "ref_id" => $user_data['ref_id'] ?? '',
                "painting" => $user_data['painting_services'] ?? '',
                "renovation" => $user_data['renovation_services'] ?? ''
            ]
        ]);
    } else {
        throw new Exception("Invalid email or password");
    }

} catch (Exception $e) {
    ob_end_clean();
    echo json_encode([
        "status" => "error",
        "message" => $e->getMessage()
    ]);
}
?>
