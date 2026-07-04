<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$user_email = $_POST['user_email'] ?? '';
$bhk_type = $_POST['bhk_type'] ?? '';
$carpet_area = $_POST['carpet_area'] ?? '';
$painting = $_POST['painting'] ?? '';
$home_renovation = $_POST['home_renovation'] ?? '';
$location_name = $_POST['location_name'] ?? '';
$latitude = $_POST['latitude'] ?? '0';
$longitude = $_POST['longitude'] ?? '0';
$flat_no = $_POST['flat_no'] ?? '';
$landmark = $_POST['landmark'] ?? '';
$address_type = $_POST['address_type'] ?? '';
$schedule_date = $_POST['schedule_date'] ?? '';
$schedule_time = $_POST['schedule_time'] ?? '';

// 1. Fetch the full name from the users table automatically
$full_name = "Customer";
$name_query = $conn->prepare("SELECT full_name FROM users WHERE email = ?");
$name_query->bind_param("s", $user_email);
$name_query->execute();
$result = $name_query->get_result();
if ($row = $result->fetch_assoc()) {
    $full_name = $row['full_name'];
}
$name_query->close();

// 2. Insert with the full_name column included
$sql = "INSERT INTO enquiry (full_name, user_email, bhk_type, carpet_area, painting, home_renovation, location_name, latitude, longitude, flat_no, landmark, address_type, schedule_date, schedule_time)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

$stmt = $conn->prepare($sql);

if (!$stmt) {
    die(json_encode([
        "status" => "error",
        "message" => "Database Error: " . $conn->error
    ]));
}

$stmt->bind_param("ssssssssssssss", $full_name, $user_email, $bhk_type, $carpet_area, $painting, $home_renovation, $location_name, $latitude, $longitude, $flat_no, $landmark, $address_type, $schedule_date, $schedule_time);

if ($stmt->execute()) {
    echo json_encode(["status" => "success", "message" => "Enquiry saved successfully for " . $full_name]);
} else {
    echo json_encode(["status" => "error", "message" => "Database Error: " . $stmt->error]);
}

$stmt->close();
$conn->close();
?>
