<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

require_once 'dbcon.php';

$id = $_POST['id'] ?? $_GET['id'] ?? '';
$type = $_POST['type'] ?? $_GET['type'] ?? '';

if (empty($id)) {
    die(json_encode(["status" => "error", "message" => "User ID required"]));
}

$user_data = null;

// 1. If type is provided, use it to search the specific table
if (!empty($type)) {
    $table = ($type === 'partner') ? 'partners' : 'users';
    $stmt = $conn->prepare("SELECT * FROM $table WHERE id = ?");
    $stmt->bind_param("s", $id);
    $stmt->execute();
    $res = $stmt->get_result();
    if ($res->num_rows > 0) {
        $user_data = $res->fetch_assoc();
    }
} else {
    // 2. Fallback: Search in users table first
    $stmt = $conn->prepare("SELECT * FROM users WHERE id = ?");
    $stmt->bind_param("s", $id);
    $stmt->execute();
    $res = $stmt->get_result();
    $type = 'customer';

    if ($res->num_rows > 0) {
        $user_data = $res->fetch_assoc();
    } else {
        // 3. If not found, check partners table
        $stmt = $conn->prepare("SELECT * FROM partners WHERE id = ?");
        $stmt->bind_param("s", $id);
        $stmt->execute();
        $res = $stmt->get_result();
        if ($res->num_rows > 0) {
            $user_data = $res->fetch_assoc();
            $type = 'partner';
        }
    }
}

if ($user_data) {
    echo json_encode([
        "status" => "success",
        "message" => "Profile fetched successfully",
        "user" => [
            "id" => $user_data['id'],
            "name" => $user_data['full_name'],
            "email" => $user_data['email'],
            "phone" => $user_data['phone_number'],
            "address" => $user_data['address'] ?? '',
            "type" => $type,
            "ref_id" => $user_data['ref_id'] ?? ''
        ]
    ]);
} else {
    echo json_encode(["status" => "error", "message" => "User not found"]);
}

$stmt->close();
$conn->close();
?>