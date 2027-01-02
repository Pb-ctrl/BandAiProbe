package local.band.xiaoaitest;
class MusicTest {
 public static void main(String[] args){
  if(!PlayPolicy.status(true).startsWith(PlayPolicy.STATUS)||!PlayPolicy.status(false).startsWith(PlayPolicy.STATUS))throw new AssertionError();
  for(String q:new String[]{"请帮我播放手机上的音乐","播放手机音乐","播放音乐","继续播放。"," 放音乐！"})if(!PlayPolicy.matches(q))throw new AssertionError();
  for(String q:new String[]{"播放音乐周杰伦","别播放音乐","播放稻香","暂停","打开音乐","继续播放昨天的歌"})if(PlayPolicy.matches(q))throw new AssertionError();
  if(!PlayPolicy.route("q","播放音乐").equals("q.resume")||!PlayPolicy.route("q","播放稻香").equals("q")||
     PlayPolicy.accepts("q","q.resume","播放稻香")||!PlayPolicy.accepts("q","q.resume","播放音乐")||
     !PlayPolicy.accepts("q","q","播放音乐"))throw new AssertionError();
  if(!PlayPolicy.waitForMedia(true,true,14)||PlayPolicy.waitForMedia(true,true,15)||PlayPolicy.waitForMedia(true,false,0)||PlayPolicy.waitForMedia(false,true,0))throw new AssertionError();
  if(!PlayPolicy.matchesOutput(true,"a","a")||PlayPolicy.matchesOutput(true,"a","b")||PlayPolicy.matchesOutput(false,"a","a")||PlayPolicy.matchesOutput(true,"",""))throw new AssertionError();
  if(!PlayPolicy.directAllowed(false,true)||PlayPolicy.directAllowed(true,true)||PlayPolicy.directAllowed(false,false))throw new AssertionError();
  for(int i=0;i<32;i++)if(PlayPolicy.eligible((i&1)>0,(i&2)>0,(i&4)>0,(i&8)>0,1,i>>4)!=(i==31))throw new AssertionError();
  for(String key:new String[]{"music-check","music-sent","music-playing","music-error","music-skip-session","music-route-wait","music-skip-route","music-skip-target","music-unconfirmed"}){
   String line=Journal.format(key+" secret");
   if(line.contains("secret")||!line.contains(key)||!line.startsWith(key.contains("error")?"ERROR":key.contains("skip")||key.contains("unconfirmed")?"WARN":"INFO"))throw new AssertionError();
  }
  System.out.println("Music policy PASS");
 }
}
