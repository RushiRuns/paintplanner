<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$enquiry_id = $_GET['enquiry_id'] ?? '';
$room_name = $_GET['room_name'] ?? '';

if (empty($enquiry_id) || empty($room_name)) {
    die(json_encode(["success" => false, "message" => "Enquiry ID and Room Name required"]));
}

try {
    // 1. Fetch Room Main Data
    $sql_room = "SELECT * FROM room_measurements WHERE enquiry_id = ? AND room_name = ?";
    $stmt = $conn->prepare($sql_room);
    $stmt->bind_param("ss", $enquiry_id, $room_name);
    $stmt->execute();
    $res_room = $stmt->get_result();

    if ($res_room->num_rows == 0) {
        // Return success true but empty data if not found, to avoid "Room not found" error on first open
        die(json_encode(["success" => false, "message" => "New Room"]));
    }

    $room = $res_room->fetch_assoc();
    $room_id = $room['id'];

    $data = [
        "enquiry_id" => $room['enquiry_id'],
        "room_name" => $room['room_name'],
        "l_ft" => (float)$room['l_ft'],
        "w_ft" => (float)$room['w_ft'],
        "h_ft" => (float)$room['h_ft'],
        "walls" => []
    ];

    // 2. Fetch Wall Details
    $sql_walls = "SELECT * FROM wall_details WHERE room_id = ?";
    $stmt_walls = $conn->prepare($sql_walls);
    $stmt_walls->bind_param("i", $room_id);
    $stmt_walls->execute();
    $res_walls = $stmt_walls->get_result();

    while ($wall_row = $res_walls->fetch_assoc()) {
        $wall_id = $wall_row['id'];

        $wall = [
            "wall_name" => $wall_row['wall_name'],
            "paint_type" => $wall_row['paint_type'],
            "length_ft" => (float)$wall_row['length_ft'],
            "height_ft" => (float)$wall_row['height_ft'],
            "has_base_requirement" => (int)$wall_row['has_base_requirement'],
            "coat_type" => $wall_row['coat_type'],
            "exclusions" => []
        ];

        // 3. Fetch Exclusions for each wall
        $sql_ex = "SELECT * FROM area_exclusions WHERE wall_id = ?";
        $stmt_ex = $conn->prepare($sql_ex);
        $stmt_ex->bind_param("i", $wall_id);
        $stmt_ex->execute();
        $res_ex = $stmt_ex->get_result();

        while ($ex_row = $res_ex->fetch_assoc()) {
            $wall['exclusions'][] = [
                "item_type" => $ex_row['item_type'],
                "length_ft" => (float)$ex_row['length_ft'],
                "width_ft" => (float)$ex_row['width_ft']
            ];
        }

        $data['walls'][] = $wall;
    }

    echo json_encode([
        "success" => true,
        "data" => $data
    ]);

} catch (Exception $e) {
    echo json_encode(["success" => false, "message" => $e->getMessage()]);
}

$conn->close();
?>