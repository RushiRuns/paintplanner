<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');
if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');
try {
    // Try 'exterior paints' or 'exterior_paints' table
    $table = 'exterior paints';
    $table_check = $conn->query("SHOW TABLES LIKE 'exterior paints'");
    if ($table_check->num_rows == 0) {
        $table_check_underscore = $conn->query("SHOW TABLES LIKE 'exterior_paints'");
        if ($table_check_underscore->num_rows > 0) {
            $table = 'exterior_paints';
        }
    }
    
    $sql = "SELECT * FROM `$table`";
    $result = $conn->query($sql);
    
    if (!$result) {
        // Fallback dummy data if table is missing or query fails
        $dummy_paints = [
            ["id" => 1, "name" => "Apex Ultima", "price" => 18, "category" => "Exterior"],
            ["id" => 2, "name" => "Apex Emulsion", "price" => 15, "category" => "Exterior"],
            ["id" => 3, "name" => "Tractor Exterior", "price" => 12, "category" => "Exterior"]
        ];
        echo json_encode([
            "success" => true,
            "message" => "Using fallback dummy data",
            "paints" => $dummy_paints
        ]);
        exit;
    }
    $paints = [];
    while($row = $result->fetch_assoc()) {
        // Find paint name from potential column names: name, paint_name, color_name, service_name
        $name = $row['name'] ?? $row['paint_name'] ?? $row['color_name'] ?? $row['service_name'] ?? '';
        
        // Find price/rate from potential column names: price, rate, rate_per_sqft, price_per_sqft
        $price = $row['price'] ?? $row['rate'] ?? $row['rate_per_sqft'] ?? $row['price_per_sqft'] ?? 0;
        
        $paints[] = [
            "id" => (int)($row['id'] ?? 0),
            "name" => $name,
            "price" => (float)$price,
            "category" => $row['category'] ?? 'Exterior'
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
