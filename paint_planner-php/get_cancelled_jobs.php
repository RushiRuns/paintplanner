<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');
require_once('dbcon.php');

// Fetch from the cancelled_jobs table with corrected alias names
$sql = "SELECT original_enquiry_id as id, full_name as customer_name, user_email as customer_phone, 
        bhk_type, carpet_area, painting, home_renovation, location_name as address, 
        latitude, longitude, schedule_date, schedule_time, status 
        FROM cancelled_jobs 
        ORDER BY cancelled_at DESC";

$result = $conn->query($sql);
$bookings = [];

if ($result && $result->num_rows > 0) {
    while($row = $result->fetch_assoc()) {
        $row['id'] = "JOB-" . $row['id'];
        // Provide a fallback title if needed
        $row['title'] = $row['bhk_type'] . " Job";
        // Combine services for the data model
        $row['services'] = $row['painting'] . ($row['home_renovation'] ? ", " . $row['home_renovation'] : "");
        // Combine date and time
        $row['date'] = $row['schedule_date'] . " " . $row['schedule_time'];
        $row['source_table'] = "cancelled_job";
        $bookings[] = $row;
    }
}

echo json_encode(["status" => "success", "bookings" => $bookings]);
?>