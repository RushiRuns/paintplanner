<?php
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=UTF-8');

// Enable error reporting for debug log
error_reporting(E_ALL);
ini_set('display_errors', 0);

// Helper function to write logs
function log_debug($message) {
    file_put_contents('debug_log.txt', date('[Y-m-d H:i:s] ') . $message . "\n", FILE_APPEND);
}

log_debug("--- NEW UPLOAD ATTEMPT ---");

// Import PHPMailer classes into the global namespace
use PHPMailer\PHPMailer\PHPMailer;
use PHPMailer\PHPMailer\Exception;
use PHPMailer\PHPMailer\SMTP;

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

// ==========================================
// SMTP Configuration Settings
// Change these settings to your real SMTP server details (e.g. Hostinger, GoDaddy, SendGrid, Gmail SMTP)
// ==========================================
define('SMTP_HOST', 'mail.dezinedreams4creations.in'); // SMTP Server Host
define('SMTP_PORT', 465);                              // SMTP Port (465 for SSL)
define('SMTP_USER', 'info@dezinedreams4creations.in'); // SMTP Account Username
define('SMTP_PASS', '3i1,K*gA%$9UBbJZ');              // SMTP Account Password
define('SMTP_FROM_NAME', 'Dezine Dreams Creations');   // Name shown as Sender
define('SMTP_FROM_EMAIL', 'info@dezinedreams4creations.in'); // Email shown as Sender
define('SMTP_SECURE', 'ssl');                          // 'ssl' for port 465
// ==========================================

if (!file_exists('dbcon.php')) {
    log_debug("Error: dbcon.php is missing");
    die(json_encode(["status" => "error", "message" => "dbcon.php missing"]));
}
require_once('dbcon.php');

$enquiry_id = $_POST['enquiry_id'] ?? '';
log_debug("Received Enquiry ID: " . $enquiry_id);

if (empty($enquiry_id)) {
    log_debug("Error: enquiry_id POST parameter is empty. POST data: " . json_encode($_POST));
    echo json_encode(["status" => "error", "message" => "Missing enquiry_id"]);
    exit;
}

if (!isset($_FILES['pdf'])) {
    log_debug("Error: No pdf file received in FILES. FILES data: " . json_encode($_FILES));
    echo json_encode(["status" => "error", "message" => "No PDF file received"]);
    exit;
}

log_debug("Received File: Name=" . $_FILES['pdf']['name'] . ", Size=" . $_FILES['pdf']['size'] . " bytes, TempPath=" . $_FILES['pdf']['tmp_name'] . ", ErrorCode=" . $_FILES['pdf']['error']);

$target_dir = "Assets/Quotations/";
if (!is_dir($target_dir)) {
    if (mkdir($target_dir, 0777, true)) {
        log_debug("Created target directory: " . $target_dir);
    } else {
        log_debug("Error: Failed to create target directory: " . $target_dir);
    }
}

$filename = "quot_" . str_replace('#ENQ-', '', $enquiry_id) . "_" . time() . ".pdf";
$target_file = $target_dir . $filename;
log_debug("Target File Path: " . $target_file);

