<?php
/**
 * Paint Planner - Consolidated Job Details View (JSON API Endpoint)
 * Returns a complete, unified structured dataset of all room measurements, wall details, exclusions, and color choices.
 */

// Disable displaying errors to the user to prevent leakage of sensitive system paths and database schemas
error_reporting(E_ALL);
ini_set('display_errors', 0);

header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "Database connection file 'dbcon.php' is missing."]));
}
require_once('dbcon.php');

$enquiry_id_raw = $_GET['enquiry_id'] ?? '1';
$enquiry_id = preg_replace('/[^0-9]/', '', $enquiry_id_raw);

if (empty($enquiry_id)) {
    die(json_encode(["success" => false, "message" => "Error: A valid Enquiry ID is required. Example: ?enquiry_id=1"]));
}

try {
    // 1. Fetch Enquiry, User Profile and Final Quotations details
    $sql_enq = "SELECT e.*, u.full_name AS reg_name, u.phone_number AS reg_phone, u.address AS reg_address,
                       f.grand_total, f.total_area
                FROM enquiry e
                LEFT JOIN users u ON e.user_email = u.email
                LEFT JOIN final_quotations f ON e.id = f.enquiry_id
                WHERE e.id = ?";
    $stmt = $conn->prepare($sql_enq);
    $stmt->bind_param("i", $enquiry_id);
    $stmt->execute();
    $res_enq = $stmt->get_result();

    if (!$res_enq || $res_enq->num_rows == 0) {
        throw new Exception("Enquiry record not found for ID: " . $enquiry_id);
    }
    $job = $res_enq->fetch_assoc();
    $stmt->close();

    // Parse names, phone numbers, and addresses
    $customer_name = !empty($job['reg_name']) ? $job['reg_name'] : ($job['full_name'] ?? "Unknown Customer");
    $customer_phone = !empty($job['reg_phone']) ? $job['reg_phone'] : ($job['phone_number'] ?? "Not Provided");
    $customer_email = $job['user_email'] ?? "Not Provided";
    $enquiry_address = trim(($job['flat_no'] ?? "") . " " . ($job['landmark'] ?? "") . ", " . ($job['location_name'] ?? ""));
    $address = !empty($enquiry_address) ? $enquiry_address : ($job['reg_address'] ?? "Address not set");
    $bhk_type = $job['bhk_type'] ?? "General";
    $carpet_area = $job['carpet_area'] ?? "0";
    $schedule_date = $job['schedule_date'] ?? "Not Scheduled";
    $schedule_time = $job['schedule_time'] ?? "";
    $services = trim(($job['painting'] ?? "") . " " . ($job['home_renovation'] ?? ""));
    if (empty($services)) $services = "General Painting";
    $status = ucfirst(strtolower($job['status'] ?? 'pending'));

    $grand_total = (float)($job['grand_total'] ?? 0);
    $grand_area = (float)($job['total_area'] ?? 0);

    // Fetch rates from paint_rates for dynamic wall cost calculations
    $rates = [];
    $res_rates = $conn->query("SELECT name, price_per_sqft FROM paint_rates");
    if ($res_rates) {
        while($r = $res_rates->fetch_assoc()) {
            $rates[$r['name']] = (float)$r['price_per_sqft'];
        }
    }
    // Standard fallbacks if database table is missing/empty
    if (!isset($rates["Tractor Uno"])) $rates["Tractor Uno"] = 7.0;
    if (!isset($rates["Tractor Emulsion"])) $rates["Tractor Emulsion"] = 10.0;
    if (!isset($rates["Premium Emulsion"])) $rates["Premium Emulsion"] = 12.0;
    if (!isset($rates["Apex Weatherproof"])) $rates["Apex Weatherproof"] = 15.0;
    if (!isset($rates["Wallpaper (Not Included)"])) $rates["Wallpaper (Not Included)"] = 25.0;
    if (!isset($rates["Waterproofing"])) $rates["Waterproofing"] = 45.0;

    // 2. Fetch Room Summary and measurements
    $sql_rooms = "SELECT id AS room_internal_id, room_name, l_ft, w_ft, h_ft 
                  FROM room_measurements 
                  WHERE enquiry_id = ?";
    $stmt_rooms = $conn->prepare($sql_rooms);
    $stmt_rooms->bind_param("i", $enquiry_id);
    $stmt_rooms->execute();
    $res_rooms = $stmt_rooms->get_result();

    $rooms = [];
    while ($room = $res_rooms->fetch_assoc()) {
        $room_id = $room['room_internal_id'];
        $room_name = $room['room_name'];
        
        // Fetch room cost and area from quotation_rooms
        $sql_q_room = "SELECT room_area, room_cost FROM quotation_rooms WHERE enquiry_id = ? AND room_name = ? LIMIT 1";
        $stmt_qr = $conn->prepare($sql_q_room);
        $stmt_qr->bind_param("is", $enquiry_id, $room_name);
        $stmt_qr->execute();
        $res_qr = $stmt_qr->get_result();
        $q_data = $res_qr->fetch_assoc();
        $stmt_qr->close();

        $room_area = $q_data ? (float)$q_data['room_area'] : 0.0;
        $room_cost = $q_data ? (float)$q_data['room_cost'] : 0.0;

        $room_item = [
            "room_name" => $room_name,
            "l_ft" => (float)$room['l_ft'],
            "w_ft" => (float)$room['w_ft'],
            "h_ft" => (float)$room['h_ft'],
            "area" => $room_area,
            "cost" => $room_cost,
            "walls" => []
        ];

        // Fetch walls details for this room
        $sql_walls = "SELECT id AS wall_internal_id, wall_name, paint_type, length_ft, width_ft, height_ft, 
                             has_base_requirement, color_decided, coat_type
                      FROM wall_details 
                      WHERE room_id = ?";
        $stmt_walls = $conn->prepare($sql_walls);
        $stmt_walls->bind_param("i", $room_id);
        $stmt_walls->execute();
        $res_walls = $stmt_walls->get_result();

        while ($wall = $res_walls->fetch_assoc()) {
            $wall_id = $wall['wall_internal_id'];
            
            // Fetch exclusions for this wall
            $sql_ex = "SELECT item_type, length_ft, width_ft FROM area_exclusions WHERE wall_id = ?";
            $stmt_ex = $conn->prepare($sql_ex);
            $stmt_ex->bind_param("i", $wall_id);
            $stmt_ex->execute();
            $res_ex = $stmt_ex->get_result();
            
            $exclusions = [];
            while ($ex = $res_ex->fetch_assoc()) {
                $exclusions[] = [
                    "item_type" => $ex['item_type'],
                    "length_ft" => (float)$ex['length_ft'],
                    "width_ft" => (float)$ex['width_ft'],
                    "area" => (float)($ex['length_ft'] * $ex['width_ft'])
                ];
            }
            $stmt_ex->close();
            
            // Calculate dynamic net wall area and wall cost
            $w_len = (float)$wall['length_ft'];
            $w_hi = (float)$wall['height_ft'];
            $w_wi = (float)$wall['width_ft'];
            
            $effective_h = ($w_hi > 0) ? $w_hi : (($w_wi > 0) ? $w_wi : 1.0);
            $wall_gross_area = $w_len * $effective_h;
            
            $ex_sum = 0.0;
            foreach ($exclusions as $ex) {
                $ex_sum += $ex['area'];
            }
            $wall_net_area = max(0.0, $wall_gross_area - $ex_sum);
            
            $pt = $wall['paint_type'];
            $ct = $wall['coat_type'];
            $rate = isset($rates[$pt]) ? $rates[$pt] : 12.0;
            
            $wall_cost = $wall_net_area * $rate;
            if (stripos($ct, 'Double') !== false) {
                $wall_cost *= 1.8;
            }
            
            $room_item['walls'][] = [
                "wall_name" => $wall['wall_name'],
                "paint_type" => $pt,
                "length_ft" => $w_len,
                "width_ft" => $w_wi,
                "height_ft" => $w_hi,
                "gross_area" => $wall_gross_area,
                "net_area" => $wall_net_area,
                "has_base_requirement" => (int)$wall['has_base_requirement'] === 1,
                "color_decided" => (int)$wall['color_decided'] === 1,
                "coat_type" => $ct,
                "exclusions" => $exclusions,
                "wall_cost" => round($wall_cost, 2)
            ];
        }
        $stmt_walls->close();
        $rooms[] = $room_item;
    }
    $stmt_rooms->close();

    // 3. Fetch Painting Addons
    $sql_addons = "SELECT addon_name, paint_type, area, cost FROM painting_addons WHERE enquiry_id = ?";
    $stmt_addons = $conn->prepare($sql_addons);
    $stmt_addons->bind_param("i", $enquiry_id);
    $stmt_addons->execute();
    $res_addons = $stmt_addons->get_result();

    $addons = [];
    while ($addon = $res_addons->fetch_assoc()) {
        $addons[] = [
            "addon_name" => $addon['addon_name'],
            "paint_type" => $addon['paint_type'],
            "area" => (float)$addon['area'],
            "cost" => (float)$addon['cost']
        ];
    }
    $stmt_addons->close();

    // Double check totals if 0
    if ($grand_total <= 0) {
        foreach ($rooms as $r) {
            $grand_total += $r['cost'];
            $grand_area += $r['area'];
        }
        foreach ($addons as $ad) {
            $grand_total += $ad['cost'];
            $grand_area += $ad['area'];
        }
    }

    $response = [
        "success" => true,
        "data" => [
            "job_details" => [
                "id" => "#ENQ-" . $job['id'],
                "customer_name" => $customer_name,
                "customer_phone" => $customer_phone,
                "customer_email" => $customer_email,
                "services" => $services,
                "status" => $status,
                "schedule_date" => $schedule_date,
                "schedule_time" => $schedule_time,
                "address" => $address,
                "bhk_type" => $bhk_type,
                "carpet_area" => (float)$carpet_area,
                "grand_total" => round($grand_total, 2),
                "total_area" => round($grand_area, 2)
            ],
            "rooms" => $rooms,
            "addons" => $addons
        ]
    ];

    echo json_encode($response);

} catch (Exception $e) {
    echo json_encode([
        "success" => false,
        "message" => $e->getMessage()
    ]);
}

$conn->close();
?>
