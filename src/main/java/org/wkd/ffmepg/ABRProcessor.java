package org.wkd.ffmepg;


import org.json.JSONObject;
import org.wkd.Constants.AllLogTypes;
import org.wkd.Constants.WkdStreamDefinition;
import org.wkd.CustomModules.FileManagerWkd;
import org.wkd.CustomModules.LogManagerWkd;
import org.wkd.I_Utility.E_LogLevels;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.*;

public class ABRProcessor extends ABRLevels {

    private FileManagerWkd wkdFile = new FileManagerWkd("");

    public ABRProcessor(){
        this.PrimaryLevels();
        // this.example();
    }

    public CompletableFuture<Map<String, Object>> process(String inputPath, String outputPath, boolean stream, WkdStreamDefinition defType) throws ClassNotFoundException, NoSuchMethodException{

        String methodName = stream ?
                WkdStreamDefinition.VideoOnly != defType ? "transformStream" : "transformStreamWithDefinition"  :
                defType == null ? "createMasterManifest" : defType == WkdStreamDefinition.VideoAudio ?  "transformVideo" : "transformVideoWithDefinition";
        Class<?>[] paramTypes = defType == null ? new Class<?>[] {String.class, String.class, boolean.class} : WkdStreamDefinition.VideoOnly == defType || WkdStreamDefinition.AudioOnly == defType ? new Class<?>[]{String.class, String.class, Integer.class} : new Class<?>[]{String.class, String.class};

        final Method transformer = this.getClass().getDeclaredMethod(methodName, paramTypes);
        transformer.setAccessible(true);

        return CompletableFuture.supplyAsync(()-> {
            try {
                boolean detected = this.audioDetected(inputPath);
                ArrayList<String> setup = new ArrayList<String>();

                Object[] args = null;
                if(methodName.contains("WithDefinition")) args = new Object[]{inputPath, outputPath, defType};
                else if(methodName.equals("createMasterManifest")) args = new Object[]{inputPath, outputPath, detected};
                else args = new Object[]{inputPath, outputPath};

                Object transformedContent = transformer.invoke(this, args);
                setup = (ArrayList<String>) transformedContent;

                if (setup != null) {
                    System.out.println("\n \n \n " + Arrays.toString(setup.toArray()) + " \n \n \n");
                    ProcessBuilder prsBuilder = new ProcessBuilder(setup);
                    prsBuilder.redirectErrorStream(true);

                    Process prsStarted = prsBuilder.start();

                    InputStream inputStream = prsStarted.getInputStream();

                    InputStreamReader streamReader = new InputStreamReader(inputStream);
                    BufferedReader reader = new BufferedReader(streamReader);

                    String readLine;
                    while ((readLine = reader.readLine()) != null) {
                        System.out.println("[ffmpeg] " + readLine);
                    }

                    return Map.of("stdout", Objects.requireNonNullElse(readLine, false));
                } else
                    return Map.of("stdout", false);
            }
            catch(Exception ex){
                String[] logMeta = {this.getClass().getName(), "process", "Error when trying to create resolution based video variants.", E_LogLevels.SEVERE.toString()};
                LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
                return null;
            }

        });
    }

    private boolean audioDetected(String inputPath){
        boolean detected = false;

        try{
            ArrayList<String> audioFound =  this.verifyAudioExists(inputPath, true);

            if(audioFound != null && !audioFound.isEmpty()){
                System.out.println("\n \n " + Arrays.toString(audioFound.toArray()) + "\n \n");
                ProcessBuilder prsBuilder = new ProcessBuilder(audioFound);
                prsBuilder.redirectErrorStream(true);

                Process prsStarted = prsBuilder.start();

                InputStream inputStream = prsStarted.getInputStream();

                InputStreamReader streamReader = new InputStreamReader(inputStream);
                BufferedReader reader = new BufferedReader(streamReader);

                String readLine = "";
                while((readLine = reader.readLine()) != null) {
                    System.out.println(readLine);
                    readLine = readLine.trim();
                    if(!detected && !readLine.isBlank() && Integer.parseInt(readLine) > 0)
                        detected = true;
                }
            }

            return detected;
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "process", "Error when trying to create resolution based video variants.", E_LogLevels.SEVERE.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
            return detected;
        }
    }

