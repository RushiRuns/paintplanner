<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

require_once('dbcon.php');

$json = file_get_contents('php://input');
$data = json_decode($json, true);

if (!$data) {
    die(json_encode(["success" => false, "message" => "No data received"]));
}

$enquiry_id = $data['enquiry_id'] ?? '';
$rooms = $data['rooms'] ?? []; // List of room names that SHOULD exist
$bhk_type = $data['bhk_type'] ?? '';

if (empty($enquiry_id)) {
    die(json_encode(["success" => false, "message" => "Enquiry ID required"]));
}

$enq_id_numeric = (int)preg_replace('/[^0-9]/', '', $enquiry_id);

$conn->begin_transaction();

try {
    // 1. Update BHK Type
    if (!empty($bhk_type)) {
        $stmt_bhk = $conn->prepare("UPDATE enquiry SET bhk_type = ? WHERE id = ?");
        $stmt_bhk->bind_param("si", $bhk_type, $enq_id_numeric);
        $stmt_bhk->execute();
    }

    // 2. Identify and delete rooms NOT in the new configuration
    // We only delete from room_measurements (and cascade if possible, or manual delete)
    if (!empty($rooms)) {
        $room_names_placeholders = implode(',', array_fill(0, count($rooms), '?'));

        // Find room IDs to delete
        $sql_find = "SELECT id FROM room_measurements WHERE enquiry_id = ? AND room_name NOT IN ($room_names_placeholders) AND room_name != 'Painting Addon'";
        $stmt_find = $conn->prepare($sql_find);

        $params = array_merge([$enq_id_numeric], $rooms);
        $types = "i" . str_repeat("s", count($rooms));
        $stmt_find->bind_param($types, ...$params);
        $stmt_find->execute();
        $res_find = $stmt_find->get_result();

        $ids_to_delete = [];
        while ($row = $res_find->fetch_assoc()) {
            $ids_to_delete[] = $row['id'];
        }

        if (!empty($ids_to_delete)) {
            $ids_placeholder = implode(',', array_fill(0, count($ids_to_delete), '?'));

            // Delete exclusions
            $conn->query("DELETE FROM area_exclusions WHERE wall_id IN (SELECT id FROM wall_details WHERE room_id IN ($ids_placeholder))");
            // Delete walls
            $conn->query("DELETE FROM wall_details WHERE room_id IN ($ids_placeholder)");
            // Delete room measurements
            $conn->query("DELETE FROM room_measurements WHERE id IN ($ids_placeholder)");
            // Delete from quotation_rooms (summary table)
            $conn->query("DELETE FROM quotation_rooms WHERE enquiry_id = $enq_id_numeric AND room_name NOT IN ($room_names_placeholders) AND room_name != 'Painting Addon'");
        }
    }

    $conn->commit();
    echo json_encode(["success" => true, "message" => "Configuration synced successfully"]);

} catch (Exception $e) {
    $conn->rollback();
    echo json_encode(["success" => false, "message" => $e->getMessage()]);
}

$conn->close();
?>