if (move_uploaded_file($_FILES["pdf"]["tmp_name"], $target_file)) {
    log_debug("File successfully moved to: " . $target_file);

    // 1. Ensure the dedicated table exists (storing the path reference)
    $table_check = "CREATE TABLE IF NOT EXISTS quotation_pdfs (
        id INT AUTO_INCREMENT PRIMARY KEY,
        enquiry_id INT NOT NULL UNIQUE,
        pdf_path VARCHAR(255) NOT NULL,
        uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    )";
    if ($conn->query($table_check)) {
        log_debug("Database table check/creation success");
    } else {
        log_debug("Error: Failed to create database table: " . $conn->error);
        echo json_encode(["status" => "error", "message" => "Database table creation failed: " . $conn->error]);
        $conn->close();
        exit;
    }

    // 2. Fetch the old PDF path to delete the physical file
    $old_path = "";
    $sql_check = "SELECT pdf_path FROM quotation_pdfs WHERE enquiry_id = ?";
    $stmt_check = $conn->prepare($sql_check);
    if ($stmt_check) {
        $clean_id = (int)preg_replace('/[^0-9]/', '', $enquiry_id);
        $stmt_check->bind_param("i", $clean_id);
        $stmt_check->execute();
        $res_check = $stmt_check->get_result();
        if ($row_check = $res_check->fetch_assoc()) {
            $old_path = $row_check['pdf_path'];
        }
        $stmt_check->close();
        log_debug("Fetched old PDF path: " . $old_path);
    } else {
        log_debug("Error: Failed to prepare old PDF query: " . $conn->error);
        echo json_encode(["status" => "error", "message" => "Failed to prepare query for existing PDF: " . $conn->error]);
        $conn->close();
        exit;
    }

    // 3. Delete the older physical PDF file from server disk to save space
    if (!empty($old_path) && file_exists($old_path)) {
        if (unlink($old_path)) {
            log_debug("Deleted old physical file: " . $old_path);
        } else {
            log_debug("Error: Failed to delete old physical file: " . $old_path);
        }
    }

    // 4. Save/update ONLY the new PDF path in the database (Upsert)
    $sql_save = "INSERT INTO quotation_pdfs (enquiry_id, pdf_path) VALUES (?, ?) 
                 ON DUPLICATE KEY UPDATE pdf_path = ?";
    $stmt_save = $conn->prepare($sql_save);
    $db_saved = false;
    $db_error = "";
    if ($stmt_save) {
        $clean_id = (int)preg_replace('/[^0-9]/', '', $enquiry_id);
        $stmt_save->bind_param("iss", $clean_id, $target_file, $target_file);
        if ($stmt_save->execute()) {
            log_debug("Success: Saved new PDF path in database (Affected Rows: " . $stmt_save->affected_rows . ")");
            $db_saved = true;
        } else {
            $db_error = "Execute error: " . $stmt_save->error;
            log_debug("Error: Failed to execute DB save statement: " . $stmt_save->error);
        }
        $stmt_save->close();
    } else {
        $db_error = "Prepare error: " . $conn->error;
        log_debug("Error: Failed to prepare DB save statement: " . $conn->error);
    }

    if (!$db_saved) {
        echo json_encode([
            "status" => "error",
            "message" => "Failed to save PDF information in database: " . $db_error
        ]);
        $conn->close();
        exit;
    }

    // Fetch customer email and name
    $email_sent = false;
    $email_error = "";
    $email_query = "SELECT user_email, full_name FROM enquiry WHERE id = ?";
    $stmt_email = $conn->prepare($email_query);
    if ($stmt_email) {
        $clean_id = (int)preg_replace('/[^0-9]/', '', $enquiry_id);
        $stmt_email->bind_param("i", $clean_id);
        $stmt_email->execute();
        $result = $stmt_email->get_result();
        if ($row = $result->fetch_assoc()) {
            $customer_email = $row['user_email'];
            $customer_name = !empty($row['full_name']) ? $row['full_name'] : "Valued Customer";

            if (!empty($customer_email) && filter_var($customer_email, FILTER_VALIDATE_EMAIL)) {
                $subject = "Paint Planner Quotation - #ENQ-" . $clean_id;
                $message_html = "Hello " . htmlspecialchars($customer_name) . ",<br><br>Please find attached your quotation PDF from Paint Planner (Enquiry ID: #ENQ-" . $clean_id . ").<br><br>Best Regards,<br>Team Paint Planner";

                log_debug("Attempting to email to: " . $customer_email);
                
                // Send email via custom SMTP wrapper
                $email_sent = send_smtp_email(
                    $customer_email, 
                    $customer_name, 
                    $subject, 
                    $message_html, 
                    $target_file, 
                    "Quotation_" . $clean_id . ".pdf",
                    $email_error
                );
            } else {
                $email_error = "Invalid or empty customer email address: " . $customer_email;
            }
        } else {
            $email_error = "Enquiry or customer record not found for ID: " . $clean_id;
        }
        $stmt_email->close();
    }
    
    log_debug("Email result: Sent=" . ($email_sent ? "Yes" : "No") . " | Error=" . $email_error);

    echo json_encode([
        "status" => "success", 
        "message" => "Quotation PDF uploaded successfully",
        "email_sent" => $email_sent,
        "email_error" => $email_error,
        "path" => $target_file
    ]);
} else {
    $upload_err_code = $_FILES['pdf']['error'] ?? UPLOAD_ERR_OK;
    $err_desc = "";
    switch ($upload_err_code) {
        case UPLOAD_ERR_INI_SIZE:
            $err_desc = "The uploaded file exceeds the upload_max_filesize directive in php.ini.";
            break;
        case UPLOAD_ERR_FORM_SIZE:
            $err_desc = "The uploaded file exceeds the MAX_FILE_SIZE directive that was specified in the HTML form.";
            break;
        case UPLOAD_ERR_PARTIAL:
            $err_desc = "The uploaded file was only partially uploaded.";
            break;
        case UPLOAD_ERR_NO_FILE:
            $err_desc = "No file was uploaded.";
            break;
        case UPLOAD_ERR_NO_TMP_DIR:
            $err_desc = "Missing a temporary folder.";
            break;
        case UPLOAD_ERR_CANT_WRITE:
            $err_desc = "Failed to write file to disk.";
            break;
        case UPLOAD_ERR_EXTENSION:
            $err_desc = "A PHP extension stopped the file upload.";
            break;
        default:
            $err_desc = "Unknown upload error.";
            break;
    }
    
    $dir_exists = is_dir($target_dir) ? "Yes" : "No";
    $dir_writable = is_writable($target_dir) ? "Yes" : "No";
    $target_dir_perms = $dir_exists === "Yes" ? substr(sprintf('%o', fileperms($target_dir)), -4) : "N/A";
    
    $msg = "Failed to save PDF on server. Upload error code: " . $upload_err_code . " ($err_desc). Target Dir: " . $target_dir . " (Exists: " . $dir_exists . ", Writable: " . $dir_writable . ", Perms: " . $target_dir_perms . "). Temp path: " . $_FILES['pdf']['tmp_name'] . " | Target Path: " . $target_file;
    log_debug("Error: " . $msg);
    echo json_encode(["status" => "error", "message" => $msg]);
}

