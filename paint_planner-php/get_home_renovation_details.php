<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');
if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');
$enquiry_id = $_GET['enquiry_id'] ?? $_POST['enquiry_id'] ?? '';
if (empty($enquiry_id)) {
    die(json_encode(["success" => false, "message" => "Missing enquiry_id"]));
}
// Remove prefix #ENQ- or #JOB- if present and sanitize to digits
$id = str_replace(['#ENQ-', '#JOB-'], '', $enquiry_id);
$id = preg_replace('/[^0-9]/', '', $id);
try {
    // Query from home_renovation_services table which contains the saved renovation data
    $sql = "SELECT id, enquiry_id, service_name, area, rate, total_price, status 
            FROM home_renovation_services 
            WHERE enquiry_id = ? 
            ORDER BY id ASC";
    $stmt = $conn->prepare($sql);
    if (!$stmt) {
        throw new Exception("Database prepare error: " . $conn->error);
    }
    
    $stmt->bind_param("i", $id);
    $stmt->execute();
    $result = $stmt->get_result();
    $data = [];
    while ($row = $result->fetch_assoc()) {
        $data[] = [
            "id" => $row['id'],
            "enquiry_id" => $row['enquiry_id'],
            "service_name" => $row['service_name'],
            "area" => (double)$row['area'],
            "rate" => (double)$row['rate'],
            "total_price" => (double)$row['total_price'],
            "status" => $row['status']
        ];
    }
    // Return successfully structured response
    echo json_encode([
        "success" => true,
        "data" => $data,
        "message" => count($data) > 0 ? "Data found" : "No data found"
    ]);
    $stmt->close();
} catch (Exception $e) {
    echo json_encode(["success" => false, "message" => $e->getMessage()]);
}
$conn->close();
?>
