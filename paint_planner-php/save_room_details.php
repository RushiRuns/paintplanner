<?php
// 1. Block accidental output
ob_start();
error_reporting(E_ALL);
ini_set('display_errors', 0);

header('Content-Type: application/json');

try {
    // 2. Load connection
    if (!file_exists('dbcon.php')) {
        throw new Exception("File 'dbcon.php' is missing on your server!");
    }
    require_once('dbcon.php');

    // 4. Get data
    $json = file_get_contents('php://input');
    $data = json_decode($json, true);

    if (!$data) throw new Exception("App sent empty or invalid JSON data.");

    $raw_enq_id = $data['enquiry_id'] ?? '1';

    // Extract numeric ID if it comes in formatted style like "#ENQ-8"
    $enq_id_numeric = preg_replace('/[^0-9]/', '', $raw_enq_id);
    if (empty($enq_id_numeric)) $enq_id_numeric = 1;

    $r_name = $conn->real_escape_string($data['room_name'] ?? 'Unknown');
    $l = (float)($data['l_ft'] ?? 0);
    $w = (float)($data['w_ft'] ?? 0);
    $h = (float)($data['h_ft'] ?? 0);
    $user_id = $conn->real_escape_string($data['user_id'] ?? '');
    $bhk_type = $conn->real_escape_string($data['bhk_type'] ?? '');

    // --- FETCH REAL CUSTOMER NAME FROM DATABASE ---
    $customer_name = "Unknown";
    // Search by the numeric ID in the 'enquiry' table
    $name_query = "SELECT full_name FROM enquiry WHERE id = '$enq_id_numeric'";
    $name_res = $conn->query($name_query);
    if ($name_res && $row = $name_res->fetch_assoc()) {
        $customer_name = $conn->real_escape_string($row['full_name']);
    }

    $conn->begin_transaction();

    // Update BHK Type in enquiry if provided
    if (!empty($bhk_type)) {
        $conn->query("UPDATE enquiry SET bhk_type = '$bhk_type' WHERE id = $enq_id_numeric");
    }

    // 5. Save Room
    $sql = "INSERT INTO room_measurements (enquiry_id, room_name, l_ft, w_ft, h_ft, is_completed)
            VALUES ($enq_id_numeric, '$r_name', $l, $w, $h, 1)
            ON DUPLICATE KEY UPDATE l_ft=$l, w_ft=$w, h_ft=$h, is_completed=1";

    if (!$conn->query($sql)) throw new Exception("Room SQL Error: " . $conn->error);

    // Get internal ID for linking walls
    $room_id_res = $conn->query("SELECT id FROM room_measurements WHERE enquiry_id=$enq_id_numeric AND room_name='$r_name' ORDER BY id DESC LIMIT 1");
    if (!$room_id_res || $room_id_res->num_rows == 0) {
        throw new Exception("Could not find room ID after saving.");
    }
    $room_id = $room_id_res->fetch_assoc()['id'];

    // Clear old data for this room to avoid duplicates
    // First, delete exclusions linked to these walls
    $conn->query("DELETE FROM area_exclusions WHERE wall_id IN (SELECT id FROM wall_details WHERE room_id = $room_id)");
    $conn->query("DELETE FROM wall_details WHERE room_id = $room_id");
    $conn->query("DELETE FROM customer_measurements_all WHERE enquiry_id = $enq_id_numeric AND room_name = '$r_name'");

    // Ensure area_exclusions table exists
    $conn->query("CREATE TABLE IF NOT EXISTS area_exclusions (
        id INT AUTO_INCREMENT PRIMARY KEY,
        wall_id INT NOT NULL,
        item_type VARCHAR(100),
        length_ft DECIMAL(10,2),
        width_ft DECIMAL(10,2)
    )");

    // 6. Save Walls
    $room_total_cost = 0;
    $room_total_area = 0;

    // Fetch rates for server-side calculation
    $rates = [];
    $rate_res = $conn->query("SELECT name, price_per_sqft FROM paint_rates");
    while($r = $rate_res->fetch_assoc()) { $rates[$r['name']] = (float)$r['price_per_sqft']; }

    if (isset($data['walls']) && is_array($data['walls'])) {
        foreach ($data['walls'] as $wall) {
            $wn = $conn->real_escape_string($wall['wall_name']);
            $pt = $conn->real_escape_string($wall['paint_type']);
            $wl = (float)($wall['length_ft'] ?? 0);
            $wh = (float)($wall['height_ft'] ?? 0);
            $ct = $conn->real_escape_string($wall['coat_type'] ?? 'Single Coat');

            // Calculate Area & Cost
            $wall_area = $wl * $wh;

            // Subtract exclusions from area
            if (isset($wall['exclusions']) && is_array($wall['exclusions'])) {
                foreach ($wall['exclusions'] as $ex) {
                    $ex_l = (float)($ex['length_ft'] ?? 0);
                    $ex_w = (float)($ex['width_ft'] ?? 0);
                    $wall_area -= ($ex_l * $ex_w);
                }
            }
            if ($wall_area < 0) $wall_area = 0;

            $rate = $rates[$pt] ?? 0;
            $wall_cost = $wall_area * $rate;
            if (stripos($ct, 'Double') !== false) $wall_cost *= 1.8;

            $room_total_cost += $wall_cost;
            $room_total_area += $wall_area;

            $hb = (int)($wall['has_base_requirement'] ?? 0);
            $cd = (int)($wall['color_decided'] ?? 0);

            // Determine L, W, H for the database
            $db_l = $wl; $db_w = 0; $db_h = $wh;
            if (stripos($wn, 'Ceiling') !== false) { $db_w = $wh; $db_h = 0; }

            $q1 = "INSERT INTO wall_details (room_id, user_id, customer_name, room_name, wall_name, paint_type, length_ft, width_ft, height_ft, has_base_requirement, color_decided, coat_type)
                  VALUES ($room_id, '$user_id', '$customer_name', '$r_name', '$wn', '$pt', $db_l, $db_w, $db_h, $hb, $cd, '$ct')";
            if (!$conn->query($q1)) throw new Exception("Wall SQL Error: " . $conn->error);

            $wall_id = $conn->insert_id;

            // Save Exclusions
            if (isset($wall['exclusions']) && is_array($wall['exclusions'])) {
                foreach ($wall['exclusions'] as $ex) {
                    $item = $conn->real_escape_string($ex['item_type'] ?? 'Other');
                    $ex_l = (float)($ex['length_ft'] ?? 0);
                    $ex_w = (float)($ex['width_ft'] ?? 0);
                    $conn->query("INSERT INTO area_exclusions (wall_id, item_type, length_ft, width_ft) VALUES ($wall_id, '$item', $ex_l, $ex_w)");
                }
            }
        }
    }

    // 7. Update Room-Wise Quotation Table
    // We do this inside the transaction to ensure data consistency
    $stmt_room = $conn->prepare("INSERT INTO quotation_rooms (enquiry_id, room_name, room_area, room_cost)
                                 VALUES (?, ?, ?, ?)
                                 ON DUPLICATE KEY UPDATE room_area=VALUES(room_area), room_cost=VALUES(room_cost)");
    if (!$stmt_room) throw new Exception("Prepare failed: " . $conn->error);

    $stmt_room->bind_param("isdd", $enq_id_numeric, $r_name, $room_total_area, $room_total_cost);
    if (!$stmt_room->execute()) throw new Exception("Execute failed: " . $stmt_room->error);

    // 8. Update Project Grand Total
    $conn->query("INSERT INTO final_quotations (enquiry_id, customer_name) VALUES ($enq_id_numeric, '$customer_name') ON DUPLICATE KEY UPDATE customer_name='$customer_name'");
    $conn->query("UPDATE final_quotations f
                  SET grand_total = (SELECT IFNULL(SUM(room_cost), 0) FROM quotation_rooms WHERE enquiry_id = f.enquiry_id),
                      total_area = (SELECT IFNULL(SUM(room_area), 0) FROM quotation_rooms WHERE enquiry_id = f.enquiry_id)
                  WHERE enquiry_id = $enq_id_numeric");

    $conn->commit();
    ob_end_clean();
    echo json_encode(["status" => "success", "message" => "Saved successfully", "room_cost" => $room_total_cost]);

} catch (Exception $e) {
    if (isset($conn)) $conn->rollback();
    ob_end_clean();
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>
