<?php
header('Content-Type: text/html; charset=UTF-8');

echo "<html><head><title>PHP Mail Configuration Details</title></head><body>";
echo "<h1>PHP Mail Configuration Details</h1>";
echo "<ul>";
echo "<li><strong>SMTP Host (ini):</strong> " . ini_get('SMTP') . "</li>";
echo "<li><strong>SMTP Port (ini):</strong> " . ini_get('smtp_port') . "</li>";
echo "<li><strong>Sendmail From (ini):</strong> " . ini_get('sendmail_from') . "</li>";
echo "<li><strong>Sendmail Path (ini):</strong> " . ini_get('sendmail_path') . "</li>";
echo "</ul>";

echo "<h3>Testing PHP mail() to rohansk1144@gmail.com</h3>";
$to = "rohansk1144@gmail.com";
$subject = "PHP mail() test";
$message = "This is a test of standard PHP mail() function from tsm.ecssofttech.com";
$headers = "From: webmaster@ecssofttech.com\r\nReply-To: webmaster@ecssofttech.com";

if (mail($to, $subject, $message, $headers)) {
    echo "<p style='color:green;'>SUCCESS: mail() function returned true!</p>";
} else {
    echo "<p style='color:red;'>FAILED: mail() function returned false.</p>";
}
echo "</body></html>";
?>
