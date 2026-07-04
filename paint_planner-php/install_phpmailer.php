<?php
header('Content-Type: text/html; charset=UTF-8');

echo "<html><head><title>PHPMailer Automatic Installer</title>";
echo "<style>
    body { font-family: Arial, sans-serif; margin: 40px; background-color: #f4f6f9; color: #333; }
    .card { background: white; padding: 25px; border-radius: 8px; box-shadow: 0 4px 6px rgba(0,0,0,0.1); max-width: 700px; margin: auto; }
    h1 { color: #15a6df; margin-top: 0; }
    pre { background: #1e293b; color: #f8fafc; padding: 15px; border-radius: 6px; overflow-x: auto; font-family: Consolas, monospace; font-size: 13px; }
    .status-ok { color: #16a34a; font-weight: bold; }
    .status-err { color: #dc2626; font-weight: bold; }
    .btn { display: inline-block; background-color: #15a6df; color: white; padding: 10px 20px; text-decoration: none; border-radius: 4px; font-weight: bold; margin-top: 15px; border: none; cursor: pointer; }
    .btn:hover { background-color: #0f86b6; }
</style></head><body><div class='card'>";

echo "<h1>PHPMailer Server Installer</h1>";

$action = $_GET['action'] ?? '';

if ($action === 'install') {
    echo "<h3>Starting Installation...</h3>";
    
    // Create directory
    if (!is_dir('PHPMailer/src')) {
        mkdir('PHPMailer/src', 0777, true);
        echo "Created folder PHPMailer/src<br>";
    }
    
    $zipUrl = "https://github.com/PHPMailer/PHPMailer/archive/refs/tags/v6.9.1.zip";
    $zipFile = "PHPMailer_temp.zip";
    
    echo "Downloading PHPMailer from GitHub... ";
    $ch = curl_init();
    curl_setopt($ch, CURLOPT_URL, $zipUrl);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_FOLLOWLOCATION, true);
    curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);
    $data = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    
    if ($httpCode !== 200 || !$data) {
        // Fallback file_get_contents
        $data = @file_get_contents($zipUrl);
    }
    
    if (!$data) {
        echo "<span class='status-err'>FAILED</span><br>Could not download ZIP. Please upload the PHPMailer folder manually.<br>";
    } else {
        file_put_contents($zipFile, $data);
        echo "<span class='status-ok'>SUCCESS</span> (" . round(strlen($data) / 1024, 1) . " KB)<br>";
        
        if (class_exists('ZipArchive')) {
            echo "Extracting ZIP... ";
            $zip = new ZipArchive;
            if ($zip->open($zipFile) === TRUE) {
                $zip->extractTo('PHPMailer_temp_extract');
                $zip->close();
                echo "<span class='status-ok'>SUCCESS</span><br>";
                
                // Copy files from extracted src to final location
                $srcDir = 'PHPMailer_temp_extract/PHPMailer-6.9.1/src/';
                if (is_dir($srcDir)) {
                    $files = array_diff(scandir($srcDir), array('.', '..'));
                    $copied = 0;
                    foreach ($files as $file) {
                        if (copy($srcDir . $file, 'PHPMailer/src/' . $file)) {
                            $copied++;
                        }
                    }
                    echo "Copied $copied library files to PHPMailer/src/<br>";
                } else {
                    echo "<span class='status-err'>Extract structure mismatch.</span> Expected: $srcDir<br>";
                }
                
                // Cleanup temp directories & files
                @array_map('unlink', glob("PHPMailer_temp_extract/PHPMailer-6.9.1/src/*"));
                @rmdir("PHPMailer_temp_extract/PHPMailer-6.9.1/src");
                @array_map('unlink', glob("PHPMailer_temp_extract/PHPMailer-6.9.1/*"));
                @rmdir("PHPMailer_temp_extract/PHPMailer-6.9.1");
                @rmdir("PHPMailer_temp_extract");
                @unlink($zipFile);
                echo "Cleaned up temporary files.<br>";
            } else {
                echo "<span class='status-err'>FAILED to open ZIP</span><br>";
            }
        } else {
            echo "<span class='status-err'>ZipArchive extension is not enabled on this PHP server.</span> Please manually unzip and upload the PHPMailer folder.<br>";
        }
    }
    
    echo "<br><a href='install_phpmailer.php' class='btn'>Back to Status Check</a>";
} else {
    echo "<h3>System Status:</h3>";
    
    // Check if PHPMailer src files exist
    $filesToCheck = [
        'PHPMailer/src/Exception.php',
        'PHPMailer/src/PHPMailer.php',
        'PHPMailer/src/SMTP.php'
    ];
    
    $missing = 0;
    foreach ($filesToCheck as $f) {
        if (file_exists($f)) {
            echo "✔ File exists: $f (<span class='status-ok'>OK</span>)<br>";
        } else {
            echo "✘ File missing: $f (<span class='status-err'>MISSING</span>)<br>";
            $missing++;
        }
    }
    
    // Test including the classes
    if ($missing === 0) {
        require_once 'PHPMailer/src/Exception.php';
        require_once 'PHPMailer/src/PHPMailer.php';
        require_once 'PHPMailer/src/SMTP.php';
        
        if (class_exists('PHPMailer\PHPMailer\PHPMailer')) {
            echo "<br>✔ PHPMailer Class: <span class='status-ok'>LOADED SUCCESSFULLY</span><br>";
            
            // Try instantiating
            try {
                $m = new PHPMailer\PHPMailer\PHPMailer(true);
                echo "✔ Class instantiation: <span class='status-ok'>SUCCESSFUL</span><br>";
            } catch (Exception $e) {
                echo "✘ Class instantiation: <span class='status-err'>FAILED - " . $e->getMessage() . "</span><br>";
            }
        } else {
            echo "<br>✘ PHPMailer Class: <span class='status-err'>COULD NOT BE LOADED</span><br>";
        }
    } else {
        echo "<p>PHPMailer is not fully installed yet. You can click the button below to download and install it automatically.</p>";
        echo "<a href='?action=install' class='btn'>Download & Install PHPMailer</a>";
    }
}

echo "</div></body></html>";
?>