    private ArrayList<String> transformStream(String inputPath, String outputPath){
        ArrayList<String> cmd = new ArrayList<>();

        try{
            List<String> levelNames = new ArrayList<String>(this.levels.keySet());
            if(!levelNames.isEmpty()) {
                cmd.add("ffmpeg");
                cmd.add("-y");
                cmd.add("-i");
                cmd.add("\"" + inputPath + "\"");

                // -----------------------------
                // Filter complex (split video)
                // -----------------------------
                StringBuilder filter = new StringBuilder("\"[0:v]split=");
                filter.append(levelNames.size());
                for (int i = 0; i < levelNames.size(); i++) {
                    filter.append("[v").append(i).append("]");
                }

                for (int i = 0; i < levelNames.size(); i++) {
                    Map<String, Object> rr = this.levels.get(levelNames.get(i));
                    filter.append(";[v").append(i).append("]")
                            .append("scale=")
                            .append(rr.get("width")).append(":").append(rr.get("height"))
                            .append("[v").append(i).append("out]");
                }

                filter.append("\"");
                cmd.add("-filter_complex");
                cmd.add(filter.toString());

                // -----------------------------
                // Per-stream mappings
                // -----------------------------
                StringBuilder videoAudioMapping = new StringBuilder();
                for (int i = 0; i < levelNames.size(); i++) {
                    Map<String, Object> rr = this.levels.get(levelNames.get(i));

                    cmd.add("-map");
                    cmd.add("\"[v" + i + "out]\"");
                    cmd.add("-map");
                    cmd.add("0:a?");

                    cmd.add("-c:v:" + i);
                    cmd.add("libx264");
                    cmd.add("-preset");
                    cmd.add("veryfast");
                    cmd.add("-tune");
                    cmd.add("zerolatency");

                    cmd.add("-b:v:" + i);
                    cmd.add(rr.get("videoKbps").toString() + "k");
                    cmd.add("-maxrate:v:" + i);
                    cmd.add(rr.get("videoKbps").toString() + "k");
                    cmd.add("-bufsize:v:" + i);
                    cmd.add(((Integer) rr.get("videoKbps") * 2) + "k");

                    cmd.add("-g");
                    cmd.add("60");
                    cmd.add("-pix_fmt");
                    cmd.add("yuv420p");

                    cmd.add("-c:a:" + i);
                    cmd.add("aac");
                    cmd.add("-b:a:" + i);
                    cmd.add(rr.get("audioKbps").toString() + "k");
                    videoAudioMapping.append("v:").append(i).append(",a:").append(i).append(" ");
                }

                // -----------------------------
                // HLS output
                // -----------------------------
                cmd.add("-f");
                cmd.add("hls");
                cmd.add("-hls_time");
                cmd.add("4");
                cmd.add("-hls_playlist_type");
                cmd.add("event");
                cmd.add("-hls_flags");
                cmd.add("independent_segments");

                cmd.add("-master_pl_name");
                cmd.add("master.m3u8");

                cmd.add("-var_stream_map");
                cmd.add(videoAudioMapping.toString());

                cmd.add("\"" + outputPath + "/master.m3u8\"");
            }
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "transformStream", "Error when trying to create resolution based video variants.", E_LogLevels.SEVERE.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
        }

        return !cmd.isEmpty() ? cmd : null;
    }

    private ArrayList<String> transformStreamWithDefinition(String inputPath, String outputPath, WkdStreamDefinition def){
        ArrayList<String> cmd = new ArrayList<>();

        try{
            List<String> levelNames = new ArrayList<String>(this.levels.keySet());
            String inputName = "";

            if(!inputPath.isBlank() && !levelNames.isEmpty()) {
                cmd.add("ffmpeg");
                cmd.add("-y");
                cmd.add("-i");
                cmd.add("\"" + inputPath + "\"");

                if(WkdStreamDefinition.VideoOnly == def) {
                    cmd.add("-an");
                    StringBuilder filter = new StringBuilder("\"[0:v]split=");
                    filter.append(levelNames.size());
                    for (int i = 0; i < levelNames.size(); i++) {
                        filter.append("[v").append(i).append("]");
                    }

                    for (int i = 0; i < levelNames.size(); i++) {
                        Map<String, Object> rr = this.levels.get(levelNames.get(i));
                        filter.append(";[v").append(i).append("]")
                                .append("scale=")
                                .append(rr.get("width")).append(":").append(rr.get("height"))
                                .append("[v").append(i).append("out]");
                    }

                    filter.append("\"");
                    cmd.add("-filter_complex");
                    cmd.add(filter.toString());

                    // -----------------------------
                    // Per-stream mappings
                    // -----------------------------
                    StringBuilder videoAudioMapping = new StringBuilder();
                    for (int i = 0; i < levelNames.size(); i++) {
                        Map<String, Object> rr = this.levels.get(levelNames.get(i));
                        cmd.add("-map");
                        cmd.add("\"[v" + i + "out]\"");

                        cmd.add("-c:v:" + i);
                        cmd.add("libx264");
                        cmd.add("-preset");
                        cmd.add("veryfast");
                        cmd.add("-tune");
                        cmd.add("zerolatency");

                        cmd.add("-b:v:" + i);
                        cmd.add(rr.get("videoKbps").toString() + "k");
                        cmd.add("-maxrate:v:" + i);
                        cmd.add(rr.get("videoKbps").toString() + "k");
                        cmd.add("-bufsize:v:" + i);
                        cmd.add(((Integer) rr.get("videoKbps") * 2) + "k");

                        cmd.add("-g");
                        cmd.add("60");
                        cmd.add("-pix_fmt");
                        cmd.add("yuv420p");
                        videoAudioMapping.append("v:").append(i).append(",a:").append(i).append("? ");
                    }

                    // -----------------------------
                    // HLS output
                    // -----------------------------
                    cmd.add("-f");
                    cmd.add("hls");
                    cmd.add("-hls_time");
                    cmd.add("4");
                    cmd.add("-hls_playlist_type");
                    cmd.add("event");
                    cmd.add("-hls_flags");
                    cmd.add("independent_segments");

                    cmd.add("-master_pl_name");
                    cmd.add("master.m3u8");

                    cmd.add("-var_stream_map");
                    cmd.add(videoAudioMapping.toString());

                    cmd.add(outputPath + "/stream_%v.m3u8");
                }
            }
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "transformStreamWithDefinition", "Error when trying to create resolution based video variants.", E_LogLevels.SEVERE.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
        }

        return !cmd.isEmpty() ? cmd : null;
    }

