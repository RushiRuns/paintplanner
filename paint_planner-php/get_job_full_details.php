    <?php
    header('Access-Control-Allow-Origin: *');
    header('Content-Type: application/json; charset=UTF-8');

    if (!file_exists('dbcon.php')) {
        die(json_encode(["success" => false, "message" => "dbcon.php missing"]));
    }
    require_once('dbcon.php');

    $enquiry_id_raw = $_GET['enquiry_id'] ?? '';
    $enquiry_id = preg_replace('/[^0-9]/', '', $enquiry_id_raw);

    if (empty($enquiry_id)) {
        die(json_encode(["success" => false, "message" => "Invalid Enquiry ID"]));
    }

    try {
        // 1. Fetch Enquiry Details
        $sql_enq = "SELECT e.*, u.full_name AS reg_name, u.phone_number AS reg_phone, u.address AS reg_address
                    FROM enquiry e
                    LEFT JOIN users u ON e.user_email = u.email
                    WHERE e.id = '$enquiry_id'";
        $res_enq = $conn->query($sql_enq);

        if (!$res_enq || $res_enq->num_rows == 0) {
            throw new Exception("Enquiry not found");
        }

        $row = $res_enq->fetch_assoc();

        $name = !empty($row['reg_name']) ? $row['reg_name'] : (!empty($row['full_name']) ? $row['full_name'] : ($row['bhk_type'] ? $row['bhk_type'] . " Enquiry" : "New Enquiry"));
        $phone = !empty($row['reg_phone']) ? $row['reg_phone'] : ($row['phone_number'] ?? "");
        $enquiry_address = trim(($row['flat_no'] ?? "") . " " . ($row['landmark'] ?? "") . ", " . ($row['location_name'] ?? ""));
        $final_address = !empty($enquiry_address) ? $enquiry_address : ($row['reg_address'] ?? "Address not set");

        $p = !empty($row['painting']) ? $row['painting'] : "";
        $r = !empty($row['home_renovation']) ? $row['home_renovation'] : "";
        $combined_services = trim($p . ($p && $r ? ", " : "") . $r);
        if (empty($combined_services)) $combined_services = "General Painting";

        $job_details = [
            "id" => "#ENQ-" . $row['id'],
            "customer_name" => $name,
            "customer_phone" => $phone,
            "services" => $combined_services,
            "status" => ucfirst($row['status'] ?? 'pending'),
            "date" => ($row['schedule_date'] ?? "Not set") . " " . ($row['schedule_time'] ?? ""),
            "address" => $final_address,
            "bhk_type" => $row['bhk_type'] ?? "",
            "carpet_area" => ($row['carpet_area'] ?? "0") . " sqft",
            "summary_table_url" => "view_job_summary.php?enquiry_id=" . $row['id']
        ];

        // 2. Fetch Rooms getting work
        $rooms = [];
        $sql_rooms = "SELECT DISTINCT room_name FROM room_measurements WHERE enquiry_id = '$enquiry_id'
                      UNION
                      SELECT DISTINCT room_name FROM quotation_rooms WHERE enquiry_id = '$enquiry_id' AND room_area > 0";
        $res_rooms = $conn->query($sql_rooms);
        if ($res_rooms) {
            while ($room = $res_rooms->fetch_assoc()) {
                if ($room['room_name'] != 'Painting Addon') {
                    $rooms[] = $room['room_name'];
                }
            }
        }
        $job_details['rooms'] = $rooms;

        // 3. Fetch specific likes/preferences (if we had a table for it, for now using services)
        $job_details['preferences'] = $combined_services;

        echo json_encode([
            "success" => true,
            "data" => $job_details
        ]);

    } catch (Exception $e) {
        echo json_encode(["success" => false, "message" => $e->getMessage()]);
    }

    $conn->close();
    ?>
