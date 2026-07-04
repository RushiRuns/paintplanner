<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$category = $_GET['category'] ?? '';

try {
    // Check if table exists
    $table_check = $conn->query("SHOW TABLES LIKE 'paint_rates'");
    if ($table_check->num_rows == 0) {
        throw new Exception("Table 'paint_rates' does not exist. Please create it first.");
    }

    $sql = "SELECT * FROM paint_rates";
    if (!empty($category)) {
        $sql .= " WHERE category = '" . $conn->real_escape_string($category) . "'";
    }

    $result = $conn->query($sql);
    $paints = [];

    while($row = $result->fetch_assoc()) {
        $paints[] = [
            "id" => $row['id'],
            "name" => $row['name'],
            "price" => (float)$row['price_per_sqft'],
            "category" => $row['category']
        ];
    }

    echo json_encode([
        "success" => true,
        "paints" => $paints
    ]);

} catch (Exception $e) {
    echo json_encode(["success" => false, "message" => $e->getMessage()]);
}

$conn->close();
?>