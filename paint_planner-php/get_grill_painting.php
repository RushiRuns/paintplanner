<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');
if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');
try {
    // Try 'grill painting' or 'grill_painting' table
    $table = 'grill painting';
    $table_check = $conn->query("SHOW TABLES LIKE 'grill painting'");
    if ($table_check->num_rows == 0) {
        $table_check_underscore = $conn->query("SHOW TABLES LIKE 'grill_painting'");
        if ($table_check_underscore->num_rows > 0) {
            $table = 'grill_painting';
        }
    }
    
    $sql = "SELECT * FROM `$table`";
    $result = $conn->query($sql);
    
    if (!$result) {
        // Fallback dummy data if table is missing or query fails
        $dummy_paints = [
            ["id" => 1, "name" => "Apcolite Gloss Enamel", "price" => 10, "category" => "Grill"],
            ["id" => 2, "name" => "Premium Satin Enamel", "price" => 14, "category" => "Grill"],
            ["id" => 3, "name" => "Apcolite Rust Shield", "price" => 16, "category" => "Grill"]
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
            "category" => $row['category'] ?? 'Grill'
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
