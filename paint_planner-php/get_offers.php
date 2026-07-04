<?php
header('Content-Type: application/json');
require_once('dbcon.php');

$sql = "SELECT id, discount, subtitle, code FROM offers WHERE is_active = 1";
$result = $conn->query($sql);

$offers = array();
if ($result && $result->num_rows > 0) {
    while($row = $result->fetch_assoc()) {
        $offers[] = $row;
    }
}

echo json_encode($offers);
$conn->close();
?>
