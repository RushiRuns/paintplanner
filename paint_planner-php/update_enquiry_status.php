<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$enquiry_id = $_POST['enquiry_id'] ?? '';
$status = $_POST['status'] ?? '';

if (empty($enquiry_id) || empty($status)) {
    die(json_encode(["status" => "error", "message" => "Missing data"]));
}

$id = str_replace('#ENQ-', '', $enquiry_id);

try {
    // 1. Handle Cancellation (Archive based on current location)
    if (strtolower($status) === 'cancelled' || strtolower($status) === 'rejected') {
        // Check if it's in ongoing_jobs (a Job)
        $check_job = $conn->query("SELECT id FROM ongoing_jobs WHERE original_enquiry_id = $id");
        if ($check_job && $check_job->num_rows > 0) {
            $sql = "INSERT INTO cancelled_jobs (original_enquiry_id, full_name, user_email, bhk_type, carpet_area, painting, home_renovation, location_name, latitude, longitude, flat_no, landmark, address_type, schedule_date, schedule_time, status, assigned_to)
                    SELECT original_enquiry_id, full_name, user_email, bhk_type, carpet_area, painting, home_renovation, location_name, latitude, longitude, flat_no, landmark, address_type, schedule_date, schedule_time, '$status', assigned_to
                    FROM ongoing_jobs WHERE original_enquiry_id = $id";
            if ($conn->query($sql)) {
                $conn->query("DELETE FROM ongoing_jobs WHERE original_enquiry_id = $id");
                echo json_encode(["status" => "success", "message" => "Job cancelled and archived."]);
                exit;
            }
        } else {
            // It's a Lead (in enquiry table)
            $sql = "INSERT INTO cancelled_leads (original_enquiry_id, full_name, user_email, bhk_type, carpet_area, painting, home_renovation, location_name, latitude, longitude, flat_no, landmark, address_type, schedule_date, schedule_time, status, assigned_to)
                    SELECT id, full_name, user_email, bhk_type, carpet_area, painting, home_renovation, location_name, latitude, longitude, flat_no, landmark, address_type, schedule_date, schedule_time, '$status', assigned_to
                    FROM enquiry WHERE id = $id";
            if ($conn->query($sql)) {
                $conn->query("DELETE FROM enquiry WHERE id = $id");
                echo json_encode(["status" => "success", "message" => "Lead cancelled and archived."]);
                exit;
            }
        }
    }

    // 2. Handle Inspection Completion (Move to ongoing_jobs)
    if (strtolower($status) === 'inspected' || strtolower($status) === 'done' || strtolower($status) === 'inspection completed' || strtolower($status) === 'inspection_completed') {
        $sql = "INSERT INTO ongoing_jobs (original_enquiry_id, full_name, user_email, bhk_type, carpet_area, painting, home_renovation, location_name, latitude, longitude, flat_no, landmark, address_type, schedule_date, schedule_time, status, assigned_to)
                SELECT id, full_name, user_email, bhk_type, carpet_area, painting, home_renovation, location_name, latitude, longitude, flat_no, landmark, address_type, schedule_date, schedule_time, 'Pending', assigned_to
                FROM enquiry WHERE id = $id";
        if ($conn->query($sql)) {
            $conn->query("DELETE FROM enquiry WHERE id = $id");
            echo json_encode(["status" => "success", "message" => "Inspection finished. Moved to My Jobs."]);
            exit;
        }
    }

    // 3. Standard update for other statuses (Ongoing, Completed, etc.)
    $conn->query("UPDATE enquiry SET status = '$status' WHERE id = $id");
    $conn->query("UPDATE ongoing_jobs SET status = '$status' WHERE original_enquiry_id = $id");

    echo json_encode(["status" => "success", "message" => "Updated status to $status"]);

} catch (Exception $e) {
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>