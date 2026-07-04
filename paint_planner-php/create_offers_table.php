<?php
require_once('dbcon.php');

$sql = "CREATE TABLE IF NOT EXISTS `offers` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `discount` VARCHAR(100) NOT NULL DEFAULT '20% OFF',
    `subtitle` VARCHAR(255) NOT NULL DEFAULT 'on your first booking',
    `code` VARCHAR(50) NOT NULL DEFAULT 'MAKEIT20',
    `is_active` TINYINT(1) NOT NULL DEFAULT 1
)";

if ($conn->query($sql)) {
    echo "Table 'offers' checked/created successfully.\n";
    
    // Seed default offer if empty
    $check = $conn->query("SELECT COUNT(*) as count FROM `offers`");
    $row = $check->fetch_assoc();
    if ($row['count'] == 0) {
        $conn->query("INSERT INTO `offers` (`discount`, `subtitle`, `code`, `is_active`) VALUES 
            ('20% OFF', 'on your first booking', 'MAKEIT20', 1),
            ('30% OFF', 'on kitchen renovations', 'RENOVATE30', 1),
            ('15% OFF', 'on exterior coatings', 'EXTERIOR15', 1)
        ");
        echo "Default offer records seeded.\n";
    }
} else {
    echo "Error creating table: " . $conn->error . "\n";
}

$conn->close();
?>
