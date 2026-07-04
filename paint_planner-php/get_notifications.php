<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');
require_once('dbcon.php');

$email = $_GET['email'] ?? $_POST['email'] ?? '';

if (empty($email)) {
    echo json_encode(["status" => "error", "message" => "Missing email"]);
    exit;
}

$sql = "SELECT q.id, q.enquiry_id, q.pdf_path, q.uploaded_at, e.bhk_type 
        FROM quotation_pdfs q 
        JOIN enquiry e ON q.enquiry_id = e.id 
        WHERE e.customer_email = ? 
        ORDER BY q.uploaded_at DESC";

$stmt = $conn->prepare($sql);
$notifications = array();

if ($stmt) {
    $stmt->bind_param("s", $email);
    $stmt->execute();
    $result = $stmt->get_result();
    
    while ($row = $result->fetch_assoc()) {
        // Build the public URL
        $protocol = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ? 'https' : 'http';
        $host     = $_SERVER['HTTP_HOST'];
        $relative = preg_replace('#^.*?(Assets/)#', '$1', str_replace('\\', '/', $row['pdf_path']));
        $pdf_url  = $protocol . '://' . $host . '/paint_planner/' . $relative;
        
        $notifications[] = [
            "id" => (int)$row['id'],
            "enquiry_id" => (int)$row['enquiry_id'],
            "title" => "Quotation Completed",
            "message" => "Your quotation for " . ($row['bhk_type'] ? $row['bhk_type'] : "Home") . " Painting is ready.",
            "pdf_url" => $pdf_url,
            "uploaded_at" => $row['uploaded_at']
        ];
    }
    $stmt->close();
    echo json_encode(["status" => "success", "data" => $notifications]);
} else {
    echo json_encode(["status" => "error", "message" => "Database error: " . $conn->error]);
}
$conn->close();
?>
