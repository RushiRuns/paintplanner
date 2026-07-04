<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

use PHPMailer\PHPMailer\PHPMailer;
use PHPMailer\PHPMailer\Exception;

// Include PHPMailer files dynamically depending on installation structure
if (file_exists('PHPMailer/src/Exception.php')) {
    require 'PHPMailer/src/Exception.php';
    require 'PHPMailer/src/PHPMailer.php';
    require 'PHPMailer/src/SMTP.php';
} else if (file_exists('PHPMailer/Exception.php')) {
    require 'PHPMailer/Exception.php';
    require 'PHPMailer/PHPMailer.php';
    require 'PHPMailer/SMTP.php';
} else if (file_exists('vendor/autoload.php')) {
    require 'vendor/autoload.php';
}

$email   = $_POST['email']   ?? '';
$pdfUrl  = $_POST['pdf_url'] ?? '';
$name    = $_POST['name']    ?? 'Valued Customer';
$enqId   = $_POST['enquiry_id'] ?? '';

if (empty($email) || empty($pdfUrl)) {
    echo json_encode(["status" => "error", "message" => "Missing email or pdf_url"]);
    exit;
}

if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    echo json_encode(["status" => "error", "message" => "Invalid email address: $email"]);
    exit;
}

// Check if PHPMailer classes are successfully loaded
if (!class_exists('PHPMailer\PHPMailer\PHPMailer')) {
    echo json_encode(["status" => "error", "message" => "PHPMailer library not found on server"]);
    exit;
}

$mail = new PHPMailer(true);

try {
    // Server Settings
    $mail->isSMTP();
    $mail->Host       = 'mail.dezinedreams4creations.in';
    $mail->SMTPAuth   = true;
    $mail->Username   = 'info@dezinedreams4creations.in';
    $mail->Password   = '3i1,K*gA%$9UBbJZ';
    $mail->SMTPSecure = 'ssl'; // Using direct 'ssl' string for backward compatibility with PHPMailer v5 & v6
    $mail->Port       = 465;

    // Sender & Recipient
    $mail->setFrom('info@dezinedreams4creations.in', 'Dezine Dreams Creations');
    $mail->addAddress($email, $name);

    // Download PDF from URL and attach it
    $pdfContent = @file_get_contents($pdfUrl);
    if ($pdfContent === false) {
        throw new \Exception("Could not download PDF from URL: " . $pdfUrl);
    }

    // Save in the current directory (guaranteed writable and avoids tmp directory restriction issues)
    $tempPdf = "quotation_" . time() . "_" . uniqid() . ".pdf";
    file_put_contents($tempPdf, $pdfContent);

    $attachName = !empty($enqId) ? "Quotation_" . preg_replace('/[^0-9]/', '', $enqId) . ".pdf" : "Quotation.pdf";
    $mail->addAttachment($tempPdf, $attachName);

    // Email Content
    $mail->isHTML(true);
    $mail->Subject = 'Your Paint Planner Quotation' . (!empty($enqId) ? ' - ' . $enqId : '');
    $mail->Body    = "
        <div style='font-family: Arial, sans-serif; max-width: 600px; margin: auto;'>
            <h2 style='color: #e07b39;'>Dezine Dreams Creations</h2>
            <p>Dear <strong>" . htmlspecialchars($name) . "</strong>,</p>
            <p>Thank you for choosing us! Please find attached your personalized painting quotation" .
            (!empty($enqId) ? " (Enquiry ID: <strong>$enqId</strong>)" : "") . ".</p>
            <p>If you have any questions, feel free to reach out to us at
               <a href='mailto:info@dezinedreams4creations.in'>info@dezinedreams4creations.in</a>.</p>
            <br>
            <p>Best Regards,<br><strong>Team Dezine Dreams Creations</strong></p>
        </div>
    ";
    $mail->AltBody = "Dear $name, please find attached your Paint Planner quotation" .
                     (!empty($enqId) ? " ($enqId)" : "") . ". For queries, contact info@dezinedreams4creations.in.";

    $mail->send();

    // Cleanup temp file
    if (file_exists($tempPdf)) {
        unlink($tempPdf);
    }

    echo json_encode(["status" => "success", "message" => "Quotation email sent successfully to $email"]);

} catch (\Exception $e) {
    if (isset($tempPdf) && file_exists($tempPdf)) {
        unlink($tempPdf);
    }
    echo json_encode(["status" => "error", "message" => $mail->ErrorInfo ?: $e->getMessage()]);
}
?>
