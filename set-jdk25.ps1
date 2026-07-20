$jdkPath = 'C:\Program Files\BellSoft\LibericaJDK-25'
[Environment]::SetEnvironmentVariable('JAVA_HOME', $jdkPath, 'Machine')
$currentPath = [Environment]::GetEnvironmentVariable('Path', 'Machine')
$paths = $currentPath -split ';' | Where-Object { $_ -notmatch 'BellSoft|LibericaJDK' }
$newPath = "$jdkPath\bin;" + ($paths -join ';')
[Environment]::SetEnvironmentVariable('Path', $newPath, 'Machine')
Write-Host 'JAVA_HOME 已永久设置为:' $jdkPath
Write-Host 'Path 已更新'
Read-Host '按回车键退出'
