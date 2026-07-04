<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$enquiry_id = $_GET['enquiry_id'] ?? $_GET['enquiry_id'] ?? '1';

if (empty($enquiry_id)) {
    $enquiry_id = '1';
}

$enq_id_numeric = (int)preg_replace('/[^0-9]/', '', $enquiry_id);
if ($enq_id_numeric <= 0) $enq_id_numeric = 1;

try {
    $sql = "SELECT room_name FROM room_measurements WHERE enquiry_id = ? AND is_completed = 1";
    $stmt = $conn->prepare($sql);
    $stmt->bind_param("i", $enq_id_numeric);
    $stmt->execute();
    $result = $stmt->get_result();

    $completed_rooms = [];
    while ($row = $result->fetch_assoc()) {
        $completed_rooms[] = $row['room_name'];
    }

    echo json_encode([
        "success" => true,
        "completed_rooms" => $completed_rooms
    ]);

} catch (Exception $e) {
    echo json_encode(["success" => false, "message" => $e->getMessage()]);
}

$conn->close();
?>