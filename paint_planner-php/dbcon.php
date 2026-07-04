<?php
// Database Configuration
$host = "localhost:3306";
$user = "Paint";
$pass = "Rahulecs@123";
$db   = "llqzqipe_PaintPlanner";

// Create connection with fallback for local environment
$conn = @new mysqli($host, $user, $pass, $db);
if ($conn->connect_error) {
    $conn = @new mysqli("localhost", "root", "", "paint_planner");
    if ($conn->connect_error) {
        header('Content-Type: application/json');
        die(json_encode([
            "status" => "error",
            "message" => "Database Connection Failed: " . $conn->connect_error
        ]));
    }
}

// Set charset to utf8
$conn->set_charset("utf8");
?>