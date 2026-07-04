<?php
header('Content-Type: application/json');

if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$email = $_POST['email'] ?? '';
$phone = $_POST['phone'] ?? '';
$new_password = $_POST['new_password'] ?? '';
$type = $_POST['type'] ?? 'customer'; // customer or partner

if (empty($email) || empty($phone) || empty($new_password)) {
    echo json_encode(["status" => "error", "message" => "Missing required fields (email, phone, new_password)"]);
    exit;
}

$table = ($type === 'partner') ? 'partners' : 'users';

// 1. Verify that email exists and has the matching phone number in database
$stmt = $conn->prepare("SELECT id, phone_number FROM $table WHERE email = ?");
$stmt->bind_param("s", $email);
$stmt->execute();
$result = $stmt->get_result();

if ($result->num_rows === 0) {
    echo json_encode(["status" => "error", "message" => "No account found with this email address"]);
    exit;
}

$user = $result->fetch_assoc();
$db_phone = $user['phone_number'];

// Clean both phone numbers to compare digits only
$clean_db_phone = preg_replace('/[^0-9]/', '', $db_phone);
$clean_input_phone = preg_replace('/[^0-9]/', '', $phone);

// Handle country code differences (e.g. 919876543210 vs 9876543210)
if (strlen($clean_db_phone) > 10) {
    $clean_db_phone = substr($clean_db_phone, -10);
}
if (strlen($clean_input_phone) > 10) {
    $clean_input_phone = substr($clean_input_phone, -10);
}

if ($clean_db_phone !== $clean_input_phone) {
    echo json_encode(["status" => "error", "message" => "The phone number does not match our records for this email"]);
    exit;
}

// 2. Update with New Password
$new_hashed_password = password_hash($new_password, PASSWORD_DEFAULT);

$update_stmt = $conn->prepare("UPDATE $table SET password = ? WHERE email = ?");
$update_stmt->bind_param("ss", $new_hashed_password, $email);

if ($update_stmt->execute()) {
    echo json_encode([
        "status" => "success",
        "message" => "Password updated successfully!"
    ]);
} else {
    echo json_encode([
        "status" => "error",
        "message" => "Error updating password in database"
    ]);
}

$stmt->close();
if (isset($update_stmt)) $update_stmt->close();
$conn->close();
?>
