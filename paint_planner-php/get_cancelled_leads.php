<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');
require_once('dbcon.php');

$user_id = $_POST['user_id'] ?? $_GET['user_id'] ?? '';

// Determine if this user is a partner
$is_partner = false;
$p_id = "";
$p_email = "";
$p_ref_id = "";
$p_painting = "";
$p_renovation = "";

if (!empty($user_id) && strtolower($user_id) !== 'all') {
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

$sql = "SELECT original_enquiry_id as id, full_name as customer_name, user_email as customer_phone, 
        bhk_type, carpet_area, painting, home_renovation, location_name as address, 
        latitude, longitude, schedule_date, schedule_time, status, assigned_to
        FROM cancelled_leads";

$params = [];
$types = "";
$where = [];

if (strtolower($user_id) !== 'all' && !empty($user_id)) {
    if ($is_partner) {
        // Show cancelled leads assigned to this partner OR matched unassigned ones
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
            $subWhereParts[] = "assigned_to = ?";
            $params[] = $ident;
            $types .= "s";
        }
        $subWhere = "(" . implode(" OR ", $subWhereParts) . ")";

        $where[] = $subWhere;
    } else {
        $where[] = "user_email = ?";
        $params[] = $user_id;
        $types .= "s";
    }
}

if (!empty($where)) {
    $sql .= " WHERE " . implode(" AND ", $where);
}

$sql .= " ORDER BY cancelled_at DESC";

$stmt = $conn->prepare($sql);
if ($stmt) {
    if (!empty($params)) {
        $stmt->bind_param($types, ...$params);
    }
    $stmt->execute();
    $result = $stmt->get_result();
} else {
    $result = false;
}

$bookings = [];
if ($result && $result->num_rows > 0) {
    while($row = $result->fetch_assoc()) {
        $row['id'] = "ENQ-" . $row['id'];
        $row['title'] = $row['bhk_type'] . " Enquiry";
        $row['services'] = trim($row['painting'] . ($row['home_renovation'] ? ", " . $row['home_renovation'] : ""), ", ");
        $row['date'] = $row['schedule_date'] . " " . $row['schedule_time'];
        $row['source_table'] = "cancelled";
        $bookings[] = $row;
    }
}
echo json_encode(["status" => "success", "bookings" => $bookings]);
?>