$conn->close();
log_debug("--- UPLOAD ATTEMPT FINISHED ---");

/**
 * Custom SMTP mail wrapper using PHPMailer (falls back to mail() if library is missing)
 */
function send_smtp_email($to_email, $to_name, $subject, $message_html, $attachment_path, $attachment_name, &$error_msg) {
    $host = SMTP_HOST;
    $port = SMTP_PORT;
    $user = SMTP_USER;
    $pass = SMTP_PASS;
    $from_email = SMTP_FROM_EMAIL;
    $from_name = SMTP_FROM_NAME;
    $secure = SMTP_SECURE;

    // Use built-in PHP mail() as a fallback if host is still placeholder
    if (empty($host)) {
        return send_fallback_mail($to_email, $to_name, $subject, $message_html, $attachment_path, $attachment_name, $error_msg);
    }

    // Check if PHPMailer classes are successfully loaded
    if (!class_exists('PHPMailer\PHPMailer\PHPMailer')) {
        $error_msg = "PHPMailer classes not found. Using fallback mail() function.";
        return send_fallback_mail($to_email, $to_name, $subject, $message_html, $attachment_path, $attachment_name, $error_msg);
    }

    $mail = new PHPMailer(true);

    try {
        // Server Settings
        $mail->isSMTP();
        $mail->Host       = $host;
        $mail->SMTPAuth   = !empty($user);
        $mail->Username   = $user;
        $mail->Password   = $pass;
        $mail->Port       = $port;

        // Apply encryption mode
        if ($secure == 'tls') {
            $mail->SMTPSecure = 'tls';
        } else if ($secure == 'ssl') {
            $mail->SMTPSecure = 'ssl';
        }

        // Recipients
        $mail->setFrom($from_email, $from_name);
        $mail->addAddress($to_email, $to_name);

        // Attachment
        if (file_exists($attachment_path)) {
            $mail->addAttachment($attachment_path, $attachment_name);
        }

        // HTML Content
        $mail->isHTML(true);
        $mail->Subject = $subject;
        $mail->Body    = $message_html;

        $mail->send();
        return true;
    } catch (\Exception $e) {
        $error_msg = "PHPMailer Error: " . $mail->ErrorInfo . " | Exception: " . $e->getMessage();
        return false;
    }
}

/**
 * Fallback to standard PHP mail() function
 */
function send_fallback_mail($to_email, $to_name, $subject, $message_html, $attachment_path, $attachment_name, &$error_msg) {
    $boundary = md5(uniqid(time()));
    $from_name = SMTP_FROM_NAME;
    $from_email = SMTP_FROM_EMAIL;

    $headers = "From: $from_name <$from_email>\r\n" .
               "MIME-Version: 1.0\r\n" .
               "Content-Type: multipart/mixed; boundary=\"$boundary\"";

    $message = "--$boundary\r\n" .
               "Content-Type: text/html; charset=\"UTF-8\"\r\n" .
               "Content-Transfer-Encoding: 7bit\r\n\r\n" .
               $message_html . "\r\n\r\n";

    if (file_exists($attachment_path)) {
        $file_content = file_get_contents($attachment_path);
        $file_encoded = chunk_split(base64_encode($file_content));
        $message .= "--$boundary\r\n" .
                    "Content-Type: application/pdf; name=\"$attachment_name\"\r\n" .
                    "Content-Disposition: attachment; filename=\"$attachment_name\"\r\n" .
                    "Content-Transfer-Encoding: base64\r\n\r\n" .
                    $file_encoded . "\r\n\r\n";
    }
    $message .= "--$boundary--";

    $sent = mail("$to_name <$to_email>", $subject, $message, $headers);
    if (!$sent) {
        $error_msg .= " | Fallback mail() failed.";
    }
    return $sent;
}
?>
