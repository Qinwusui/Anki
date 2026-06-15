$javaHome = $env:JAVA_HOME
if ($null -eq $javaHome) {
    $javaExe = "java"
} else {
    $javaExe = "$javaHome\bin\java.exe"
}

$classpath = "$PSScriptRoot\gradle\wrapper\gradle-wrapper.jar"
$mainClass = "org.gradle.wrapper.GradleWrapperMain"

$jvmOpts = @("-Xmx64m", "-Xms64m")
$appOpts = @("-Dorg.gradle.appname=gradlew")

& $javaExe $jvmOpts $appOpts -classpath $classpath $mainClass $args
