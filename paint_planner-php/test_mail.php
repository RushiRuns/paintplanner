<?php
header('Content-Type: text/html; charset=UTF-8');

use PHPMailer\PHPMailer\PHPMailer;
use PHPMailer\PHPMailer\Exception;

echo "<html><head><title>PHPMailer SMTP Tester</title>";
echo "<style>
    body { font-family: Arial, sans-serif; margin: 40px; background-color: #f4f6f9; color: #333; }
    .card { background: white; padding: 25px; border-radius: 8px; box-shadow: 0 4px 6px rgba(0,0,0,0.1); max-width: 700px; margin: auto; }
    h1 { color: #15a6df; margin-top: 0; }
    pre { background: #1e293b; color: #f8fafc; padding: 15px; border-radius: 6px; overflow-x: auto; font-family: Consolas, monospace; font-size: 13px; }
    .status-ok { color: #16a34a; font-weight: bold; }
    .status-err { color: #dc2626; font-weight: bold; }
    .btn { display: inline-block; background-color: #15a6df; color: white; padding: 10px 20px; text-decoration: none; border-radius: 4px; font-weight: bold; margin-top: 15px; border: none; cursor: pointer; }
    .btn:hover { background-color: #0f86b6; }
    input[type='email'] { padding: 10px; width: 70%; border: 1px solid #ccc; border-radius: 4px; margin-right: 10px; }
</style></head><body><div class='card'>";

echo "<h1>PHPMailer SMTP Connection Tester</h1>";

// Include files
if (file_exists('PHPMailer/src/Exception.php')) {
    require 'PHPMailer/src/Exception.php';
    require 'PHPMailer/src/PHPMailer.php';
    require 'PHPMailer/src/SMTP.php';
} else {
    echo "<span class='status-err'>Error: PHPMailer files not found! Please run the installer script first.</span>";
    echo "</div></body></html>";
    exit;
}

$to_email = $_POST['email'] ?? '';

if (!empty($to_email)) {
    echo "<h3>Sending Test Email...</h3>";
    echo "<pre>";
    
    $mail = new PHPMailer(true);
    
    try {
        // Enable detailed debug output
        $mail->SMTPDebug = 3; 
        $mail->Debugoutput = function($str, $level) {
            echo htmlspecialchars($str) . "\n";
            flush();
            ob_flush();
        };
        
        // SMTP Server Settings
        $mail->isSMTP();
        $mail->Host       = 'localhost';
        $mail->SMTPAuth   = true; // Authenticate as local user to allow non-local sending
        $mail->Username   = 'info@dezinedreams4creations.in';
        $mail->Password   = '3i1,K*gA%$9UBbJZ';
        $mail->Port       = 25;
        $mail->Timeout    = 15; // 15 seconds timeout
        
        // Recipients
        $mail->setFrom('info@dezinedreams4creations.in', 'Dezine Dreams Creations - Test');
        $mail->addAddress($to_email);
        
        // Content
        $mail->isHTML(true);
        $mail->Subject = 'SMTP Configuration Connection Test';
        $mail->Body    = '<h3>SMTP Test Succeeded!</h3><p>If you received this email, the PHPMailer credentials and connection settings are working perfectly on the server.</p><p>Timestamp: ' . date('Y-m-d H:i:s') . '</p>';
        
        $mail->send();
        echo "</pre>";
        echo "<h4 class='status-ok'>✔ Email sent successfully! Check your inbox/spam folder.</h4>";
    } catch (Exception $e) {
        echo "</pre>";
        echo "<h4 class='status-err'>✘ Send failed: " . htmlspecialchars($mail->ErrorInfo) . "</h4>";
    }
    
    echo "<br><a href='test_mail.php' class='btn'>Try Again</a>";
} else {
    echo "<p>Use this utility to test the current SMTP configuration on the server. Enter your email below to send a test message:</p>";
    echo "<form method='POST' action=''>
        <input type='email' name='email' placeholder='Enter recipient email' required>
        <button type='submit' class='btn'>Send Test Email</button>
    </form>";
}

echo "</div></body></html>";
?>
