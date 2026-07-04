<?php
header('Content-Type: application/json');
require_once 'dbcon.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $userEmail = $_POST['user_id'] ?? '';

    if (empty($userEmail)) {
        echo json_encode(["status" => "error", "message" => "User identifier missing"]);
        exit;
    }

    try {
        // Join with users table to get the full name
        $sql = "SELECT b.*, u.full_name
                FROM bookings b
                LEFT JOIN users u ON b.user_email = u.email
                WHERE b.user_email = ?
                ORDER BY b.booking_id DESC";

        $stmt = $conn->prepare($sql);
        $stmt->execute([$userEmail]);
        $rows = $stmt->fetchAll();

        $bookings = [];
        foreach ($rows as $row) {
            $id = $row['booking_id'] ?? '#BK-000';

            // Name for the first line
            $name = $row['full_name'] ?? $row['user_email'];

            // Services for the second line
            $services = $row['selected_services'] ?? 'General Painting';
            if (empty($services)) $services = "General Painting";

            $bookings[] = [
                "id" => "#BK-" . $id,
                "title" => $name, // Username
                "services" => $services, // Services list
                "status" => $row['status'] ?? 'Scheduled',
                "date" => ($row['schedule_date'] ?? '') . " " . ($row['schedule_time'] ?? ''),
                "price" => $row['price'] ?? 'TBD',
                "address" => ($row['flat_no'] ?? '') . ", " . ($row['landmark'] ?? '') . ", " . ($row['location_name'] ?? '')
            ];
        }

        echo json_encode([
            "status" => "success",
            "bookings" => $bookings
        ]);

    } catch (PDOException $e) {
        echo json_encode([
            "status" => "error",
            "message" => "Database error: " . $e->getMessage(),
            "bookings" => []
        ]);
    }
}
?>