<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

require_once 'dbcon.php';

$id = $_POST['id'] ?? $_POST['user_id'] ?? $_POST['ref_id'] ?? '';
$name = $_POST['name'] ?? '';
$email = $_POST['email'] ?? '';
$phone = $_POST['phone'] ?? '';
$address = $_POST['address'] ?? '';
$type = $_POST['type'] ?? 'customer'; 

if (empty($id)) {
    die(json_encode(["status" => "error", "message" => "User ID required"]));
}

$table = ($type === 'partner') ? 'partners' : 'users';

// We update exactly these 4 fields: full_name, email, phone_number, address
$sql = "UPDATE $table SET full_name = ?, email = ?, phone_number = ?, address = ? WHERE id = ?";
$stmt = $conn->prepare($sql);

if (!$stmt) {
    die(json_encode(["status" => "error", "message" => "SQL Prepare Error: " . $conn->error]));
}

$stmt->bind_param("sssss", $name, $email, $phone, $address, $id);

if ($stmt->execute()) {
    // Fetch the updated data to send back to the Android app
    $stmt_get = $conn->prepare("SELECT * FROM $table WHERE id = ?");
    $stmt_get->bind_param("s", $id);
    $stmt_get->execute();
    $user = $stmt_get->get_result()->fetch_assoc();

    echo json_encode([
        "status" => "success",
        "message" => "Profile updated successfully",
        "user" => [
            "id" => $user['id'],
            "name" => $user['full_name'],
            "email" => $user['email'],
            "phone" => $user['phone_number'],
            "address" => $user['address'] ?? '',
            "type" => $type,
            "ref_id" => $user['ref_id'] ?? ''
        ]
    ]);
} else {
    echo json_encode(["status" => "error", "message" => "Execution failed: " . $stmt->error]);
}

$stmt->close();
$conn->close();
?>