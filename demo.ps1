# Calls the running app with made-up users and shows what is allowed and refused.
# Use another address with: $env:BASE_URL = 'http://localhost:9090'
$base = if ($env:BASE_URL) { $env:BASE_URL } else { 'http://localhost:8080' }
$run = Get-Random -Minimum 10000 -Maximum 99999
$password = 'made-up-pass-1' # leak-check: allow
$script:failed = 0

function Invoke-Api($Method, $Path, $Token, $Body) {
    $request = @{ Method = $Method; Uri = "$base$Path"; UseBasicParsing = $true; Headers = @{} }
    if ($Token) { $request.Headers.Authorization = "Bearer $Token" }
    if ($Body) { $request.Body = ($Body | ConvertTo-Json); $request.ContentType = 'application/json' }
    try {
        $response = Invoke-WebRequest @request
        $json = if ($response.Content) { $response.Content | ConvertFrom-Json }
        return @{ Status = [int]$response.StatusCode; Json = $json }
    } catch {
        if (-not $_.Exception.Response) { throw }
        return @{ Status = [int]$_.Exception.Response.StatusCode }
    }
}

function Show-Step($Text, $Expected, $Result) {
    $ok = $Result.Status -eq $Expected
    if (-not $ok) { $script:failed++ }
    $mark = if ($ok) { 'OK  ' } else { 'FAIL' }
    Write-Host ("{0} {1}  {2}" -f $mark, $Result.Status, $Text)
}

try { Invoke-Api GET '/api/me' | Out-Null } catch {
    Write-Host "The app is not running at $base. Double-click Start.bat first and wait until it has started."
    exit 1
}

$nimal = @{ username = "nimal_$run"; password = $password }
$kamala = @{ username = "kamala_$run"; password = $password }

Show-Step 'Nobody is logged in, so the account page is refused' 401 (Invoke-Api GET '/api/me')
Show-Step 'Nimal registers' 201 (Invoke-Api POST '/api/auth/register' $null $nimal)
Show-Step 'Kamala registers' 201 (Invoke-Api POST '/api/auth/register' $null $kamala)
Show-Step 'Someone tries to register as an admin' 400 (Invoke-Api POST '/api/auth/register' $null @{ username = "thief_$run"; password = $password; role = 'ADMIN' })

$login = Invoke-Api POST '/api/auth/login' $null $nimal
Show-Step 'Nimal logs in' 200 $login
$nimalToken = $login.Json.token
$kamalaToken = (Invoke-Api POST '/api/auth/login' $null $kamala).Json.token

$note = Invoke-Api POST '/api/notes' $nimalToken @{ text = 'Buy tea' }
Show-Step 'Nimal saves a note' 201 $note
Show-Step 'Nimal reads it' 200 (Invoke-Api GET "/api/notes/$($note.Json.id)" $nimalToken)
Show-Step 'Kamala tries to read it' 404 (Invoke-Api GET "/api/notes/$($note.Json.id)" $kamalaToken)
Show-Step 'Nimal tries to open the admin page' 403 (Invoke-Api GET '/api/admin/users' $nimalToken)
Show-Step 'Nimal logs out' 204 (Invoke-Api POST '/api/auth/logout' $nimalToken)
Show-Step 'The old token no longer works' 401 (Invoke-Api GET '/api/me' $nimalToken)

$wrong = @{ username = "nimal_$run"; password = 'wrong-password-1' } # leak-check: allow
1..5 | ForEach-Object { $last = Invoke-Api POST '/api/auth/login' $null $wrong }
Show-Step 'Five wrong passwords are refused' 401 $last
Show-Step 'The sixth try is blocked for a while' 429 (Invoke-Api POST '/api/auth/login' $null $wrong)

Write-Host ''
if ($script:failed) { Write-Host "$script:failed step(s) did not go as expected."; exit 1 }
Write-Host 'Everything worked as expected. Refused requests are part of the plan.'