    private ArrayList<String> transformVideo(String inputPath, String outputPath){
        ArrayList<String> cmd = new ArrayList<>();

        try{
            String[] inputMeta = this.verifyPathExistsAndReturnMeta(inputPath);
            List<String> levelNames = new ArrayList<String>(this.levels.keySet());
            if(!levelNames.isEmpty()) {
                cmd.add("ffmpeg");
                cmd.add("-y");
                cmd.add("-i");
                cmd.add(inputPath);

                StringBuilder filter = new StringBuilder("[0:v]split=" );
                filter.append(levelNames.size());
                for (int i = 0; i < levelNames.size(); i++) {
                    filter.append("[v").append(i).append("]");
                }

                for (int i = 0; i < levelNames.size(); i++) {
                    Map<String, Object> rr = this.levels.get(levelNames.get(i));
                    filter.append(";[v").append(i).append("]")
                            .append("scale=")
                            .append(rr.get("width")).append(":").append(rr.get("height"))
                            .append("[v").append(i).append("out]");
                }
                cmd.add("-filter_complex");
                cmd.add(filter.toString());

                for (int i = 0; i < levelNames.size(); i++) {
                    Map<String, Object> rr = this.levels.get(levelNames.get(i));
                    cmd.add("-map");
                    cmd.add("[v" + i + "out] -map 0:a? ");

                    cmd.add("-c:v:" + i);
                    cmd.add("libx264");

                    cmd.add("-b:v:" + i);
                    cmd.add(rr.get("videoKbps").toString() + "k");
                    // cmd.add("-maxrate:v:" + i);
                    // cmd.add(rr.get("videoKbps").toString() + "k");
                    // cmd.add("-bufsize:v:" + i);
                    // cmd.add(((Integer) rr.get("videoKbps") * 2) + "k");
//
                    cmd.add("-g");
                    cmd.add("60");
                    cmd.add("-pix_fmt");
                    cmd.add("yuv420p");
                }

                String videoFormat = inputMeta[1] != null && !inputMeta[1].isBlank() ? inputMeta[1] : "mp4";
                for (String levelName : levelNames) {
                    cmd.add(outputPath + "/" + inputMeta[0] + "@" + this.levels.get(levelName).get("videoKbps") + "." + videoFormat);
                }

            }
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "transformVideo", "Error when trying to create resolution based video variants.", E_LogLevels.SEVERE.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
        }

        return !cmd.isEmpty() ? cmd : null;
    }

