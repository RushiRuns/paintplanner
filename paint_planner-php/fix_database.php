<?php
header('Content-Type: text/plain');
require_once('dbcon.php');

$tables = ['enquiry', 'ongoing_jobs', 'completed_jobs', 'cancelled_leads', 'users', 'partners'];

foreach ($tables as $table) {
    echo "Processing table: $table...\n";

    // Check if table exists
    $table_check = $conn->query("SHOW TABLES LIKE '$table'");
    if ($table_check->num_rows == 0) {
        echo "Table $table DOES NOT exist. Skipping.\n";
        echo "--------------------------\n";
        continue;
    }

    // Check if is_favourite and assigned_to columns exist for lead/job tables
    if (in_array($table, ['enquiry', 'ongoing_jobs', 'completed_jobs', 'cancelled_leads'])) {
        // is_favourite
        $check = $conn->query("SHOW COLUMNS FROM `$table` LIKE 'is_favourite'");
        if ($check && $check->num_rows == 0) {
            $conn->query("ALTER TABLE `$table` ADD COLUMN is_favourite TINYINT(1) DEFAULT 0");
        }

        // assigned_to (Partner ID)
        $check = $conn->query("SHOW COLUMNS FROM `$table` LIKE 'assigned_to'");
        if ($check && $check->num_rows == 0) {
            echo "Adding assigned_to column to $table...\n";
            $sql = "ALTER TABLE `$table` ADD COLUMN assigned_to VARCHAR(50) DEFAULT NULL";
            if ($conn->query($sql)) {
                echo "Successfully added column assigned_to to $table.\n";
            }
        }
    }

    // Check if services and status columns exist in partners
    if ($table === 'partners') {
        $cols = [
            'painting_services' => 'TEXT',
            'renovation_services' => 'TEXT',
            'approval_status' => "VARCHAR(50) DEFAULT 'Pending'"
        ];
        foreach ($cols as $col => $type) {
            $check = $conn->query("SHOW COLUMNS FROM `partners` LIKE '$col'");
            if ($check && $check->num_rows == 0) {
                echo "Adding $col column to partners...\n";
                if ($conn->query("ALTER TABLE `partners` ADD COLUMN $col $type")) {
                    echo "Successfully added $col to partners.\n";
                }
            }
        }
    }

    // Check if address column exists in users
    if ($table === 'users') {
        $check = $conn->query("SHOW COLUMNS FROM `users` LIKE 'address'");
        if ($check && $check->num_rows == 0) {
            echo "Adding address column to users...\n";
            $sql = "ALTER TABLE `users` ADD COLUMN address TEXT";
            if ($conn->query($sql)) {
                echo "Successfully added address column to users.\n";
            } else {
                echo "Error adding address column to users: " . $conn->error . "\n";
            }
        } else {
            echo "Address column already exists in users.\n";
        }
    }

    echo "--------------------------\n";
}

$conn->close();
echo "Database fix completed.";
?>
