# LifeLink

LifeLink connects community donors with blood requests and provides a protected hospital portal for inventory management.

## Hospital portal

Configure hospital accounts before starting the application. The JSON environment variable maps each hospital's login name to a unique password. Login names are normalized to lowercase and identify each hospital's separate inventory row. Passwords must be unique and at least 16 characters; use randomly generated secrets, not a password derived from the hospital name. Accounts are held in memory and passwords are hashed with BCrypt.

PowerShell:

```powershell
$accounts = [ordered]@{}
@('victoria', 'city-hospital', 'st-johns', 'manipal', 'kims') | ForEach-Object {
    $accounts[$_] = [System.Net.NetworkCredential]::new('', (Read-Host "Password for $_ (16+ characters)" -AsSecureString)).Password
}
$env:HOSPITAL_ACCOUNTS_JSON = ConvertTo-Json -InputObject $accounts -Compress
$env:SERVER_ADDRESS = '127.0.0.1'
.\mvnw.cmd spring-boot:run
```

This configures Victoria, City Hospital, St Johns, Manipal, and KIMS. Add any other hospital usernames to the array. Use a different random password of at least 16 characters for every hospital; account changes require an application restart.

Open `/hospital-login.html` to sign in. The protected portal stores one `hospital_inventory` row per hospital with counts for all eight blood groups and a total blood-bag count. Separate inventory activity entries record donations and patient issues. Manually recorded donations and confirmed donor submissions increase available bags; bags received by patients reduce them. Staff cannot issue more bags than that hospital has in stock.

The public donor registration form gets its hospital choices from the configured hospital usernames. A submission for a listed hospital appears in that hospital's pending donations; the donor appears in community search and one bag is added to stock only after a staff member confirms collection. Choosing “Other (not listed)” stores an unassigned pending submission with the typed name; it does not add the name to the hospital list or community donor search, and no hospital portal can confirm it. The public donor registry and community request endpoints remain available without signing in.

## Local trial demo

For local trials only, the `local-demo` profile uses an in-memory H2 database and binds the web server to `127.0.0.1`. Demo inventory is discarded when the application stops. Do not use this profile for real hospital stock.

```powershell
$env:HOSPITAL_DEMO_USERNAMES = "victoria,city-hospital,st-johns,manipal,kims"
.\mvnw.cmd '-Dspring-boot.run.profiles=local-demo' -q spring-boot:run
```

In this isolated profile, each username's password is that lowercase username followed by `@123` (for example, `victoria` / `victoria@123`). Production startup continues to require `HOSPITAL_ACCOUNTS_JSON` with unique strong passwords.
