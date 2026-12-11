$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$outputPath = Join-Path (Split-Path $PSScriptRoot -Parent) 'mockups'
New-Item -ItemType Directory -Path $outputPath -Force | Out-Null

$terra = '#D16D34'
$cream = '#F3E1CB'
$brown = '#613B26'
$surface = '#E7D3BB'

function Rect($x, $y, $w, $h, $color, $radius = 0) {
    $brush = New-Object System.Drawing.SolidBrush([System.Drawing.ColorTranslator]::FromHtml($color))
    if ($radius -gt 0) {
        $path = New-Object System.Drawing.Drawing2D.GraphicsPath
        $diameter = $radius * 2
        $path.AddArc($x, $y, $diameter, $diameter, 180, 90)
        $path.AddArc(($x + $w - $diameter), $y, $diameter, $diameter, 270, 90)
        $path.AddArc(($x + $w - $diameter), ($y + $h - $diameter), $diameter, $diameter, 0, 90)
        $path.AddArc($x, ($y + $h - $diameter), $diameter, $diameter, 90, 90)
        $path.CloseFigure()
        $script:G.FillPath($brush, $path)
        $path.Dispose()
    } else { $script:G.FillRectangle($brush, [single]$x, [single]$y, [single]$w, [single]$h) }
    $brush.Dispose()
}

function T($x, $y, $text, $size = 16, $color = '#613B26', $width = 320, $height = 64, $bold = $false, $center = $false) {
    $style = [System.Drawing.FontStyle]::Regular
    if ($bold) { $style = [System.Drawing.FontStyle]::Bold }
    $font = New-Object System.Drawing.Font('Segoe UI', [single]$size, $style, [System.Drawing.GraphicsUnit]::Pixel)
    $brush = New-Object System.Drawing.SolidBrush([System.Drawing.ColorTranslator]::FromHtml($color))
    $format = New-Object System.Drawing.StringFormat
    if ($center) { $format.Alignment = [System.Drawing.StringAlignment]::Center }
    $bounds = New-Object System.Drawing.RectangleF([single]$x, [single]$y, [single]$width, [single]$height)
    $script:G.DrawString([string]$text, $font, $brush, $bounds, $format)
    $font.Dispose(); $brush.Dispose(); $format.Dispose()
}

function Phone {
    $script:Canvas = New-Object System.Drawing.Bitmap(380, 740)
    $script:G = [System.Drawing.Graphics]::FromImage($script:Canvas)
    $script:G.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $script:G.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $script:G.Clear([System.Drawing.Color]::White)
    Rect 0 0 380 740 '#30251F' 30
    Rect 10 10 360 720 $cream 24
    T 28 21 '9:41' 12 $brown 70 20 $true
    Rect 145 19 90 9 '#30251F' 4
    T 287 21 'LTE  100%' 11 $brown 70 20
    Rect 146 713 88 5 $brown 2
}

function Save($name) {
    $script:Canvas.Save((Join-Path $outputPath $name), [System.Drawing.Imaging.ImageFormat]::Png)
    $script:G.Dispose(); $script:Canvas.Dispose()
}

function Header($title, $action = '') {
    Rect 10 53 360 68 $terra
    T 27 76 $title 19 '#FFFFFF' 230 40 $true
    if ($action) { T 269 79 $action 13 '#FFFFFF' 86 30 }
}

function Field($y, $label, $value = '', $x = 34, $width = 312) {
    Rect $x $y $width 58 '#D4B89C' 11
    Rect ($x + 1) ($y + 1) ($width - 2) 56 $surface 10
    T ($x + 12) ($y + 6) $label 11 $brown ($width - 24) 18
    T ($x + 12) ($y + 25) $value 16 $brown ($width - 24) 27
}

function Button($y, $label, $secondary = $false, $x = 34, $width = 312) {
    $color = $terra
    if ($secondary) { $color = $brown }
    Rect $x $y $width 49 $color 14
    T $x ($y + 13) $label 16 '#FFFFFF' $width 28 $true $true
}

function AddButton { Rect 298 633 54 54 $terra 18; T 298 637 '+' 34 '#FFFFFF' 54 45 $false $true }

function PetCard($y, $name, $species, $breed, $age, $weight) {
    Rect 28 $y 324 127 $surface 15
    T 44 ($y + 14) $name 21 $brown 165 36 $true
    T 221 ($y + 20) 'Editar  Eliminar' 12 $brown 120 26
    T 44 ($y + 57) ('Especie: ' + $species + ' - ' + $breed) 14 $brown 288 30
    T 44 ($y + 88) ('Edad: ' + $age + ' años | Peso: ' + $weight + ' kg') 13 $brown 288 27
}

function Badge($y, $label = 'Esperando') {
    $color = '#F57C00'
    if ($label -eq 'En Atención') { $color = '#039BE5' }
    Rect 45 $y 112 30 $color 12
    T 45 ($y + 6) $label 12 '#FFFFFF' 112 23 $true $true
}

