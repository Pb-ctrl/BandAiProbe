package local.band.xiaoaitest;
import java.io.*;
import java.nio.file.*;
class LogTest {
 public static void main(String[] args)throws Exception{
  File f=Files.createTempDirectory(Paths.get(args[0]),"journal-").resolve("test.log").toFile();
  if(Journal.format("route-face name=private").contains("private")||!Journal.format("no-forward").contains("WARN")||!Journal.format("link-error secret").equals("ERROR 失败 link-error")||!Journal.format("finish reply ms=34 recovery=false").contains("ms=34"))throw new AssertionError();
  Journal.append(f,"expired",1000);Journal.append(f,"current",604801000);
  if(new String(Files.readAllBytes(f.toPath()),"UTF-8").contains("expired"))throw new AssertionError();
  Journal.append(new File(f,"bad"),"ignored",604801001);
  System.out.println("Band journal PASS");
 }
}
