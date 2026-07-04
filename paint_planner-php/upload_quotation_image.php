<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

// Get data from POST
$enquiry_id = $_POST['enquiry_id'] ?? '';
$image_type = $_POST['image_type'] ?? '';

if (empty($enquiry_id)) {
    echo json_encode(["status" => "error", "message" => "Missing enquiry_id"]);
    exit;
}

if (!isset($_FILES['image'])) {
    echo json_encode(["status" => "error", "message" => "No image file received"]);
    exit;
}

// Folder path: Assets/Quotaton_time_images (Physical storage)
$target_dir = "Assets/Quotaton_time_images/";
if (!is_dir($target_dir)) {
    mkdir($target_dir, 0777, true);
}

// Create a unique filename
$file_ext = pathinfo($_FILES["image"]["name"], PATHINFO_EXTENSION);
if (empty($file_ext)) $file_ext = "jpg";
$filename = "quot_" . str_replace('#ENQ-', '', $enquiry_id) . "_" . $image_type . "_" . time() . "_" . rand(1000, 9999) . "." . $file_ext;
$target_file = $target_dir . $filename;

// Read image data for BLOB storage
$image_data = file_get_contents($_FILES["image"]["tmp_name"]);
if ($image_data === false) {
    echo json_encode(["status" => "error", "message" => "Could not read uploaded image data"]);
    exit;
}

if (move_uploaded_file($_FILES["image"]["tmp_name"], $target_file)) {

    // Create table with both path and BLOB support
    $table_check = "CREATE TABLE IF NOT EXISTS quotation_images (
        id INT AUTO_INCREMENT PRIMARY KEY,
        enquiry_id VARCHAR(50) NOT NULL,
        image_path VARCHAR(255) NOT NULL,
        image_data LONGBLOB,
        image_type VARCHAR(50),
        uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    )";
    $conn->query($table_check);

    // Save both the path and the actual image data to the database
    $sql = "INSERT INTO quotation_images (enquiry_id, image_path, image_data, image_type) VALUES (?, ?, ?, ?)";
    $stmt = $conn->prepare($sql);

    if ($stmt) {
        $null = NULL;
        $stmt->bind_param("ssbs", $enquiry_id, $target_file, $null, $image_type);
        $stmt->send_long_data(2, $image_data);

        if ($stmt->execute()) {
            echo json_encode([
                "status" => "success",
                "message" => "Quotation images are stored in database",
                "path" => $target_file
            ]);
        } else {
            echo json_encode(["status" => "error", "message" => "Database execute error: " . $stmt->error]);
        }
        $stmt->close();
    } else {
        echo json_encode(["status" => "error", "message" => "Database prepare error: " . $conn->error]);
    }
} else {
    echo json_encode(["status" => "error", "message" => "Failed to move uploaded file"]);
}

$conn->close();
?>
