package fairmont;

import net.minecraft.util.math.BlockPos;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Script {
    record Scene(String id,String chapter,int time,String music,BlockPos pos,String task,String cast,String action,List<String> lines) {
        boolean choice(){return action.startsWith("?");}
        boolean duel(){return action.startsWith("fight");}
    }
    static final List<Scene> scenes=read();
    static final Map<String,Integer> index=new LinkedHashMap<>();
    static {
        for(int i=0;i<scenes.size();i++){
            String id=scenes.get(i).id;
            if(index.put(id,i)!=null)throw new IllegalStateException("Duplicate "+id);
        }
    }
    record Lead(BlockPos pos,String task,String text){}
    static final Map<String,List<Lead>> leads=new LinkedHashMap<>();
    static {
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(Script.class.getResourceAsStream("/leads.txt")),StandardCharsets.UTF_8))){
            for(String text:in.lines().toList()){
                if(text.isBlank()||text.startsWith("#"))continue;
                var row=text.split("[|]",-1);
                var id=row[0].split(" ");
                if(!index.containsKey(id[0])||row.length!=3||!row[2].contains(">"))throw new IllegalArgumentException(text);
                leads.computeIfAbsent(id[0],k->new ArrayList<>()).add(new Lead(new BlockPos(Integer.parseInt(id[1]),Integer.parseInt(id[2]),Integer.parseInt(id[3])),row[1],row[2]));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    static List<Scene> read(){
        List<Scene> all=new ArrayList<>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(Script.class.getResourceAsStream("/story.txt")),StandardCharsets.UTF_8))){
            String chapter="",music="";
            int time=-1;
            for(var text:in.lines().toList()){
                if(text.isBlank()||text.startsWith("#"))continue;
                String[] a=text.split("[|]",-1);
                if(text.startsWith("@")){chapter=a[0].substring(1);time=Integer.parseInt(a[1]);music=a[2];continue;}
                String[] id=a[0].split(" ");
                if(a.length<5||id.length!=4)throw new IllegalStateException(text);
                all.add(new Scene(id[0],chapter,time,music,new BlockPos(Integer.parseInt(id[1]),Integer.parseInt(id[2]),Integer.parseInt(id[3])),a[1],a[2],a[3],List.of(a).subList(4,a.length)));
                time=-1;music="";
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        return List.copyOf(all);
    }
}