Phone
Rect 141 111 98 98 $brown 49
T 141 125 '● ●' 24 $cream 98 34 $true $true
T 141 164 'KAHÚ' 18 $cream 98 28 $true $true
T 28 226 'KAHÚ' 31 $terra 324 48 $true $true
T 28 275 'Centro Veterinario y Clínica' 16 $brown 324 35 $false $true
Field 334 'Correo Electrónico' 'correo@ejemplo.test'
Field 411 'Contraseña' '••••••••••'
Button 499 'Iniciar Sesión'
T 33 574 '¿No tienes cuenta? Regístrate aquí' 14 $terra 314 40 $false $true
Save 'm01_login.png'

Phone
T 30 126 'Registro KAHÚ' 29 $terra 320 50 $true $true
Field 205 'Nombre Completo' 'Nombre del dueño'
Field 281 'Correo Electrónico' 'correo@ejemplo.test'
Field 357 'Contraseña' '••••••••••'
T 34 439 'Cuenta de dueño' 16 $brown 300 30
T 34 471 'Contraseña de 8 a 128 caracteres' 13 $brown 300 30
Button 526 'Registrarse'
T 28 596 '¿Ya tienes cuenta? Inicia sesión' 14 $terra 324 40 $false $true
Save 'm02_registro.png'

Phone
Header 'Mis Mascotas' 'Mis citas  ↪'
PetCard 150 'Juancho' 'Perro' 'Mestizo' '1' '24.6'
PetCard 295 'Kira' 'Gato' 'Calico' '2' '6.5'
AddButton
Save 'm03_mascotas.png'

Phone
Header 'Mis Mascotas' 'Mis citas  ↪'
Rect 24 140 332 538 '#EDDBC5' 25
T 43 161 'Registrar Nueva Mascota' 21 $brown 295 55 $true
Field 225 'Nombre' 'Luna' 43 294
Field 292 'Especie (ej. Perro, Gato)' 'Gato' 43 294
Field 359 'Raza (ej. Mestizo)' 'Mestizo' 43 294
Field 426 'Edad (años)' '2' 43 294
Field 493 'Peso (kg)' '4.5' 43 294
T 59 600 'Cancelar' 15 $brown 110 30
Button 586 'Guardar' $false 207 126
Save 'm04_formulario_mascota.png'

Phone
Header '‹  Mis Citas' 'Actualizar'
Rect 28 150 324 218 $surface 16
T 44 168 'Mascota: Kira' 20 $brown 285 35 $true
Badge 214
T 174 221 'Editar   Cancelar' 13 $brown 162 30
T 44 270 'Motivo: Revisión de oídos' 15 $brown 287 46
T 44 321 'Fecha: 2026-11-15 16:30' 13 $brown 287 28
AddButton
Save 'm05_citas_dueno.png'

Phone
Header '‹  Mis Citas' 'Actualizar'
Rect 24 174 332 443 '#EDDBC5' 25
T 43 197 'Agendar Nueva Cita' 22 $brown 294 40 $true
Rect 43 264 294 51 $surface 12
T 57 278 'Mascota: Kira                    ▾' 16 $brown 270 32
Field 346 'Fecha y hora (AAAA-MM-DD HH:mm)' '2030-01-02 16:30' 43 294
Field 419 'Motivo de consulta' 'Consulta general' 43 294
T 46 492 'Selecciona una mascota de tu lista.' 12 $brown 290 32
T 61 559 'Cancelar' 15 $brown 110 30
Button 545 'Agendar' $false 207 126
Save 'm06_formulario_cita.png'

Phone
Header 'Panel Veterinario'
T 28 243 'Bienvenido, Doctor(a)' 26 $terra 324 80 $true $true
Button 381 'Ver Citas Agendadas'
Button 449 'Cerrar Sesión' $true
Save 'm07_panel_veterinario.png'

Phone
Header '‹  Agenda Veterinaria' 'Actualizar'
Rect 28 150 324 315 $surface 16
T 44 168 'Paciente: Juancho' 20 $brown 284 34 $true
T 44 207 'Propietario: dueño de Juancho' 14 $brown 284 40
Badge 250
T 44 296 'Motivo: Vacunación anual' 15 $brown 284 38
T 44 339 'Fecha: 2026-11-12 10:00' 13 $brown 284 28
Button 390 'Cambiar Estado' $true 44 209
Rect 67 446 229 105 '#FAF0E3' 10
T 85 462 'Esperando' 16 $brown 200 31
T 85 506 'En Atención' 16 $brown 200 31
Save 'm08_agenda_veterinaria.png'

Phone
Header 'Mis Mascotas' 'Mis citas  ↪'
T 30 143 'No se pudieron cargar las citas.' 16 '#A43520' 319 47 $true
T 30 194 'Comprueba la conexión y reintenta.' 14 $brown 319 45
T 30 241 'Reintentar citas' 15 $terra 319 30 $true
PetCard 299 'Juancho' 'Perro' 'Mestizo' '1' '24.6'
PetCard 444 'Kira' 'Gato' 'Calico' '2' '6.5'
AddButton
Save 'm09_error_parcial.png'

