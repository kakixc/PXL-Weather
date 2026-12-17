package winter.flurry;
final class Sky {
 static String glyph(int id){return String.valueOf((char)(0xe000+id));}
 static String weather(int code,boolean day){
  int id=code==0?(day?0:1):code<=2?(day?2:3):code==3?4:code<=48?5:code>=95?8:
   (code>=71&&code<=77||code==85||code==86)?7:6;
  return glyph(id);
 }
}
