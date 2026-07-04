<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$enquiry_id = $_POST['enquiry_id'] ?? '';
$is_favourite = $_POST['is_favourite'] ?? '';

if (empty($enquiry_id) || !isset($_POST['is_favourite'])) {
    die(json_encode(["status" => "error", "message" => "Missing data"]));
}

$id = str_replace('#ENQ-', '', $enquiry_id);
$fav = (int)$is_favourite;

try {
    $tables = ['enquiry', 'ongoing_jobs', 'completed_jobs'];
    $done = false;
    foreach ($tables as $table) {
        // Check if column exists in this specific table
        $check = $conn->query("SHOW COLUMNS FROM `$table` LIKE 'is_favourite'");
        if ($check && $check->num_rows > 0) {
            $col = ($table === 'enquiry') ? 'id' : 'original_enquiry_id';
            $stmt = $conn->prepare("UPDATE `$table` SET is_favourite = ? WHERE `$col` = ?");
            $stmt->bind_param("ii", $fav, $id);
            $stmt->execute();
            if ($stmt->affected_rows > 0) {
                $done = true;
                break;
            }
        }
    }
    echo json_encode(["status" => $done ? "success" : "error", "message" => $done ? "Updated" : "Record not found"]);
} catch (Exception $e) {
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>
