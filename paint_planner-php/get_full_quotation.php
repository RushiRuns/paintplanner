<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$enquiry_id = $_GET['enquiry_id'] ?? '1';

if (empty($enquiry_id)) {
    $enquiry_id = '1';
}

try {
    $enq_id_numeric = (int)preg_replace('/[^0-9]/', '', $enquiry_id);
    if ($enq_id_numeric <= 0) $enq_id_numeric = 1;

    // 1. Fetch Room Summary and Dimensions
    // We combine room_measurements (dimensions) and quotation_rooms (cost/area)
    $sql_summary = "(SELECT r.id as room_internal_id, r.room_name, r.l_ft, r.w_ft, r.h_ft,
                    IFNULL(q.room_area, 0) as stored_area, IFNULL(q.room_cost, 0) as room_cost
                    FROM room_measurements r
                    LEFT JOIN quotation_rooms q ON r.enquiry_id = q.enquiry_id AND r.room_name = q.room_name
                    WHERE r.enquiry_id = ?)
                    UNION
                    (SELECT 0 as room_internal_id, q.room_name, 0 as l_ft, 0 as w_ft, 0 as h_ft,
                    q.room_area as stored_area, q.room_cost
                    FROM quotation_rooms q
                    LEFT JOIN room_measurements r ON q.enquiry_id = r.enquiry_id AND q.room_name = r.room_name
                    WHERE q.enquiry_id = ? AND r.id IS NULL)";

    $stmt_summary = $conn->prepare($sql_summary);
    $stmt_summary->bind_param("ii", $enq_id_numeric, $enq_id_numeric);
    $stmt_summary->execute();
    $res_summary = $stmt_summary->get_result();

    if (!$res_summary) throw new Exception("Summary query failed: " . $conn->error);

    $quotation = [];
    while ($room_sum = $res_summary->fetch_assoc()) {
        $room_name = $room_sum['room_name'];
        $room_internal_id = $room_sum['room_internal_id'];

        $room_data = [
            "room_name" => $room_name,
            "room_cost" => (float)($room_sum['room_cost'] ?? 0),
            "room_area" => (float)($room_sum['stored_area'] ?? 0),
            "l_ft" => (float)($room_sum['l_ft'] ?? 0),
            "w_ft" => (float)($room_sum['w_ft'] ?? 0),
            "h_ft" => (float)($room_sum['h_ft'] ?? 0),
            "walls" => []
        ];

        // 2. Fetch Detailed Walls
        if ($room_name === 'Painting Addon') {
            $sql_walls = "SELECT addon_name as wall_name, paint_type, area as length_ft, 1 as height_ft, 0 as width_ft, cost
                           FROM painting_addons
                           WHERE enquiry_id = '$enq_id_numeric'";
        } else {
            $sql_walls = "SELECT id, wall_name, paint_type, length_ft, height_ft, width_ft, coat_type, color_decided
                          FROM wall_details
                          WHERE room_id = '$room_internal_id'";
        }
        $res_walls = $conn->query($sql_walls);

        $calculated_area = 0;
        if ($res_walls && $res_walls->num_rows > 0) {
            while ($wall_row = $res_walls->fetch_assoc()) {
                $w_len = (float)$wall_row['length_ft'];
                $w_hi = (float)$wall_row['height_ft'];
                $w_wi = (float)($wall_row['width_ft'] ?? 0);

                // Logic: if height is 0 (Ceiling), use width. Else use height.
                $effective_h = ($w_hi > 0) ? $w_hi : (($w_wi > 0) ? $w_wi : 1);
                $w_area = $w_len * $effective_h;
                $calculated_area += $w_area;

                if ($room_name === 'Painting Addon') {
                    $room_data['walls'][] = [
                        "wall_name" => $wall_row['wall_name'],
                        "paint_type" => $wall_row['paint_type'],
                        "length_ft" => $w_len,
                        "height_ft" => $w_hi,
                        "width_ft" => 0,
                        "coat_type" => "Single Coat",
                        "color_decided" => "Yes",
                        "exclusions" => [],
                        "stored_cost" => (float)($wall_row['cost'] ?? 0)
                    ];
                } else {
                    $wall_id = $wall_row['id'];
                    $sql_ex = "SELECT item_type, length_ft, width_ft FROM area_exclusions WHERE wall_id = '$wall_id'";
                    $res_ex = $conn->query($sql_ex);
                    $exclusions = [];
                    $exclusion_area = 0;
                    while ($ex_data = $res_ex->fetch_assoc()) {
                        $exclusions[] = [
                            "item_type" => $ex_data['item_type'],
                            "length_ft" => (float)$ex_data['length_ft'],
                            "width_ft" => (float)$ex_data['width_ft']
                        ];
                        $exclusion_area += ($ex_data['length_ft'] * $ex_data['width_ft']);
                    }

                    // Calculate individual wall cost for app fallback
                    $w_pt = $wall_row['paint_type'];
                    $w_ct = $wall_row['coat_type'];
                    $w_rate = $rates[$w_pt] ?? 0;
                    $w_net_area = max(0, $w_area - $exclusion_area);
                    $w_cost = $w_net_area * $w_rate;
                    if (stripos($w_ct, 'Double') !== false) $w_cost *= 1.8;

                    $room_data['walls'][] = [
                        "wall_name" => $wall_row['wall_name'],
                        "paint_type" => $w_pt,
                        "length_ft" => $w_len,
                        "height_ft" => $w_hi,
                        "width_ft" => $w_wi,
                        "coat_type" => $w_ct,
                        "has_base_requirement" => (int)$wall_row['has_base_requirement'],
                        "color_decided" => ($wall_row['color_decided'] == '1' || strtolower($wall_row['color_decided']) == 'yes') ? 'Yes' : 'No',
                        "color_decided_val" => (int)$wall_row['color_decided'],
                        "exclusions" => $exclusions,
                        "stored_cost" => (float)$w_cost
                    ];
                }
            }
        }

        // If stored area is 0, use the calculated area from walls
        if ($room_data['room_area'] <= 0) {
            $room_data['room_area'] = $calculated_area;
        }

        // Final Fallback: calculate from dimensions if area is still 0
        if ($room_data['room_area'] <= 0 && $room_data['l_ft'] > 0 && $room_data['h_ft'] > 0) {
            $l = $room_data['l_ft'];
            $w = $room_data['w_ft'];
            $h = $room_data['h_ft'];
            // Standard formula: 2 * (L+W) * H + L*W (ceiling)
            $room_data['room_area'] = (2 * ($l + $w) * $h) + ($l * $w);
        }

        $quotation[] = $room_data;
    }

    // Fallback: If no measurements/rooms yet, show the requested services from enquiry
    if (count($quotation) === 0) {
        $sql_enq = "SELECT bhk_type, painting, home_renovation, carpet_area FROM enquiry WHERE id = ?";
        $stmt_enq = $conn->prepare($sql_enq);
        $stmt_enq->bind_param("i", $enq_id_numeric);
        $stmt_enq->execute();
        $res_enq = $stmt_enq->get_result();
        if ($enq = $res_enq->fetch_assoc()) {
            $p = !empty($enq['painting']) ? $enq['painting'] : "";
            $r = !empty($enq['home_renovation']) ? $enq['home_renovation'] : "";
            $services = trim($p . ($p && $r ? ", " : "") . $r);
            if (empty($services)) $services = "Painting & Renovation";

            $quotation[] = [
                "room_name" => "Requirement Summary",
                "room_cost" => 0,
                "room_area" => (float)($enq['carpet_area'] ?? 0),
                "l_ft" => 0, "w_ft" => 0, "h_ft" => 0,
                "walls" => [
                    [
                        "wall_name" => "Customer Selected Services",
                        "paint_type" => $services,
                        "length_ft" => (float)($enq['carpet_area'] ?? 0),
                        "height_ft" => 1,
                        "width_ft" => 0,
                        "coat_type" => "Inspection Required",
                        "color_decided" => "No",
                        "exclude_name" => "",
                        "exclude_length" => 0,
                        "exclude_width" => 0
                    ]
                ]
            ];
        }
    }

    // 3. Fetch Paint Rates
    $rates = [];
    $res_rates = $conn->query("SELECT name, price_per_sqft FROM paint_rates");
    if (!$res_rates) {
        // Fallback for missing table
        $rates = [
            "Tractor Uno" => 7,
            "Tractor Emulsion" => 10,
            "Premium Emulsion" => 12,
            "Apex Weatherproof" => 15
        ];
    } else {
        while($r = $res_rates->fetch_assoc()) {
            $rates[$r['name']] = (float)$r['price_per_sqft'];
        }
    }

    // 4. Fetch Material Prices (Door, Grouting etc)
    $res_mat = $conn->query("SELECT name, price FROM material_prices");
    if ($res_mat) {
        while($m = $res_mat->fetch_assoc()) {
            $name = $m['name'];
            $price = (float)$m['price'];
            $rates[$name] = $price;
            // Add variations to match app keys
            if ($name === 'Door') $rates["Standard (₹888/unit)"] = $price;
            if ($name === 'Grouting') $rates["Standard (₹516/unit)"] = $price;
        }
    }

    // Fallback addon rates if table is empty or missing
    if (!isset($rates["Wallpaper (Not Included)"])) $rates["Wallpaper (Not Included)"] = 25.0;
    if (!isset($rates["Waterproofing"])) $rates["Waterproofing"] = 45.0;

    echo json_encode([
        "success" => true,
        "quotation" => $quotation,
        "rates" => $rates
    ]);

} catch (Exception $e) {
    echo json_encode(["success" => false, "message" => $e->getMessage()]);
}

$conn->close();
?>  