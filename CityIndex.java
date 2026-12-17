package winter.flurry;

import java.util.*;

final class CityIndex {
 // Active keys stay compatible with version 2.5. Only inactive cities need slots.
 static final String[] KEYS={"city","coords","country","name","cityRu","cityEn","region","forecast","temp","label","wind","skyCode","daylight","snow","time"};
 static String prefix(String id){return "place/"+id+"/";}
 static String active(Map<String,?> p){return (String)p.get("coords");}
 static String slot(Map<String,?> p,String id){return id.equals(active(p))?"":prefix(id);}
 static List<String> all(Map<String,?> p){
  List<String> ids=new ArrayList<>();
  String current=active(p);
  for(String key:p.keySet()){
   if(key.startsWith("place/")&&key.endsWith("/coords")){
    String id=(String)p.get(key);
    if(!id.equals(current)&&key.equals(prefix(id)+"coords"))ids.add(id);
   }
  }
  ids.sort((a,b)->Long.compare(timestamp(p,b),timestamp(p,a)));
  if(current!=null&&!current.isEmpty())ids.add(0,current);
  return ids;
 }
 static long timestamp(Map<String,?> p,String id){
  Object v=p.get(slot(p,id)+"time");return v instanceof Long?(Long)v:0;
 }
 static Map<String,Object> select(Map<String,?> p,String id,boolean dropOld){
  String old=active(p);
  Map<String,Object> changes=new LinkedHashMap<>();
  if(Objects.equals(id,old)&&id!=null)return changes;
  String next=id==null?null:prefix(id);
  for(String k:KEYS){
   if(old!=null&&!old.isEmpty()&&!dropOld)changes.put(prefix(old)+k,p.get(k));
   changes.put(k,next==null?null:p.get(next+k));
   if(next!=null)changes.put(next+k,null);
  }
  return changes;
 }
 static Map<String,Object> remove(Map<String,?> p,String id){
  if(id.equals(active(p))){
   List<String> ids=all(p);
   return select(p,ids.size()>1?ids.get(1):null,true);
  }
  Map<String,Object> changes=new LinkedHashMap<>();
  for(String k:KEYS)changes.put(prefix(id)+k,null);
  return changes;
 }
}
