<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

require_once('dbcon.php');

// Since it's sent as JSON body (@Body in Retrofit)
$json = file_get_contents('php://input');
$data = json_decode($json, true);

if (!$data) {
    echo json_encode(["status" => "error", "message" => "No data received"]);
    exit;
}

$enquiry_id = $data['enquiry_id'] ?? '';
$painting_timeline = $data['painting_timeline'] ?? '';
$existing_paint_type = $data['existing_paint_type'] ?? '';
$ongoing_work = $data['ongoing_work'] ?? '';
$bhk_type = $data['bhk_type'] ?? '';

if (empty($enquiry_id)) {
    echo json_encode(["status" => "error", "message" => "Missing enquiry_id"]);
    exit;
}

// Update BHK type in enquiry table if present
if (!empty($bhk_type)) {
    $enq_id_numeric = preg_replace('/[^0-9]/', '', $enquiry_id);
    $conn->query("UPDATE enquiry SET bhk_type = '$bhk_type' WHERE id = '$enq_id_numeric'");
}

// Update the enquiry table with inspection data, or use a separate table
// For now, let's update the enquiry table if the columns exist, otherwise just return success for testing
// Better: Create/Use an 'inspection_details' table

$table_check = "CREATE TABLE IF NOT EXISTS inspection_details (
    id INT AUTO_INCREMENT PRIMARY KEY,
    enquiry_id VARCHAR(50) NOT NULL,
    painting_timeline VARCHAR(100),
    existing_paint_type VARCHAR(100),
    ongoing_work VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
)";
$conn->query($table_check);

$sql = "INSERT INTO inspection_details (enquiry_id, painting_timeline, existing_paint_type, ongoing_work)
        VALUES (?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
        painting_timeline = VALUES(painting_timeline),
        existing_paint_type = VALUES(existing_paint_type),
        ongoing_work = VALUES(ongoing_work)";

$stmt = $conn->prepare($sql);
$stmt->bind_param("ssss", $enquiry_id, $painting_timeline, $existing_paint_type, $ongoing_work);

if ($stmt->execute()) {
    echo json_encode(["status" => "success", "message" => "Inspection questionnaire saved"]);
} else {
    echo json_encode(["status" => "error", "message" => "Database error: " . $conn->error]);
}

$stmt->close();
$conn->close();
?>
