package org.wkd.RestService;

import org.json.JSONObject;
import org.wkd.Constants.AllLogTypes;
import org.wkd.CustomModules.HttpCallType;
import org.wkd.CustomModules.LogManagerWkd;
import org.wkd.I_Utility.E_LogLevels;
import org.wkd.RestService.Filters.AuthStamped;
import org.wkd.RestService.Responses.ABRrequest;
import org.wkd.ffmepg.ABRProcessor;
import org.wkd.ffmepg.ABRTasks;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.*;
import javax.ws.rs.container.AsyncResponse;
import javax.ws.rs.core.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.*;

@AuthStamped
@Path("gate/")
public class ABRResource {

    @POST
    @Path("hlssource")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response toHLSSource(ABRrequest reqBody, @Context HttpServletRequest req) throws NullPointerException, java.lang.InterruptedException, java.util.concurrent.ExecutionException{
        ArrayList<String> candidateList = reqBody.candidates;
        String baseDir = reqBody.base;
        System.out.println(req);

        CompletableFuture<Map<String, Object>> callableProcess = new CompletableFuture<>();
        ABRProcessor bitProcessor = new ABRProcessor();
        JSONObject resJSON = new JSONObject();

        try {
            String inputPath = "C:\\Users\\jacko\\OneDrive\\Documents\\meWeekly_Core_unzipped\\meWeekly_Core\\meWeekly\\Vid_React_tsc\\weekly_vidplt\\public\\sample1080p.mp4";
            String inputPath2 = "C:\\Users\\jacko\\OneDrive\\Documents\\meWeekly_Core_unzipped\\meWeekly_Core\\meWeekly\\Vid_React_tsc\\weekly_vidplt\\public\\ffmpegTestVideoWithAudio.mp4";
            String outputPath = "C:\\Users\\jacko\\OneDrive\\Documents\\meWeekly_Core_unzipped\\meWeekly_Core\\meWeekly\\Vid_React_tsc\\weekly_vidplt\\public\\ffmpeg_Transformed_Videos";
            ArrayList<Object[]> candidateObjs = new ArrayList<Object[]>();

            for(String name: candidateList){
                candidateObjs.add(new Object[] {baseDir + "\\" + name, outputPath, false, null});
            }

            if(!candidateObjs.isEmpty()){
                ABRTasks tasks = new ABRTasks(candidateObjs);
                ForkJoinPool taskPool = ForkJoinPool.commonPool();
                taskPool.invoke(tasks);
            }

            // callableProcess = bitProcessor.process(inputPath2, outputPath, false, null);
            // // callableProcess.join();
            // callableProcess.thenAccept(
            //         (Map<String, Object> done)->{
            //             System.out.println("DONEEEEEEEEEEEEEEEEEE");
            //         }
            // );
        }
        catch(Exception ex){
            String[] logMeta = {"ABRResource", "toHLSSource", "ABR API Error.", E_LogLevels.WARNING.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_APIError, logMeta);
        }

        if(callableProcess != null){
            resJSON = new JSONObject(new HashMap<String, String>(Map.of(
                    "done", String.format("%s, %s", LocalDateTime.now().getDayOfYear(), LocalDateTime.now().getHour()),
                    "primary levels", new JSONObject(bitProcessor.levels).toString()
            )));

            if(callableProcess.isDone()) {
                Map<String, Object> done = callableProcess.get();
                resJSON.put("processed", new JSONObject(done).toString());

                return Response.ok(resJSON.toString()).build();
            }
            else{
                resJSON.put("processed", "Process was awaited but process is either canceled or otherwise interrupted.");
                return Response.ok(resJSON.toString()).build();
            }
        }
        else {
            resJSON = new JSONObject(new HashMap<String, String>(Map.of(
                    "done", String.format("%s, %s", LocalDateTime.now().getDayOfYear(), LocalDateTime.now().getHour()),
                    "primary levels", new JSONObject(bitProcessor.levels).toString(),
                    "processed", "Process couldn't be created."
            )));

            return Response.ok(resJSON.toString()).build();
        }
    }
}
