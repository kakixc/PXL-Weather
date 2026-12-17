package winter.flurry;
import java.util.Locale;
final class Language {
 static final int RU=0,EN=1,DEVICE=2,CITY=3;
 static String country(String name){
  int i=name.lastIndexOf(", ");
  if(i<0)return "";
  String code=name.substring(i+2).trim().toUpperCase(Locale.ROOT);
  return code.matches("[A-Z]{2}")?code:"";
 }
 static boolean english(int mode,String code,String phone){
  if(mode==RU)return false;
  if(mode==EN)return true;
  if(mode==CITY){
   switch(code){
    case "RU":case "BY":case "KZ":case "KG":return false;
    case "":case "CA":case "CH":case "BE":case "LU":case "IN":case "SG":break;
    default:return true;
   }
  }
  return !"ru".equals(phone);
 }
}
