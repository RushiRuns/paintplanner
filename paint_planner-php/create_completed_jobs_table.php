<?php
require_once('dbcon.php');

$sql = "CREATE TABLE IF NOT EXISTS completed_jobs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    original_enquiry_id INT,
    full_name VARCHAR(255),
    user_email VARCHAR(255),
    bhk_type VARCHAR(50),
    carpet_area VARCHAR(50),
    painting TEXT,
    home_renovation TEXT,
    location_name VARCHAR(255),
    latitude VARCHAR(50),
    longitude VARCHAR(50),
    flat_no VARCHAR(50),
    landmark VARCHAR(100),
    address_type VARCHAR(50),
    schedule_date VARCHAR(50),
    schedule_time VARCHAR(50),
    status VARCHAR(50) DEFAULT 'Completed',
    is_favourite TINYINT(1) DEFAULT 0,
    completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
)";

if ($conn->query($sql) === TRUE) {
    echo "Table completed_jobs created successfully";
} else {
    echo "Error creating table: " . $conn->error;
}

$conn->close();
?>
