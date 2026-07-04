<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');
if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');
$enquiry_id_raw = $_GET['enquiry_id'] ?? '1';
$enquiry_id = (int)preg_replace('/[^0-9]/', '', $enquiry_id_raw);
if ($enquiry_id <= 0) $enquiry_id = 1;
try {
    // Ensure rate column exists (for older installations)
    $conn->query("ALTER TABLE painting_addons ADD COLUMN IF NOT EXISTS rate DECIMAL(10,2) DEFAULT 0");
    $sql = "SELECT addon_name as service_name, area, paint_type, IFNULL(rate,0) as rate, cost as total_price
            FROM painting_addons
            WHERE enquiry_id = ?
            ORDER BY id ASC";
    $stmt = $conn->prepare($sql);
    if (!$stmt) {
        echo json_encode(["success" => false, "message" => "Query prepare failed: " . $conn->error]);
        exit;
    }
    $stmt->bind_param("i", $enquiry_id);
    $stmt->execute();
    $result = $stmt->get_result();
    $data = [];
    while ($row = $result->fetch_assoc()) {
        $data[] = [
            "service_name" => $row['service_name'],
            "area"         => (float)$row['area'],
            "paint_type"   => $row['paint_type'],
            "rate"         => (float)$row['rate'],
            "total_price"  => (float)$row['total_price']
        ];
    }
    echo json_encode(["success" => true, "data" => $data]);
} catch (Exception $e) {
    echo json_encode(["success" => false, "message" => $e->getMessage()]);
}
if (isset($conn)) $conn->close();
?>