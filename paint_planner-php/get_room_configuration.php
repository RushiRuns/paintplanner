<?php
header('Content-Type: application/json');

require_once 'dbcon.php';

// 2. Get the BHK Type from the request
$bhk_type = $_GET['bhk_type'] ?? '';

if (empty($bhk_type)) {
    echo json_encode(["success" => false, "message" => "BHK type is required"]);
    exit;
}

// 3. Map selection to your database columns (Matching your table image)
$column_map = [
    "1 RK" => "rk1",
    "1 BHK" => "bhk1",
    "2 BHK" => "bhk2",
    "3 BHK" => "bhk3",
    "4 BHK" => "bhk4"
];

if (!isset($column_map[$bhk_type])) {
    echo json_encode(["success" => false, "message" => "Invalid BHK type: " . $bhk_type]);
    exit;
}

$column = $column_map[$bhk_type];

/**
 * 4. Fetch the rooms.
 * We will try to find the correct table name automatically.
 */
$tables = ["room_configurations", "room_configuration", "apartment_configurations", "rooms_table"];
$found_table = "";
$rooms = [];

foreach ($tables as $table) {
    $check_table = $conn->query("SHOW TABLES LIKE '$table'");
    if ($check_table && $check_table->num_rows > 0) {
        $found_table = $table;
        break;
    }
}

if ($found_table == "") {
    echo json_encode([
        "success" => false,
        "message" => "Error: Room configuration table not found in database '$db_name'. Please ensure the table name is one of: " . implode(", ", $tables)
    ]);
    exit;
}

// Query the specific column
$sql = "SELECT $column as room_name FROM $found_table WHERE $column IS NOT NULL AND $column != 'NULL' AND $column != '' ORDER BY id ASC";
$result = $conn->query($sql);

if ($result) {
    while($row = $result->fetch_assoc()) {
        $rooms[] = $row['room_name'];
    }

    echo json_encode([
        "success" => true,
        "bhk_type" => $bhk_type,
        "table_used" => $found_table,
        "rooms" => $rooms
    ]);
} else {
    echo json_encode([
        "success" => false,
        "message" => "Database Query Error: " . $conn->error . " in table '$found_table'"
    ]);
}

$conn->close();
?>
