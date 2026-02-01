package org.wkd.ffmepg;

import java.util.*;

public abstract class ABRLevels {

    protected List<String> levelNames = Arrays.asList(new String[4]);
    private List<Integer[]> profiles = Arrays.asList(new Integer[4][4]);
    public HashMap<String, Map<String, Object>> levels = new HashMap<String, Map<String, Object>>();


    public ABRLevels() {
        this.levelNames = Arrays.asList("240p", "480p", "720p", "1080p");
        this.profiles = (List<Integer[]>) List.of(
                new Integer[]{240, 426, 240, 64},
                new Integer[]{480, 854, 480, 96},
                new Integer[]{720, 1280, 720, 128},
                new Integer[]{1080, 1920, 1080, 160}
        );

        this.PrimaryLevels();
    }


    protected void PrimaryLevels(){
        for(int nameInx = 0; nameInx < this.levelNames.size(); nameInx++){
           if(!this.levelNames.get(nameInx).isEmpty() && Objects.nonNull(this.profiles.get(nameInx))){
               Integer[] targetProfile = this.profiles.get(nameInx);

               this.levels.put(this.levelNames.get(nameInx), Map.of(
                       "width", targetProfile[0],
                       "height", targetProfile[1],
                       "videoKbps", targetProfile[2],
                       "audioKbps", targetProfile[3]
                    )
               );
           }
        }

    }

    public Map<String, Object> getResolutionProfile(String resolution){
        if(this.levelNames.contains(resolution) && this.levels.containsKey(resolution)) return this.levels.get(resolution);
        else return null;
    }
}
