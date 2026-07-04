<?php
require_once('dbcon.php');

$tables = ['enquiry', 'ongoing_jobs', 'completed_jobs'];

foreach ($tables as $table) {
    $sql = "ALTER TABLE $table ADD COLUMN is_favourite TINYINT(1) DEFAULT 0";
    if ($conn->query($sql) === TRUE) {
        echo "Column is_favourite added to $table successfully.<br>";
    } else {
        echo "Error adding column to $table: " . $conn->error . "<br>";
    }
}

$conn->close();
?>
