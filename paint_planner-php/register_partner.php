<?php
header('Content-Type: application/json; charset=utf-8');
include 'dbcon.php'; // Database connection file

$response = [];

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    $response['status'] = 'error';
    $response['message'] = 'Invalid request method';
    echo json_encode($response);
    exit;
}

$name = trim($_POST['name'] ?? '');
$email = trim($_POST['email'] ?? '');
$phone = trim($_POST['phone'] ?? '');
$password = $_POST['password'] ?? '';
$type = trim($_POST['type'] ?? 'customer');
$type = ($type === 'partner') ? 'partner' : 'customer';

if ($name === '' || $email === '' || $password === '') {
    $response['status'] = 'error';
    $response['message'] = 'Missing required fields';
    echo json_encode($response);
    exit;
}

try {
    $table = ($type === 'partner') ? 'partners' : 'users';

    // Check if email already exists
    $stmt = $conn->prepare("SELECT id FROM $table WHERE email = ?");
    $stmt->execute([$email]);
    $existingUser = $stmt->fetch();

    if ($existingUser) {
        $response['status'] = 'error';
        $response['message'] = 'Email already registered';
        echo json_encode($response);
        exit;
    }

    $hashed_password = password_hash($password, PASSWORD_DEFAULT);
    $stmt = $conn->prepare("INSERT INTO $table (name, email, phone, password) VALUES (?, ?, ?, ?)");
    $stmt->execute([$name, $email, $phone, $hashed_password]);

    $user_id = $conn->lastInsertId();
    $ref_id = null;

    if ($type === 'partner') {
        $stmt = $conn->prepare('SELECT ref_id FROM partners WHERE id = ?');
        $stmt->execute([$user_id]);
        $row = $stmt->fetch();
        $ref_id = $row['ref_id'] ?? null;
    }

    $response['status'] = 'success';
    $response['message'] = 'Registration successful';
    $response['user'] = [
        'id' => (string)$user_id,
        'name' => $name,
        'email' => $email,
        'phone' => $phone,
        'type' => $type,
        'ref_id' => $ref_id,
    ];

    echo json_encode($response);
} catch (PDOException $e) {
    http_response_code(500);
    $response['status'] = 'error';
    $response['message'] = 'Database error: ' . $e->getMessage();
    echo json_encode($response);
}
?>