    private ArrayList<String> createMasterManifest(String inputPath, String outputPath, boolean audioFound){
        ArrayList<String> cmd = new ArrayList<>();
        
        try{
            String[] inputMeta = this.verifyPathExistsAndReturnMeta(inputPath);
            String videoName = Objects.requireNonNullElse(inputMeta[0], UUID.randomUUID().toString());
            List<String> levelNames = new ArrayList<String>(this.levels.keySet());

            cmd.add("ffmpeg");
            cmd.add("-y");
            cmd.add("-i");
            cmd.add(inputPath);

            StringBuilder filter = new StringBuilder("\"[0:v]split=" );
            filter.append(levelNames.size());
            for (int i = 0; i < levelNames.size(); i++) {
                filter.append("[v").append(i).append("]");
            }

            for (int i = 0; i < levelNames.size(); i++) {
                Map<String, Object> rr = this.levels.get(levelNames.get(i));
                filter.append(";[v").append(i).append("]")
                        .append("scale=")
                        .append(rr.get("width")).append(":").append(rr.get("height"))
                        .append("[v").append(i).append("out]");
            }
            filter.append("\"");
            cmd.add("-filter_complex");
            cmd.add(filter.toString());

            StringBuilder videoAudioMapping = new StringBuilder();
            HashMap<String, ArrayList<String>> intermValues = new HashMap<String, ArrayList<String>>();
            intermValues.put("a", new ArrayList<String>());
            intermValues.put("c", new ArrayList<String>());
            intermValues.put("b", new ArrayList<String>());

            for (int i = 0; i < levelNames.size(); i++) {
                Map<String, Object> rr = this.levels.get(levelNames.get(i));
                boolean isLast = i == (levelNames.size() - 1);
                String aValue = "";
                String bValue = "";

                intermValues.get("a").add("-map");
                intermValues.get("a").add("\"[v" + i + "out]\"");
                if(audioFound) {
                    intermValues.get("a").add("-map");
                    intermValues.get("a").add("0:a?");
                }

                if(i == 0) {
                    intermValues.get("c").add("-c:v");
                    intermValues.get("c").add("libx264");
                    intermValues.get("c").add("-preset");
                    intermValues.get("c").add("fast");
                    intermValues.get("c").add("-profile:v");
                    intermValues.get("c").add("main");
                    intermValues.get("c").add("-c:a");
                    intermValues.get("c").add("aac");
                    intermValues.get("c").add("-ar");
                    intermValues.get("c").add("48000");
                }

                intermValues.get("b").add("-b:v:" + i);
                intermValues.get("b").add(rr.get("videoKbps").toString() + "k");

                if(audioFound) {
                    intermValues.get("b").add("-b:a:" + i);
                    intermValues.get("b").add(rr.get("audioKbps").toString() + "k");
                    videoAudioMapping.append("v:").append(i).append(",a:").append(i).append(" ");
                }
                else
                    videoAudioMapping.append("v:").append(i).append(" ");

            }
            cmd.addAll(intermValues.get("a"));
            cmd.addAll(intermValues.get("c"));
            cmd.addAll(intermValues.get("b"));

            cmd.add("-hls_time");
            cmd.add("6");

            cmd.add("-hls_playlist_type");
            cmd.add("vod");

            cmd.add("-hls_flags");
            cmd.add("independent_segments");

            cmd.add("-master_pl_name");
            cmd.add("master.m3u8");

            cmd.add("-var_stream_map");
            cmd.add(videoAudioMapping.toString().trim());

            cmd.add("-hls_segment_filename");
            cmd.add("hls/" + videoName + "/%v/seg_%03d.ts");

            cmd.add("hls/" + videoName + "/%v/" + videoName + ".m3u8"); // (outputPath + "/index.m3u8"); // ("hls/%v/index.m3u8");
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "createMasterManifest", "Error when trying to create resolution based video variants.", E_LogLevels.SEVERE.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);            
        }

