package org.wkd.ffmepg;

import org.wkd.Constants.AllLogTypes;
import org.wkd.Constants.WkdStreamDefinition;
import org.wkd.CustomModules.LogManagerWkd;
import org.wkd.I_Utility.E_LogLevels;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RecursiveTask;

public class ABRTasks extends RecursiveTask {
    private int batchLimit = 6;
    public ArrayList<Object[]> candidates = new ArrayList<Object[]>();
    public ArrayList<CompletableFuture<Map<String, Object>>> activeProcessors = new ArrayList<CompletableFuture<Map<String, Object>>>();
    private Queue<ArrayList<Object[]>> resevor = new LinkedBlockingQueue<ArrayList<Object[]>>();

    public ABRTasks(ArrayList<Object[]> candidatesList){
        candidates = candidatesList;
    }

    @Override
    public Object compute(){
        try {
            if (!candidates.isEmpty()) {
                if (candidates.size() <= batchLimit) {
                    resetActiveProcessors(candidates);
                    CompletableFuture<?> allFutures = CompletableFuture.allOf(activeProcessors.toArray(new CompletableFuture[0]));
                }
                else{
                    double groups = Math.floor(candidates.size() / (double)batchLimit);
                    int ungrouped = (int)(candidates.size() - (batchLimit * groups));
                    ArrayList<Object[]> firstBatch = new ArrayList<Object[]>(candidates.subList(0, batchLimit));
                    ArrayList<Object[]> lastBatch = ungrouped > 0 ? new ArrayList<Object[]>(candidates.subList((candidates.size() - ungrouped), candidates.size())) : null;

                    int startingInx = batchLimit;
                    for(int i = 0; i < (groups - 1); i++){
                        resevor.add(new ArrayList<Object[]>(candidates.subList(startingInx, startingInx + batchLimit)));
                        startingInx += batchLimit;
                    }
                    if(lastBatch != null && !lastBatch.isEmpty()) resevor.add(lastBatch);

                    resetActiveProcessors(firstBatch);

                    CompletableFuture<?> allFutures = CompletableFuture.allOf(activeProcessors.toArray(new CompletableFuture[0]));

                    allFutures.thenApply((done)->{
                        if(!resevor.isEmpty()){
                            CompletableFuture<?> allQeueFutures = null;
                            do{
                                try {
                                    resetActiveProcessors(resevor.poll());
                                    allQeueFutures = CompletableFuture.allOf(activeProcessors.toArray(new CompletableFuture[0]));
                                }
                                catch (Exception e) {
                                }
                            }
                            while(!resevor.isEmpty());
                        }
                        return true;
                    });
                }
                return true;
            }
            else return false;
        }
        catch(Exception ex){
            String[] logMeta = {this.getClass().getName(), "compute", "Error when executing ABRTask POJO in ForkJoinPool.", E_LogLevels.SEVERE.toString()};
            LogManagerWkd.createLogRecordFromException(ex, AllLogTypes.ABR_ProcessError, logMeta);
            return null;
        }
    }

    private void resetActiveProcessors(ArrayList<Object[]> rawCandidates) throws ClassNotFoundException, NoSuchMethodException {

        if(!activeProcessors.isEmpty())
            activeProcessors = new ArrayList<CompletableFuture<Map<String, Object>>>();

        for (Object[] candidate : rawCandidates) {
            String inputPath = (String) candidate[0];
            String outputPath = (String) candidate[1];
            boolean isStream = (boolean) candidate[2];
            WkdStreamDefinition defType = candidate[3] != null ? (WkdStreamDefinition) candidate[3] : null;

            ABRProcessor psr = new ABRProcessor();
            activeProcessors.add(psr.process(inputPath, outputPath, isStream, defType));
        }
    }
}
