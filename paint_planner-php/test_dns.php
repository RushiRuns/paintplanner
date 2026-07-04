<?php
header('Content-Type: text/html; charset=UTF-8');

echo "<html><head><title>DNS & Connection Diagnostic Tool</title>";
echo "<style>
    body { font-family: Arial, sans-serif; margin: 40px; background-color: #f4f6f9; color: #333; }
    .card { background: white; padding: 25px; border-radius: 8px; box-shadow: 0 4px 6px rgba(0,0,0,0.1); max-width: 700px; margin: auto; }
    h1 { color: #15a6df; margin-top: 0; }
    pre { background: #1e293b; color: #f8fafc; padding: 15px; border-radius: 6px; overflow-x: auto; font-family: Consolas, monospace; font-size: 13px; }
    .status-ok { color: #16a34a; font-weight: bold; }
    .status-err { color: #dc2626; font-weight: bold; }
</style></head><body><div class='card'>";

echo "<h1>Server DNS & Network Diagnostics</h1>";

$hosts = [
    'google.com',
    'mail.dezinedreams4creations.in',
    'dezinedreams4creations.in'
];

echo "<h3>1. Resolving Hostnames (DNS Check)</h3>";
foreach ($hosts as $host) {
    echo "Resolving <strong>$host</strong>: ";
    $ip = gethostbyname($host);
    if ($ip !== $host) {
        echo "<span class='status-ok'>RESOLVED to $ip</span><br>";
    } else {
        echo "<span class='status-err'>FAILED to resolve (getaddrinfo failed)</span><br>";
    }
}

echo "<h3>2. Port Connection Tests (Socket Check)</h3>";
$ports = [
    ['host' => 'mail.dezinedreams4creations.in', 'port' => 465],
    ['host' => 'mail.dezinedreams4creations.in', 'port' => 587],
    ['host' => 'dezinedreams4creations.in', 'port' => 465],
    ['host' => '127.0.0.1', 'port' => 25],
    ['host' => '127.0.0.1', 'port' => 587],
    ['host' => '127.0.0.1', 'port' => 465],
    ['host' => 'localhost', 'port' => 25],
    ['host' => 'localhost', 'port' => 587],
    ['host' => 'localhost', 'port' => 465],
    ['host' => 'tsm.ecssofttech.com', 'port' => 25],
    ['host' => 'tsm.ecssofttech.com', 'port' => 587],
    ['host' => 'tsm.ecssofttech.com', 'port' => 465],
    ['host' => 'google.com', 'port' => 80]
];

foreach ($ports as $p) {
    echo "Connecting to <strong>{$p['host']}:{$p['port']}</strong>: ";
    $fp = @fsockopen($p['host'], $p['port'], $errno, $errstr, 5);
    if ($fp) {
        echo "<span class='status-ok'>SUCCESS</span><br>";
        fclose($fp);
    } else {
        echo "<span class='status-err'>FAILED (Error #$errno: $errstr)</span><br>";
    }
}

echo "</div></body></html>";
?>
