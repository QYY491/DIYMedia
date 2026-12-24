param(
    [Parameter(Mandatory = $true)][string]$InputFile,
    [ValidateSet('normal', 'island')][string]$Surface = 'normal',
    [string]$OutputFile
)

# Converts a stock/dumped ConstraintSet XML (HyperModifier "miui_media_session_*" style) into
# the XML accepted by this module's ConstraintPlan parser.
#
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools\convert-constraintset.ps1 `
#       -InputFile miui_media_session_normal.txt -Surface normal -OutputFile out.xml
#
# What it does:
#   * keeps only attributes ConstraintPlan understands (others are silently ignored by the
#     module, so they are dropped here and reported)
#   * for the Super Island surface rewrites @id/media_bg -> @id/media_bg_view
#   * keeps "-1" anchor clears untouched (they clear a stock constraint)
#   * enforces the 48-constraint / 64KB limits of the parser
#   * writes a UTF-8 (no BOM) XML file ready to paste into the module's layout editor

$ErrorActionPreference = 'Stop'

$allowed = @{}
foreach ($name in @(
        'android:id', 'android:layout_width', 'android:layout_height',
        'android:layout_margin', 'android:layout_marginStart', 'android:layout_marginEnd',
        'android:layout_marginLeft', 'android:layout_marginRight', 'android:layout_marginTop',
        'android:layout_marginBottom', 'android:layout_goneMarginStart',
        'android:layout_goneMarginEnd', 'android:layout_goneMarginTop',
        'android:layout_goneMarginBottom', 'android:visibility',
        'app:layout_constraintHorizontal_bias', 'app:layout_constraintVertical_bias',
        'app:layout_constraintHorizontal_chainStyle', 'app:layout_constraintVertical_chainStyle',
        'app:layout_constraintDimensionRatio', 'app:layout_constraintWidth_percent',
        'app:layout_constraintHeight_percent', 'app:layout_constraintGuide_begin',
        'app:layout_constraintGuide_end', 'app:layout_constraintGuide_percent')) {
    $allowed[$name] = $true
}
$sides = 'Start', 'End', 'Left', 'Right', 'Top', 'Bottom', 'Baseline'
foreach ($side in $sides) {
    foreach ($other in $sides) {
        $allowed["app:layout_constraint${side}_to${other}Of"] = $true
    }
}

$doc = New-Object System.Xml.XmlDocument
$doc.Load($InputFile)
$nodes = @($doc.DocumentElement.SelectNodes('Constraint'))
if ($nodes.Count -eq 0) { throw 'No <Constraint> element found in the input file.' }
if ($nodes.Count -gt 48) { throw "Too many constraints: $($nodes.Count) (module limit is 48)." }

$dropped = @{}
$out = New-Object System.Text.StringBuilder
[void]$out.AppendLine('<?xml version="1.0" encoding="utf-8"?>')
[void]$out.AppendLine('<ConstraintSet xmlns:android="http://schemas.android.com/apk/res/android"')
[void]$out.AppendLine('    xmlns:app="http://schemas.android.com/apk/res-auto">')

foreach ($node in $nodes) {
    $pairs = New-Object System.Collections.Generic.List[string]
    $hasId = $false
    foreach ($attr in $node.Attributes) {
        $name = $attr.Name
        if (-not $allowed.ContainsKey($name)) {
            $dropped[$name] = 1 + [int]$dropped[$name]
            continue
        }
        $value = $attr.Value
        if ($Surface -eq 'island' -and $value -eq '@id/media_bg') { $value = '@id/media_bg_view' }
        if ($name -eq 'android:id') { $hasId = $true }
        $pairs.Add("$name=`"$($value.Replace('"', '&quot;'))`"")
    }
    if (-not $hasId) { Write-Warning 'Skipping a <Constraint> without android:id'; continue }
    [void]$out.AppendLine('    <Constraint')
    for ($i = 0; $i -lt $pairs.Count; $i++) {
        $suffix = if ($i -eq $pairs.Count - 1) { ' />' } else { '' }
        [void]$out.AppendLine('        ' + $pairs[$i] + $suffix)
    }
}
[void]$out.AppendLine('</ConstraintSet>')

$text = $out.ToString()
$bytes = [System.Text.Encoding]::UTF8.GetByteCount($text)
if ($text.Length -gt 64 * 1024) { throw "XML too long: $($text.Length) chars (module limit is 64KB)." }
if (-not $OutputFile) { $OutputFile = Join-Path (Get-Location) 'converted.xml' }
[System.IO.File]::WriteAllText($OutputFile, $text, (New-Object System.Text.UTF8Encoding($false)))

Write-Output ("constraints={0} chars={1} bytes={2} surface={3}" -f $nodes.Count, $text.Length, $bytes, $Surface)
if ($dropped.Count -gt 0) {
    Write-Output ('ignored by module: ' + (($dropped.Keys | Sort-Object | ForEach-Object { "$_ x$($dropped[$_])" }) -join ', '))
}
Write-Output "written: $OutputFile"
