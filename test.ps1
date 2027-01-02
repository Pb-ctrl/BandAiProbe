$ErrorActionPreference='Stop'
New-Item -ItemType Directory testbin -Force | Out-Null
$src=Get-Content src/Entry.java -Encoding UTF8 -Raw
if($src -match 'startActivity|AlarmPlan|ClockStore|newWakeLock|sendNlpRequest|onInstruction|Commands\.|MediaController|TetheringManager'){throw 'local dispatch detected'}
$start=$src.IndexOf(' static Flight flight;')
$end=$src.IndexOf('   pending=null;', $start)
$link=Get-Content tests/Link.template -Raw -Encoding UTF8
Set-Content testbin/Entry.java ($link.Replace('// INSERT',$src.Substring($start,$end-$start))) -Encoding utf8NoBOM
javac --release 8 -encoding UTF-8 -d testbin testbin/Entry.java
if($LASTEXITCODE){throw 'link compile failed'}
java -cp testbin Entry
if($LASTEXITCODE){throw 'link tests failed'}
$a=$src.IndexOf(' static final class Request {')
$b=$src.IndexOf(' static void publish(')
$template=Get-Content tests/Forward.template -Raw -Encoding UTF8
Set-Content testbin/Forward.java ($template.Replace('// FORWARD',$src.Substring($a,$b-$a))) -Encoding utf8NoBOM
javac --release 8 -encoding UTF-8 -d testbin testbin/Forward.java
if($LASTEXITCODE){throw 'forward compile failed'}
java -cp testbin Forward
if($LASTEXITCODE){throw 'forward test failed'}

$a=$src.IndexOf(' static final class Request {')
$b=$src.IndexOf(' static void report(')
$c=$src.IndexOf(' static void collect(')
$d=$src.IndexOf(' static void phoneInit(')
$template=Get-Content tests/Replies.template -Raw -Encoding UTF8
Set-Content testbin/Replies.java ($template.Replace('// INSERT',$src.Substring($a,$b-$a)+$src.Substring($c,$d-$c))) -Encoding utf8NoBOM
javac --release 8 -encoding UTF-8 -d testbin testbin/Replies.java
if($LASTEXITCODE){throw 'reply compile failed'}
java -cp testbin Replies
if($LASTEXITCODE){throw 'reply test failed'}
$a=$src.IndexOf(' static Object reading;')
$b=$src.IndexOf(' static void showText(')
$template=Get-Content tests/Reading.template -Raw -Encoding UTF8
Set-Content testbin/Reading.java ($template.Replace('// READING',$src.Substring($a,$b-$a))) -Encoding utf8NoBOM
javac --release 8 -encoding UTF-8 -d testbin testbin/Reading.java
if($LASTEXITCODE){throw 'reading compile failed'}
java -cp testbin Reading
if($LASTEXITCODE){throw 'reading test failed'}
$a=$src.IndexOf(' static Object reading;')
$b=$src.IndexOf(' static synchronized void progress(')
$template=Get-Content tests/Card.template -Raw -Encoding UTF8
Set-Content testbin/Card.java ($template.Replace('// INSERT',$src.Substring($a,$b-$a))) -Encoding utf8NoBOM
javac --release 8 -encoding UTF-8 -d testbin testbin/Card.java
if($LASTEXITCODE){throw 'card compile failed'}
java -cp testbin Card
if($LASTEXITCODE){throw 'card test failed'}


javac --release 8 -encoding UTF-8 -d testbin src/PlayPolicy.java src/Journal.java tests/MusicTest.java LogTest.java
if($LASTEXITCODE){throw 'music compile failed'}
java -cp testbin local.band.xiaoaitest.MusicTest
if($LASTEXITCODE){throw 'music policy failed'}
java -cp testbin local.band.xiaoaitest.LogTest testbin
if($LASTEXITCODE){throw 'journal failed'}
