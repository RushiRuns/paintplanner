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

    // Enable mysqli exceptions
    mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

    // 4. Get data
    $json = file_get_contents('php://input');
    $data = json_decode($json, true);

    // Allow enquiry_id from either JSON body or Request parameters
    $enquiry_id_raw = $data['enquiry_id'] ?? $_REQUEST['enquiry_id'] ?? '1';

    $enquiry_id = (int)preg_replace('/[^0-9]/', '', $enquiry_id_raw);
    if (empty($enquiry_id) || $enquiry_id <= 0) {
        $enquiry_id = 1; // Last resort fallback
    }

    $user_id = $conn->real_escape_string($data['user_id'] ?? $_REQUEST['user_id'] ?? '');

    // Fetch customer name if not provided
    $customer_name = $data['customer_name'] ?? 'Unknown';
    if ($customer_name == 'Unknown' || empty($customer_name)) {
        $table_enq = $conn->query("SHOW TABLES LIKE 'enquiry'");
        if ($table_enq && $table_enq->num_rows > 0) {
            $name_query = "SELECT full_name FROM enquiry WHERE id = '$enquiry_id'";
            $name_res = $conn->query($name_query);
            if ($name_res && $row = $name_res->fetch_assoc()) {
                $customer_name = $row['full_name'];
            }
        }
    }
    $customer_name = $conn->real_escape_string($customer_name);

    // Create tables if not exists
    $conn->query("CREATE TABLE IF NOT EXISTS painting_addons (
        id INT AUTO_INCREMENT PRIMARY KEY,
        enquiry_id INT NOT NULL,
        addon_name VARCHAR(255) NOT NULL,
        area DECIMAL(10,2) DEFAULT 0,
        paint_type VARCHAR(255),
        cost DECIMAL(10,2) DEFAULT 0,
        UNIQUE KEY (enquiry_id, addon_name)
    )");

    $conn->query("CREATE TABLE IF NOT EXISTS quotation_rooms (
        id INT AUTO_INCREMENT PRIMARY KEY,
        enquiry_id INT NOT NULL,
        room_name VARCHAR(100) NOT NULL,
        room_area DECIMAL(10,2) DEFAULT 0,
        room_cost DECIMAL(10,2) DEFAULT 0,
        UNIQUE KEY (enquiry_id, room_name)
    )");

    $conn->query("CREATE TABLE IF NOT EXISTS final_quotations (
        enquiry_id INT PRIMARY KEY,
        customer_name VARCHAR(255),
        total_area DECIMAL(10,2) DEFAULT 0,
        grand_total DECIMAL(10,2) DEFAULT 0
    )");

    $conn->begin_transaction();

    // 1. Fetch rates
    $rates = [];
    $table_check = $conn->query("SHOW TABLES LIKE 'paint_rates'");
    if ($table_check && $table_check->num_rows > 0) {
        $res_rates = $conn->query("SELECT name, price_per_sqft FROM paint_rates");
        while($r = $res_rates->fetch_assoc()) {
            $rates[$r['name']] = (float)$r['price_per_sqft'];
        }
    } else {
        // Fallback dummy data if table is missing
        $rates = [
            "Tractor Uno" => 7,
            "Tractor Emulsion" => 10,
            "Premium Emulsion" => 12,
            "Apex Weatherproof" => 15,
            "Ultma( Fresh Paint)" => 18,
            "Waterproofing" => 45,
            "Wallpaper Installation" => 25,
            "Wallpaper (Not Included)" => 25
        ];
    }

    // Fetch Material Prices for Addons
    $res_mat = $conn->query("SHOW TABLES LIKE 'material_prices'");
    if ($res_mat && $res_mat->num_rows > 0) {
        $res_prices = $conn->query("SELECT name, price FROM material_prices");
        while($m = $res_prices->fetch_assoc()) {
            $rates[$m['name']] = (float)$m['price'];
        }
    }

    $total_addon_cost = 0;
    $total_addon_area = 0;

    // 2. Clear previous addons for this enquiry
    $conn->query("DELETE FROM painting_addons WHERE enquiry_id = $enquiry_id");

    if (isset($data['addons']) && is_array($data['addons'])) {
        foreach ($data['addons'] as $addon) {
            $name = $conn->real_escape_string($addon['name']);
            $area = (float)($addon['area'] ?? 0);
            $paint = $conn->real_escape_string($addon['paint_type']);

            // Special cases for units/prices from image
            $rate = $rates[$paint] ?? 0;
            if (strpos($name, "Door Painting") !== false) {
                $rate = $rates['Door'] ?? 888;
            }
            if (strpos($name, "Grouting") !== false) {
                $rate = $rates['Grouting'] ?? 516;
            }

            if (isset($addon['manual_price'])) {
                $cost = (float)$addon['manual_price'];
            } else {
                $cost = $area * $rate;
            }

            $total_addon_cost += $cost;
            $total_addon_area += $area;

            $stmt = $conn->prepare("INSERT INTO painting_addons (enquiry_id, addon_name, area, paint_type, cost) VALUES (?, ?, ?, ?, ?)");
            if (!$stmt) throw new Exception("Prepare Addon Error: " . $conn->error);
            $stmt->bind_param("isdsd", $enquiry_id, $name, $area, $paint, $cost);
            if (!$stmt->execute()) throw new Exception("Execute Addon Error: " . $stmt->error);
        }
    }

    // 3. Update quotation_rooms
    $stmt_room = $conn->prepare("INSERT INTO quotation_rooms (enquiry_id, room_name, room_area, room_cost)
                                 VALUES (?, 'Painting Addon', ?, ?)
                                 ON DUPLICATE KEY UPDATE room_area=VALUES(room_area), room_cost=VALUES(room_cost)");
    if (!$stmt_room) throw new Exception("Prepare Room Error: " . $conn->error);
    $stmt_room->bind_param("idd", $enquiry_id, $total_addon_area, $total_addon_cost);
    if (!$stmt_room->execute()) throw new Exception("Execute Room Error: " . $stmt_room->error);

    // 4. Update final grand total
    $conn->query("INSERT INTO final_quotations (enquiry_id, customer_name) VALUES ($enquiry_id, '$customer_name') ON DUPLICATE KEY UPDATE customer_name='$customer_name'");

    $update_final = "UPDATE final_quotations f
                  SET grand_total = (SELECT IFNULL(SUM(room_cost), 0) FROM quotation_rooms WHERE enquiry_id = f.enquiry_id),
                      total_area = (SELECT IFNULL(SUM(room_area), 0) FROM quotation_rooms WHERE enquiry_id = f.enquiry_id)
                  WHERE enquiry_id = $enquiry_id";
    if (!$conn->query($update_final)) throw new Exception("Update Final Error: " . $conn->error);

    $conn->commit();
    ob_end_clean();
    echo json_encode(["status" => "success", "message" => "Addons saved successfully", "total_cost" => $total_addon_cost]);

} catch (Exception $e) {
    if (isset($conn)) $conn->rollback();
    ob_end_clean();
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}

if (isset($conn)) $conn->close();
?>
