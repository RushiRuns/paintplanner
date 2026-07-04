<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

// Helper to check if table exists
if (!function_exists('tableExists')) {
    function tableExists($conn, $table) {
        $res = $conn->query("SHOW TABLES LIKE '$table'");
        return $res && $res->num_rows > 0;
    }
}

$user_id = $_POST['user_id'] ?? $_GET['user_id'] ?? '';

try {
    // 1. Determine if this user is a partner and what services they offer
    $is_partner = false;
    $p_id = "";
    $p_email = "";
    $p_ref_id = "";
    $p_painting = "";
    $p_renovation = "";

    if (!empty($user_id) && strtolower($user_id) !== 'all') {
        // First check if partners table exists
        $p_check = $conn->query("SHOW TABLES LIKE 'partners'");
        if ($p_check && $p_check->num_rows > 0) {
            $p_stmt = $conn->prepare("SELECT id, email, ref_id, painting_services, renovation_services FROM partners WHERE id = ? OR email = ? OR ref_id = ? OR id = ?");
            if ($p_stmt) {
                $lookup_id = $user_id;
                $numeric_id = preg_replace('/[^0-9]/', '', $user_id);
                if (empty($numeric_id)) {
                    $numeric_id = "-1"; // dummy value if no digits
                }
                $p_stmt->bind_param("ssss", $lookup_id, $lookup_id, $lookup_id, $numeric_id);
                $p_stmt->execute();
                $p_res = $p_stmt->get_result();
                if ($p_res->num_rows > 0) {
                    $p_row = $p_res->fetch_assoc();
                    $is_partner = true;
                    $p_id = $p_row['id'];
                    $p_email = $p_row['email'];
                    $p_ref_id = $p_row['ref_id'];
                    $p_painting = $p_row['painting_services'] ?? "";
                    $p_renovation = $p_row['renovation_services'] ?? "";
                }
                $p_stmt->close();
            }
        }
    }

    $hasEnquiry = tableExists($conn, 'enquiry');
    $hasOngoing = tableExists($conn, 'ongoing_jobs');
    $hasCompleted = tableExists($conn, 'completed_jobs');

    if (!$hasEnquiry && !$hasOngoing && !$hasCompleted) {
        echo json_encode(["status" => "success", "bookings" => []]);
        exit;
    }

    // Check if column assigned_partner_uid exists in enquiry table
    $has_partner_uid = false;
    $chk_col = $conn->query("SHOW COLUMNS FROM enquiry LIKE 'assigned_partner_uid'");
    if ($chk_col && $chk_col->num_rows > 0) {
        $has_partner_uid = true;
    }

    // Add 'source_table' literal to each SELECT to distinguish them in the app
    // Also include assigned_to (coalesced with assigned_partner_uid if it exists)
    $e_cols = "e.id, e.full_name, e.user_email, e.bhk_type, e.carpet_area, e.painting, e.home_renovation, e.status, e.schedule_date, e.schedule_time, e.location_name, e.latitude, e.longitude, e.flat_no, e.landmark, e.is_favourite, " . ($has_partner_uid ? "COALESCE(e.assigned_to, e.assigned_partner_uid) AS assigned_to" : "e.assigned_to") . ", 'enquiry' as source_table";
    $o_cols = "o.original_enquiry_id AS id, o.full_name, o.user_email, o.bhk_type, o.carpet_area, o.painting, o.home_renovation, o.status, o.schedule_date, o.schedule_time, o.location_name, o.latitude, o.longitude, o.flat_no, o.landmark, o.is_favourite, o.assigned_to, 'ongoing' as source_table";
    $c_cols = "c.original_enquiry_id AS id, c.full_name, c.user_email, c.bhk_type, c.carpet_area, c.painting, c.home_renovation, c.status, c.schedule_date, c.schedule_time, c.location_name, c.latitude, c.longitude, c.flat_no, c.landmark, c.is_favourite, c.assigned_to, 'completed' as source_table";

    $queries = [];
    $all_params = [];
    $all_types = "";

    $tables_info = [
        'enquiry' => ['has' => $hasEnquiry, 'alias' => 'e', 'cols' => $e_cols],
        'ongoing_jobs' => ['has' => $hasOngoing, 'alias' => 'o', 'cols' => $o_cols],
        'completed_jobs' => ['has' => $hasCompleted, 'alias' => 'c', 'cols' => $c_cols]
    ];

    foreach ($tables_info as $tableName => $info) {
        if (!$info['has']) continue;

        $alias = $info['alias'];
        $sql = "SELECT {$info['cols']}, u.full_name AS reg_name, u.phone_number AS reg_phone, u.address AS reg_address
                FROM $tableName $alias LEFT JOIN users u ON $alias.user_email = u.email";

        $where = [];
        $params = [];
        $types = "";

        if (strtolower($user_id) !== 'all' && !empty($user_id)) {
            if ($is_partner) {
                // PARTNER LOGIC:
                // Generate all possible partner identifiers to support different admin assignment formats
                $partner_identifiers = [
                    $p_id,
                    "PTN-" . $p_id,
                    "PART-" . $p_id,
                    $p_email,
                    $p_ref_id,
                    "PTN-" . $p_ref_id,
                    "PART-" . $p_ref_id,
                    str_ireplace('PART-', 'PTN-', $p_ref_id),
                    str_ireplace('PTN-', 'PART-', $p_ref_id)
                ];
                $partner_identifiers = array_unique(array_filter(array_map('trim', $partner_identifiers)));

                $subWhereParts = [];
                foreach ($partner_identifiers as $ident) {
                    $subWhereParts[] = "$alias.assigned_to = ?";
                    $params[] = $ident;
                    $types .= "s";
                }

                if ($tableName === 'enquiry' && $has_partner_uid) {
                    foreach ($partner_identifiers as $ident) {
                        $subWhereParts[] = "$alias.assigned_partner_uid = ?";
                        $params[] = $ident;
                        $types .= "s";
                    }
                }

                $subWhere = "(" . implode(" OR ", $subWhereParts) . ")";
                $where[] = $subWhere;
            } else {
                // CUSTOMER LOGIC: Show their own enquiries
                $where[] = "$alias.user_email = ?";
                $params[] = $user_id;
                $types .= "s";
            }
        }

        if (!empty($where)) {
            $sql .= " WHERE " . implode(" AND ", $where);
        }

        $queries[] = "($sql)";
        $all_params = array_merge($all_params, $params);
        $all_types .= $types;
    }

    $final_sql = implode(" UNION ALL ", $queries) . " ORDER BY id DESC";

    $stmt = $conn->prepare($final_sql);
    if (!$stmt) {
        echo json_encode(["status" => "error", "message" => "Database Query Error: " . $conn->error]);
        exit;
    }

    if (!empty($all_params)) {
        $stmt->bind_param($all_types, ...$all_params);
    }

    $stmt->execute();
    $result = $stmt->get_result();

    $enquiries = [];
    if ($result) {
        while ($row = $result->fetch_assoc()) {
            $name = !empty($row['reg_name']) ? $row['reg_name'] : (!empty($row['full_name']) ? $row['full_name'] : "Customer");
            $phone = !empty($row['reg_phone']) ? $row['reg_phone'] : ($row['customer_phone'] ?? "");
            $addr = trim(($row['flat_no'] ?? "") . " " . ($row['landmark'] ?? "") . ", " . ($row['location_name'] ?? ""), ", ");
            if (empty($addr)) $addr = $row['reg_address'] ?? "Address not provided";

            $enquiries[] = [
                "id" => "#ENQ-" . $row['id'],
                "customer_name" => $name,
                "customer_phone" => $phone,
                "services" => trim(($row['painting'] ?? "") . ", " . ($row['home_renovation'] ?? ""), ", "),
                "painting" => $row['painting'] ?? '',
                "home_renovation" => $row['home_renovation'] ?? '',
                "status" => ucfirst($row['status'] ?? 'pending'),
                "date" => ($row['schedule_date'] ?? "") . " " . ($row['schedule_time'] ?? ""),
                "address" => $addr,
                "contact" => $row['user_email'] ?? "",
                "bhk_type" => $row['bhk_type'] ?? "",
                "carpet_area" => $row['carpet_area'] ?? "",
                "latitude" => $row['latitude'] ?? "",
                "longitude" => $row['longitude'] ?? "",
                "is_favourite" => (int)($row['is_favourite'] ?? 0),
                "source_table" => $row['source_table'],
                "assigned_to" => $row['assigned_to']
            ];
        }
    }
    echo json_encode(["status" => "success", "bookings" => $enquiries]);
} catch (Exception $e) {
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>
