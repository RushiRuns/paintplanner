<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$enquiry_id = $_GET['enquiry_id'] ?? '';

if (empty($enquiry_id)) {
    echo json_encode(["status" => "error", "message" => "Missing enquiry_id"]);
    exit;
}

$sql = "SELECT image_path, image_type FROM inspection_images WHERE enquiry_id = ?";
$stmt = $conn->prepare($sql);
$stmt->bind_param("s", $enquiry_id);
$stmt->execute();
$result = $stmt->get_result();

$images = [];
while ($row = $result->fetch_assoc()) {
    $images[] = $row;
}

echo json_encode([
    "status" => "success",
    "images" => $images
]);

$stmt->close();
$conn->close();
?>