function Sheet($name, $title, $left, $right = '') {
    $sheet = New-Object System.Drawing.Bitmap(820, 810)
    $script:G = [System.Drawing.Graphics]::FromImage($sheet)
    $script:G.Clear([System.Drawing.Color]::White)
    T 18 8 $title 18 $brown 784 34 $true $true
    $first = [System.Drawing.Image]::FromFile((Join-Path $outputPath $left))
    $x = 20
    if (-not $right) { $x = 220 }
    $script:G.DrawImage($first, $x, 47, 380, 740)
    $first.Dispose()
    if ($right) {
        $second = [System.Drawing.Image]::FromFile((Join-Path $outputPath $right))
        $script:G.DrawImage($second, 420, 47, 380, 740)
        $second.Dispose()
    }
    $sheet.Save((Join-Path $outputPath $name), [System.Drawing.Imaging.ImageFormat]::Png)
    $script:G.Dispose(); $sheet.Dispose()
}

Sheet 'plancha_01_acceso.png' 'M-01 Inicio de sesión  /  M-02 Registro' 'm01_login.png' 'm02_registro.png'
Sheet 'plancha_02_mascotas.png' 'M-03 Mascotas  /  M-04 Formulario' 'm03_mascotas.png' 'm04_formulario_mascota.png'
Sheet 'plancha_03_citas.png' 'M-05 Mis citas  /  M-06 Agendar o editar' 'm05_citas_dueno.png' 'm06_formulario_cita.png'
Sheet 'plancha_04_veterinario.png' 'M-07 Panel  /  M-08 Agenda veterinaria' 'm07_panel_veterinario.png' 'm08_agenda_veterinaria.png'
Sheet 'plancha_05_error.png' 'M-09 Recuperación de error parcial' 'm09_error_parcial.png'

$diagram = New-Object System.Drawing.Bitmap(1240, 365)
$script:G = [System.Drawing.Graphics]::FromImage($diagram)
$script:G.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$script:G.Clear([System.Drawing.Color]::White)
T 20 8 'MODELO SQLITE PROPUESTO · No implementado' 23 $brown 1200 45 $true $true
$boxes = @(
    @{ X = 30; Title = 'users'; Fields = "PK id`nname · email UNIQUE`npasswordHash · role" },
    @{ X = 440; Title = 'pets'; Fields = "PK id · FK ownerId`nname · species · breed`nage · weight" },
    @{ X = 850; Title = 'appointments'; Fields = "PK id · FK ownerId · FK petId`ndate · time · reason · status`nisUrgent · costEstimate" }
)
foreach ($box in $boxes) {
    Rect $box.X 80 355 206 $cream 16
    Rect $box.X 80 355 49 $terra 12
    T ($box.X + 13) 91 $box.Title 21 '#FFFFFF' 329 34 $true
    T ($box.X + 13) 149 $box.Fields 18 $brown 329 125
}
$pen = New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml($brown), 3)
$script:G.DrawLine($pen, 385, 181, 435, 181)
$script:G.DrawLine($pen, 795, 181, 845, 181)
T 388 145 '1:N' 16 $brown 50 30 $true $true
T 798 145 '1:N' 16 $brown 50 30 $true $true
T 28 310 'users 1:N pets · users 1:N appointments · pets 1:N appointments · FK compuesta para conservar el propietario' 17 $brown 1184 42 $false $true
$diagram.Save((Join-Path $outputPath 'modelo_relacional.png'), [System.Drawing.Imaging.ImageFormat]::Png)
$pen.Dispose(); $script:G.Dispose(); $diagram.Dispose()

$contact = New-Object System.Drawing.Bitmap(1240, 2420)
$script:G = [System.Drawing.Graphics]::FromImage($contact)
$script:G.Clear([System.Drawing.Color]::White)
T 20 8 'KAHÚ · Mockups esquemáticos de las pantallas actuales' 25 $brown 1200 50 $true $true
$names = @('m01_login.png','m02_registro.png','m03_mascotas.png','m04_formulario_mascota.png','m05_citas_dueno.png','m06_formulario_cita.png','m07_panel_veterinario.png','m08_agenda_veterinaria.png','m09_error_parcial.png')
for ($index = 0; $index -lt $names.Count; $index++) {
    $x = 30 + ($index % 3) * 410
    $y = 68 + [math]::Floor($index / 3) * 780
    T $x $y ('M-' + ($index + 1).ToString('00')) 17 $brown 380 28 $true $true
    $picture = [System.Drawing.Image]::FromFile((Join-Path $outputPath $names[$index]))
    $script:G.DrawImage($picture, [int]$x, [int]($y + 30), 380, 740)
    $picture.Dispose()
}
$contact.Save((Join-Path $outputPath 'KAHU_mockups.png'), [System.Drawing.Imaging.ImageFormat]::Png)
$script:G.Dispose(); $contact.Dispose()
Write-Output 'Generados 9 mockups, 5 planchas, modelo relacional y vista conjunta.'
