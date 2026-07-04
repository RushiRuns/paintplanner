<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

try {
    $sql = "SELECT name, price FROM material_prices";
    $result = $conn->query($sql);
    $prices = [];

    if ($result) {
        while($row = $result->fetch_assoc()) {
            $prices[$row['name']] = (float)$row['price'];
        }
    }

    // Default Fallbacks if table is empty
    if (!isset($prices['Door'])) $prices['Door'] = 888.0;
    if (!isset($prices['Grouting'])) $prices['Grouting'] = 516.0;
    if (!isset($prices['Waterproofing'])) $prices['Waterproofing'] = 45.0;
    if (!isset($prices['Wallpaper'])) $prices['Wallpaper'] = 25.0;

    echo json_encode([
        "success" => true,
        "prices" => $prices
    ]);

} catch (Exception $e) {
    echo json_encode(["success" => false, "message" => $e->getMessage()]);
}

$conn->close();
?>