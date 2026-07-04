<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');
if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');
$json = file_get_contents('php://input');
$data = json_decode($json, true);
$enquiry_id_raw = $data['enquiry_id'] ?? $_POST['enquiry_id'] ?? '';
if (empty($enquiry_id_raw)) {
    die(json_encode(["status" => "error", "message" => "Missing enquiry_id"]));
}
$enquiry_id = (int)preg_replace('/[^0-9]/', '', $enquiry_id_raw);
// Create table if not exists
$conn->query("CREATE TABLE IF NOT EXISTS home_renovation_services (
    id INT AUTO_INCREMENT PRIMARY KEY,
    enquiry_id INT NOT NULL,
    service_name VARCHAR(255) NOT NULL,
    area DECIMAL(10,2) DEFAULT 0,
    rate DECIMAL(10,2) DEFAULT 0,
    total_price DECIMAL(10,2) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(50) DEFAULT 'pending',
    UNIQUE KEY (enquiry_id, service_name)
)");
try {
    $conn->begin_transaction();
    // Clear previous services for this enquiry to avoid duplicates
    $conn->query("DELETE FROM home_renovation_services WHERE enquiry_id = $enquiry_id");
    $addons = $data['addons'] ?? [];
    if (is_array($addons)) {
        foreach ($addons as $addon) {
            $service_name = $conn->real_escape_string($addon['service_name'] ?? $addon['name'] ?? '');
            $area = (float)($addon['area'] ?? 0);
            $rate = (float)($addon['rate'] ?? 0);
            $total_price = (float)($addon['total_price'] ?? ($area * $rate));
            $status = $conn->real_escape_string($addon['status'] ?? 'pending');
            if (empty($service_name)) continue;
            $stmt = $conn->prepare("INSERT INTO home_renovation_services (enquiry_id, service_name, area, rate, total_price, status) VALUES (?, ?, ?, ?, ?, ?)");
            if ($stmt) {
                $stmt->bind_param("isddds", $enquiry_id, $service_name, $area, $rate, $total_price, $status);
                $stmt->execute();
                $stmt->close();
            }
        }
    }
    $conn->commit();
    echo json_encode(["status" => "success", "message" => "Home Renovation services saved successfully"]);
} catch (Exception $e) {
    $conn->rollback();
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
$conn->close();
?>