        return cmd;
    }
    
    private ArrayList<String> transformVideoWithDefinition(String inputPath, String outputPath, WkdStreamDefinition def){
        ArrayList<String> cmd = new ArrayList<>();

        try{
            String[] inputMeta = this.verifyPathExistsAndReturnMeta(inputPath);
            List<String> levelNames = new ArrayList<String>(this.levels.keySet());

            if(!levelNames.isEmpty()) {
                cmd.add("ffmpeg");
                cmd.add("-y");
                cmd.add("-i");
                cmd.add("\"" + inputPath + "\"");

                if(WkdStreamDefinition.VideoOnly == def) {
                    cmd.add("-an");
                    StringBuilder filter = new StringBuilder("\"[0:v]split=");
                    filter.append(levelNames.size());
                    for (int i = 0; i < levelNames.size(); i++) {
                        filter.append("[v").append(i).append("]");
                    }

                    for (int i = 0; i < levelNames.size(); i++) {
                        Map<String, Object> rr = this.levels.get(levelNames.get(i));
                        filter.append(";[v").append(i).append("]")
                                .append("scale=")
                                .append(rr.get("width")).append(":").append(rr.get("height"))
                                .append("[v").append(i).append("out]");
                    }

                    filter.append("\"");
                    cmd.add("-filter_complex");
                    cmd.add(filter.toString());

                    for (int i = 0; i < levelNames.size(); i++) {
                        Map<String, Object> rr = this.levels.get(levelNames.get(i));
                        cmd.add("-map");
                        cmd.add("\"[v" + i + "out]\"");

                        cmd.add("-c:v:" + i);
                        cmd.add("libx264");

                        cmd.add("-b:v:" + i);
                        cmd.add(rr.get("videoKbps").toString() + "k");
                        // cmd.add("-maxrate:v:" + i);
                        // cmd.add(rr.get("videoKbps").toString() + "k");
                        // cmd.add("-bufsize:v:" + i);
                        // cmd.add(((Integer) rr.get("videoKbps") * 2) + "k");
//
                        cmd.add("-g");
                        cmd.add("60");
                        cmd.add("-pix_fmt");
                        cmd.add("yuv420p");
                    }

                    String videoFormat = inputMeta[1] != null && !inputMeta[1].isBlank() ? inputMeta[1] : "mp4";
                    for (String levelName : levelNames) {
                        cmd.add(" \"" + outputPath + "/" + inputMeta[0] + "@" + this.levels.get(levelName).get("videoKbps") + "." + videoFormat + "\"");
                    }
                }
                else if(WkdStreamDefinition.AudioOnly == def){
                    // -vn -map 0:a -c:a aac -b:a 128k "output-directory\output_name@audio_2.m4a"
                    cmd.add("-vn");

                    StringBuilder filter = new StringBuilder();
                    for (int i = 0; i < levelNames.size(); i++) {
                        Map<String, Object> audioLevels = this.levels.get(levelNames.get(i));
                        filter.append(" -map 0:a -c:a aac -b:a ").append(audioLevels.get("audioKbps")).append("k");
                    }
                    cmd.add(filter.toString());

                    String audioFormat = inputMeta[1] != null && !inputMeta[1].isBlank() ? inputMeta[1] : "m4a";
                    for (String levelName : levelNames) {
                        cmd.add(" \"" + outputPath + "/" + inputMeta[0] + "@audio." + audioFormat + "\"");
                    }
                }
            }
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "transformVideoWithDefinition", "Error when trying to create resolution based video variants.", E_LogLevels.SEVERE.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
        }

        return !cmd.isEmpty() ? cmd : null;
    }

    private ArrayList<String> verifyAudioExists(String inputPath, boolean OpenAndCheck) {
        ArrayList<String> cmd = new ArrayList<>();

        try{
            String[] inputMeta = this.verifyPathExistsAndReturnMeta(inputPath);
            if(!inputMeta[0].isBlank()){
                cmd.add("ffprobe");

                if(OpenAndCheck) {
                    // ffprobe -v error -select_streams a -count_packets -show_entries stream=nb_read_packets -of csv=p=0 "input-file"
                    cmd.add("-v");
                    cmd.add("error");
                    cmd.add("-select_streams");
                    cmd.add("a");
                    cmd.add("-count_packets");
                    cmd.add("-show_entries");
                    cmd.add("stream=nb_read_packets");
                    cmd.add("-of");
                    cmd.add("csv=p=0");
                    cmd.add("\"" + inputPath + "\"");
                }
                else{
                    // ffprobe -i "input-file" -show_entries format=nb_streams -select_streams a -v 0 -of compact=p=0:nk=1
                    cmd.add("-i");
                    cmd.add("\"" + inputPath + "\"");
                    cmd.add("-show_entries");
                    cmd.add("format=nb_streams");
                    cmd.add("-select_streams");
                    cmd.add("a");
                    cmd.add("-v");
                    cmd.add("0");
                    cmd.add("-of");
                    cmd.add("compact=p=0:nk=1");
                }
            }
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "verifyAudioExists", "Error when trying to check if audio stream exists.", E_LogLevels.WARNING.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
        }

        return !cmd.isEmpty() ? cmd : null;
    }

    private ArrayList<String> verifyVideoIsMuted(String inputPath) {
        ArrayList<String> cmd = new ArrayList<>();

        try{
            String[] inputMeta = this.verifyPathExistsAndReturnMeta(inputPath);
            if(!inputMeta[0].isBlank()){
                //ffmpeg -i "input-file" -af volumedetect -vn -f null -
                StringBuilder filter = new StringBuilder("ffmpeg -i \"");
                filter.append(inputPath);
                filter.append("\" -af volumedetect -vn -f null -");
                cmd.add(filter.toString());
            }
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "verifyVideoIsMuted", "Error when trying to check if Video is muted.", E_LogLevels.WARNING.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
        }

        return !cmd.isEmpty() ? cmd : null;
    }

    private String[] verifyPathExistsAndReturnMeta(String inputPath){
        String[] meta = new String[5];

        if(!inputPath.isBlank()){
            wkdFile.setPath(inputPath);
            Map metaMap = wkdFile.getMeta();

            Objects.requireNonNull(metaMap, String.format("Meta Data couldn't be generated for the file (%s) specified.", inputPath));

            if(metaMap.containsKey("name")) meta[0] = metaMap.get("name").toString().substring(0, metaMap.get("name").toString().lastIndexOf('.'));
            if(metaMap.containsKey("extension")) meta[1] = metaMap.get("extension").toString();
            if(metaMap.containsKey("size")) meta[2] = metaMap.get("size").toString();
            if(metaMap.containsKey("absolutePath")) meta[3] = metaMap.get("absolutePath").toString();
            if(metaMap.containsKey("readable")) meta[4] = metaMap.get("readable").toString();
        }
        else
            meta = null;

        return meta;
    }

    private void example(){
        System.out.println(String.format("\n \n Primary levels:     %s", new JSONObject(this.levels).toString()));

        String inputPath = "C:\\Users\\jacko\\OneDrive\\Documents\\meWeekly_Core_unzipped\\meWeekly_Core\\meWeekly\\Vid_React_tsc\\weekly_vidplt\\public\\sample1080p.mp4";
        String inputPath2 = "C:\\Users\\jacko\\OneDrive\\Documents\\meWeekly_Core_unzipped\\meWeekly_Core\\meWeekly\\Vid_React_tsc\\weekly_vidplt\\public\\ffmpegTestVideoWithAudio.mp4";
        String outputPath = "C:\\Users\\jacko\\OneDrive\\Documents\\meWeekly_Core_unzipped\\meWeekly_Core\\meWeekly\\Vid_React_tsc\\weekly_vidplt\\public\\ffmpeg_Transformed_Videos";
        ArrayList<String> cmd = new ArrayList<>();

        cmd = this.transformVideo(inputPath, outputPath);
        System.out.println(String.format("\n \n Vid Transform cmd:     %s \n \n \t combined: \t %s \n \n ", Arrays.toString(cmd.toArray()), String.join(" ", cmd)));

        // cmd = this.transformVideoWithDefinition(inputPath, outputPath, WkdStreamDefinition.VideoOnly);
        // System.out.println(String.format("\n \n no_audio vid tranform cmd:     %s \n \n \t combined: \t %s \n \n ", Arrays.toString(cmd.toArray()), String.join(" ", cmd)));
//
        // cmd = this.transformVideoWithDefinition(inputPath2, outputPath, WkdStreamDefinition.AudioOnly);
        // System.out.println(String.format("\n \n no_video vid tranform cmd:     %s \n \n \t combined: \t %s \n \n ", Arrays.toString(cmd.toArray()), String.join(" ", cmd)));
//
        // cmd = this.transformStream(inputPath, outputPath);
        // System.out.println(String.format("\n \n cmd:     %s \n \n \t combined: \t %s \n \n ", Arrays.toString(cmd.toArray()), String.join(" ", cmd)));

        try {
            ProcessBuilder prsBuilder = new ProcessBuilder(cmd);
            prsBuilder.redirectErrorStream(true);

            Process prsStarted = prsBuilder.start();

            InputStream inputStream = prsStarted.getInputStream();

            InputStreamReader streamReader = new InputStreamReader(inputStream);
            BufferedReader reader = new BufferedReader(streamReader);

            String readLine;
            while ((readLine = reader.readLine()) != null) {
                System.out.println("[ffmpeg] " + readLine);
            }
            // System.out.println(String.format("\n \n cmd:     %s", new JSONObject(Map.of("stdout", Objects.requireNonNullElse(readLine, false)).toString())));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}




/*
ffmpeg, -y, -i, input-file,
-filter_complex, [0:v]split=5[v0][v1][v2][v3][v4];[v0]scale=1915:1080[v0out];[v1]scale=1280:720[v1out];[v2]scale=640:360[v2out];[v3]scale=426:240[v3out];[v4]scale=854:480[v4out], -map, [v0out], -map, 0:a?,
-c:v:0, libx264, -preset, veryfast, -tune, zerolatency, -b:v:0, 1080k, -maxrate:v:0, 1080k, -bufsize:v:0, 2160k, -g, 60, -pix_fmt, yuv420p, -c:a:0, aac, -b:a:0,
1080k, -map, [v1out], -map, 0:a?, -c:v:1, libx264, -preset, veryfast, -tune, zerolatency, -b:v:1, 720k, -maxrate:v:1, 720k, -bufsize:v:1, 1440k, -g, 60, -pix_fmt, yuv420p,
-c:a:1, aac, -b:a:1, 720k, -map, [v2out], -map, 0:a?, -c:v:2, libx264, -preset, veryfast, -tune, zerolatency, -b:v:2, 360k, -maxrate:v:2, 360k, -bufsize:v:2, 720k, -g, 60,
-pix_fmt, yuv420p, -c:a:2, aac, -b:a:2, 360k, -map, [v3out], -map, 0:a?, -c:v:3, libx264, -preset, veryfast, -tune, zerolatency, -b:v:3, 240k, -maxrate:v:3, 240k, -bufsize:v:3,
480k, -g, 60, -pix_fmt, yuv420p, -c:a:3, aac, -b:a:3, 240k, -map, [v4out], -map, 0:a?, -c:v:4, libx264, -preset, veryfast, -tune, zerolatency, -b:v:4, 480k, -maxrate:v:4, 480k,
-bufsize:v:4, 960k, -g, 60, -pix_fmt, yuv420p, -c:a:4, aac, -b:a:4, 480k, -f, hls, -hls_time, 4, -hls_playlist_type, event, -hls_flags, independent_segments, -master_pl_name,
master.m3u8, -var_stream_map, v:0,a:0 v:1,a:1 v:2,a:2 v:3,a:3,
output-directory/stream_%v.m3u8

sample vid with audio :   "C:\Users\jacko\OneDrive\Documents\meWeekly_Core_unzipped\meWeekly_Core\meWeekly\Vid_React_tsc\weekly_vidplt\public\ffmpegTestVideoWithAudio.mp4"

// Streaming:  Create ABR (bitrate dependent video resolutions)
ffmpeg -y -i "input-file" -filter_complex "[0:v]split=5[v0][v1][v2][v3][v4];[v0]scale=1915:1080[v0out];[v1]scale=1280:720[v1out];[v2]scale=640:360[v2out];[v3]scale=426:240[v3out];[v4]scale=854:480[v4out]" -map "[v0out]" -map 0:a? -c:v:0 libx264 -preset veryfast -tune zerolatency -b:v:0 1080k -maxrate:v:0 1080k -bufsize:v:0 2160k -g 60 -pix_fmt yuv420p -c:a:0 aac -b:a:0 1080k -map "[v1out]" -map 0:a? -c:v:1 libx264 -preset veryfast -tune zerolatency -b:v:1 720k -maxrate:v:1 720k -bufsize:v:1 1440k -g 60 -pix_fmt yuv420p -c:a:1 aac -b:a:1 720k -map "[v2out]" -map 0:a? -c:v:2 libx264 -preset veryfast -tune zerolatency -b:v:2 360k -maxrate:v:2 360k -bufsize:v:2 720k -g 60 -pix_fmt yuv420p -c:a:2 aac -b:a:2 360k -map "[v3out]" -map 0:a? -c:v:3 libx264 -preset veryfast -tune zerolatency -b:v:3 240k -maxrate:v:3 240k -bufsize:v:3 480k -g 60 -pix_fmt yuv420p -c:a:3 aac -b:a:3 240k -map "[v4out]" -map 0:a? -c:v:4 libx264 -preset veryfast -tune zerolatency -b:v:4 480k -maxrate:v:4 480k -bufsize:v:4 960k -g 60 -pix_fmt yuv420p -c:a:4 aac -b:a:4 480k -f hls -hls_time 4 -hls_playlist_type event -hls_flags independent_segments -master_pl_name master.m3u8 -var_stream_map "v:0,a:0 v:1,a:1 v:2,a:2 v:3,a:3" "output-directory/stream_%v.m3u8"

    // wthout audio
    ffmpeg -y -i "input-file" -an -filter_complex "[0:v]split=5[v0][v1][v2][v3][v4];[v0]scale=1915:1080[v0out];[v1]scale=1280:720[v1out];[v2]scale=640:360[v2out];[v3]scale=426:240[v3out];[v4]scale=854:480[v4out]" -map "[v0out]" -c:v:0 libx264 -preset veryfast -tune zerolatency -b:v:0 1080k -maxrate:v:0 1080k -bufsize:v:0 2160k -g 60 -pix_fmt yuv420p -map "[v1out]" -c:v:1 libx264 -preset veryfast -tune zerolatency -b:v:1 720k -maxrate:v:1 720k -bufsize:v:1 1440k -g 60 -pix_fmt yuv420p -map "[v2out]" -c:v:2 libx264 -preset veryfast -tune zerolatency -b:v:2 360k -maxrate:v:2 360k -bufsize:v:2 720k -g 60 -pix_fmt yuv420p -map "[v3out]" -c:v:3 libx264 -preset veryfast -tune zerolatency -b:v:3 240k -maxrate:v:3 240k -bufsize:v:3 480k -g 60 -pix_fmt yuv420p -map "[v4out]" -c:v:4 libx264 -preset veryfast -tune zerolatency -b:v:4 480k -maxrate:v:4 480k -bufsize:v:4 960k -g 60 -pix_fmt yuv420p -f hls -hls_time 4 -hls_playlist_type event -hls_flags independent_segments -master_pl_name master.m3u8 -var_stream_map "v:0 v:1 v:2 v:3" "output-directory/stream_%v.m3u8"
    ffmpeg -y -i "C:\Users\jacko\OneDrive\Documents\meWeekly_Core_unzipped\meWeekly_Core\meWeekly\Vid_React_tsc\weekly_vidplt\public\sample1080p.mp4" -an -filter_complex [0:v]split=4[v0][v1][v2][v3];[v0]scale=1916:5600[v0out];[v1]scale=1280:2800[v1out];[v2]scale=426:350[v2out];[v3]scale=854:1400[v3out] -map [v0out] -c:v:0 libx264 -b:v:0 1080k -map [v1out] -c:v:1 libx264 -b:v:1 720k -map [v2out] -c:v:2 libx264 -b:v:2 240k -map [v3out] -c:v:3 libx264 -b:v:3 480k  C:\Users\jacko\OneDrive\Documents\meWeekly_Core_unzipped\meWeekly_Core\meWeekly\Vid_React_tsc\weekly_vidplt\public\ffmpeg_Transformed_Videos/sample1080p@1080.mp4  C:\Users\jacko\OneDrive\Documents\meWeekly_Core_unzipped\meWeekly_Core\meWeekly\Vid_React_tsc\weekly_vidplt\public\ffmpeg_Transformed_Videos/sample1080p@720.mp4  C:\Users\jacko\OneDrive\Documents\meWeekly_Core_unzipped\meWeekly_Core\meWeekly\Vid_React_tsc\weekly_vidplt\public\ffmpeg_Transformed_Videos/sample1080p@240.mp4  C:\Users\jacko\OneDrive\Documents\meWeekly_Core_unzipped\meWeekly_Core\meWeekly\Vid_React_tsc\weekly_vidplt\public\ffmpeg_Transformed_Videos/sample1080p@480.mp4

    // wthout video
    ffmpeg -y -i "input-file" -vn -map 0:a -c:a aac -b:a 128k "C:\Users\jacko\OneDrive\Documents\meWeekly_Core_unzipped\meWeekly_Core\meWeekly\Vid_React_tsc\weekly_vidplt\public\ffmpeg_Transformed_Videos\extracted_audio.m4a"


// Saved Videos:  Create ABR (bitrate dependent video resolutions)
ffmpeg -y -i "input-file" -filter_complex "[0:v]split=2[v0][v1];[v0]scale=1920:1080[v0out];[v1]scale=1280:720[v1out]" -map "[v0out]" -map 0:a -c:v:0 libx264 -b:v:0 2500k -map "[v1out]" -map 0:a -c:v:1 libx264 -b:v:1 1500k "output-directory\output_name@1080p.mp4" "output-directory\output_name@720p.mp4"

    // wthout audio
    ffmpeg -y -i "input-file" -an -filter_complex "[0:v]split=2[v0][v1];[v0]scale=1920:1080[v0out];[v1]scale=1280:720[v1out]" -map "[v0out]" -c:v:0 libx264 -b:v:0 2500k -map "[v1out]" -c:v:1 libx264 -b:v:1 1500k "output-directory\output_name@1080p.mp4" "output-directory\output_name@720p.mp4"

    // wthout video
    ffmpeg -y -i "input-file" -vn -map 0:a -c:a aac -b:a 128k "output-directory\output_name@audio_2.m4a"



// Audio checker (doesn't count package, could return value > 0  even when no audio exists)  @Returns [audio found: number > 0  /  audio not found: 0 ]
ffprobe -i "input-file" -show_entries format=nb_streams -select_streams a -v 0 -of compact=p=0:nk=1

// Audio Checker (actually counts the packages)  @Returns [audio found: number  /  audio not found: empty (void) ]
ffprobe -v error -select_streams a -count_packets -show_entries stream=nb_read_packets -of csv=p=0 "input-file"

// Mute checker (verify audio is audable)
ffmpeg -i "input-file" -af volumedetect -vn -f null -

*/