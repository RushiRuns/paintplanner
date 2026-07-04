<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

error_reporting(E_ALL);
ini_set('display_errors', 0);

if (!file_exists('dbcon.php')) {
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

// Accept enquiry_id from either GET or POST
$enquiry_id = $_GET['enquiry_id'] ?? $_POST['enquiry_id'] ?? '';

if (empty($enquiry_id)) {
    echo json_encode([
        "status" => "error",
        "message" => "Missing enquiry_id. Provide it as: check_pdf_status.php?enquiry_id=35"
    ]);
    exit;
}

$clean_id = (int)preg_replace('/[^0-9]/', '', $enquiry_id);

$sql = "SELECT * FROM quotation_pdfs WHERE enquiry_id = ?";
$stmt = $conn->prepare($sql);

if ($stmt) {
    $stmt->bind_param("i", $clean_id);
    $stmt->execute();
    $result = $stmt->get_result();

    if ($row = $result->fetch_assoc()) {
        $pdf_path = $row['pdf_path'];
        $physical_file_exists = file_exists($pdf_path);

        // Build the public HTTP URL from the stored relative path
        $protocol = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ? 'https' : 'http';
        $host     = $_SERVER['HTTP_HOST'];
        // Normalise the path: strip any leading absolute OS path prefix, keep only from "Assets/" onward
        $relative = preg_replace('#^.*?(Assets/)#', '$1', str_replace('\\', '/', $pdf_path));
        $pdf_url  = $protocol . '://' . $host . '/paint_planner/' . $relative;

        echo json_encode([
            "status" => "success",
            "found"  => true,
            "data"   => [
                "id"                   => (int)$row['id'],
                "enquiry_id"           => (int)$row['enquiry_id'],
                "pdf_path"             => $pdf_path,
                "pdf_url"              => $pdf_url,
                "uploaded_at"          => $row['uploaded_at'],
                "physical_file_exists" => $physical_file_exists
            ]
        ]);
    } else {
        echo json_encode([
            "status"  => "success",
            "found"   => false,
            "message" => "No PDF record found for enquiry_id: " . $clean_id
        ]);
    }
    $stmt->close();
} else {
    echo json_encode([
        "status"  => "error",
        "message" => "Database error: " . $conn->error
    ]);
}

$conn->close();
?>
