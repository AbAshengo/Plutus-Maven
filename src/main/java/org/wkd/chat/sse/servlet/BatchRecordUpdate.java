/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.chat.sse.servlet;

import org.wkd.CustomModules.MongoConnectorWkd;
import org.wkd.CustomModules.SQLFuncConstructor;
import org.wkd.CustomModules.SqlConnectorWkd;
import java.sql.SQLException;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bson.Document;
import org.json.JSONObject;

/**
 *
 * @author jacko
 */
public class BatchRecordUpdate {
    
    protected static SqlConnectorWkd cursor = null;
    
    public BatchRecordUpdate(SqlConnectorWkd cursorPass){
        cursor = cursorPass;
    }
    
    public void byLineChecker(String optinal){
        System.err.println(String.format("/Get'up Outterhrrr/ ID >| %s", optinal));
    }
    
    public <T, F> JSONObject recordCrawler(String transactionType, String table, ArrayList<T> recordSelectors, String query, String startingValue, String updatedField, F updateToValue, HashMap<String, Object> kwargs){
        //System.out.println(String.format("\t PASSED PARAMS  table =>  %s   recordSelectors => %s    query => %s  startingValue => %s \n \t updatedField => %s    updateToValue => %s ", table, recordSelectors.size(), query, startingValue, updatedField, updateToValue.toString()));
        int updateSize = 0;
        JSONObject objDBresponse = new JSONObject();
        var objDBInput = new JSONObject(updateToValue);
        
        try{
            if(transactionType.trim().equalsIgnoreCase("announcement_update") && table.equalsIgnoreCase("*") == false & startingValue != null & updatedField != null){
                String AnnouncementUniqueName = kwargs.keySet().contains("announcementUniqueName") ? "'" + String.valueOf(kwargs.get("announcementUniqueName")).trim() + "'" : null;
                if(AnnouncementUniqueName != null){
                    
                    SQLFuncConstructor objSqlFunc = new SQLFuncConstructor();

                    ArrayList<String> recordSelectorsString = new ArrayList();
                    recordSelectors.forEach(x -> recordSelectorsString.add(x.toString()));
                    objDBInput = (JSONObject)updateToValue;
                    
                    // COMPOSE SQL STATEMENT FOR DB FUNCTION CALL
                    String composedSQLStatement = objSqlFunc.forUpdateAnnouncementTargets(recordSelectorsString, objDBInput);
                    System.out.println("\n \n \t sql function call string ::     " + composedSQLStatement + "\n ");
                    
                    ResultSet procedureResponse = cursor.callFunction(composedSQLStatement);
                    while(procedureResponse.next()){
                        String strProcedureResponse = procedureResponse.getString("update_announcement_target_users_data");
                        objDBresponse = new JSONObject(strProcedureResponse);
                        
                        String objDBInputKey = objDBInput.keySet().toArray()[0].toString();
                        JSONObject objDBInputValue = objDBInput.getJSONObject(objDBInputKey);
                        objDBInputValue = new JSONObject((objDBInputValue.get("core").toString()).replaceAll("'", ""));
                        //objDBInputValue = (JSONObject)objDBInputValue.getJSONObject("meta");
                        /* if(objDBInputValue.getJSONObject("meta").getBoolean("scheduled"))
                            System.out.println("\n \t Push me against the window. ..  " + objDBInputValue.toString() + "    meta \n \t " + objDBInputValue.getJSONObject("meta").toString() + " \t " + objDBInputValue.getString("sysName"));
                        */
                        
                        if(objDBInputValue.getJSONObject("meta").getBoolean("scheduled")){
                            MongoConnectorWkd mongoDB = new MongoConnectorWkd();
                            mongoDB.verifyTransactionSuccess = true;
                            HashMap<String, Object> newAnnouncementSchedule = new HashMap();
                            HashMap<String, Object> newAnnouncementScheduleSupportingData = new HashMap();
                            newAnnouncementScheduleSupportingData.put("Announcement", objDBInput.toString());
                            
                            newAnnouncementSchedule.put("service", "cStoreService");
                            newAnnouncementSchedule.put("time", LocalDateTime.now().toString());
                            newAnnouncementSchedule.put("action", "storeAnnouncement");
                            newAnnouncementSchedule.put("targets", recordSelectorsString);
                            newAnnouncementSchedule.put("supportingData", newAnnouncementScheduleSupportingData);
                            if(objDBInputValue.toMap().containsKey("sysName"))
                                newAnnouncementSchedule.put("sys_name", objDBInputValue.getString("sysName"));
                             
                            Document criteria = new Document();
                            criteria.putIfAbsent("service", "cStoreService");
                            criteria.putIfAbsent("targets", recordSelectorsString);
                            if(objDBInputValue.toMap().containsKey("sysName"))
                                criteria.putIfAbsent("sys_name", objDBInputValue.getString("sysName"));
                            
                            JSONObject mongoPullObj = CompletableFuture.supplyAsync(()-> mongoDB.pullDoc("schedulerwarehouses", criteria)).join();
                            System.out.println("\n \t \t \t \t mongoPullObj  ...  " + mongoPullObj.toString());
                            if(mongoPullObj.isEmpty()){
                                CompletableFuture<JSONObject> insertResults = CompletableFuture.supplyAsync(()->
                                    mongoDB.pushDoc("schedulerwarehouses", new ArrayList(Arrays.asList(newAnnouncementSchedule))));
                                    insertResults.thenAccept(res->{
                                        System.out.println("\n ######## insertResults count    " + res.keySet().size() + "\n");
                                    });
                                    
                                objDBresponse.append("scheduled", objDBInputValue.getJSONObject("meta").getBoolean("scheduled"));
                                objDBresponse.append("scheduleData", objDBInputValue.getJSONObject("meta").get("scheduleData"));
                            }
                        }                        
                    }
                    
                }
            }
            else{
                ArrayList<String> sqlArrayForEmpty = new ArrayList<>();
                ArrayList<JSONObject> sqlArrayFilledSelect = new ArrayList<>();
                JSONObject updateValue = new JSONObject(updateToValue.toString());
                String updateToValueParsed = updateToValue.toString();
                for (T turn : recordSelectors) {

                    if (table.equalsIgnoreCase("*") == false & startingValue != null & updatedField != null) {
                        if (table.trim().equalsIgnoreCase("user_managment_yourCircle")) {
                            System.out.println("\t Query being called :   " + String.format(startingValue, turn));
                            ResultSet ifStartingValue = cursor.simplePull(String.format(startingValue, turn), Boolean.TRUE, Boolean.TRUE);
                            while (ifStartingValue.next()) {
                                JSONObject savedJSON = new JSONObject(ifStartingValue.getString(updatedField));
                                ArrayList savedJSONkeyString = new ArrayList();
                                savedJSON.toMap().keySet().forEach((x) -> savedJSONkeyString.add(x.toString()));
                                if (!savedJSONkeyString.isEmpty()) {
                                    savedJSON.put("id", turn);
                                    sqlArrayFilledSelect.add(savedJSON);
                                } else {
                                    sqlArrayForEmpty.add(String.format(query, updateToValueParsed, turn));
                                }
                            }
                        }
                    } else if (table.equalsIgnoreCase("*") | startingValue != null | updatedField != null) {
                        query = String.format(query, updateToValueParsed, turn);
                        updateSize += cursor.simpleUpdate(query);
                    }
                }

                if (!sqlArrayForEmpty.isEmpty()) {
                    int[] sqls = cursor.batchExecute(sqlArrayForEmpty);
                    updateSize += sqls.length;
                    //System.out.println("batch execu ::    " + Arrays.toString(sqls));
                }

                if (!sqlArrayFilledSelect.isEmpty()) {
                    int[] sqls = cursor.batchExecuteSelectUpdateAnnouncment(sqlArrayFilledSelect, updateValue);
                    updateSize += sqls.length;
                    //System.out.println("batch execu (fields with already filled JSON data) ::    " + Arrays.toString(sqls));

                }
            }

                        
        }
        catch(Exception ex){//SQLException ex){
            ex.printStackTrace();
        }
                
        return objDBresponse;
    }
    
    public <T, F> JSONObject asyncRecordUpdator(String transactionType, ArrayList<T> recordSelectors, String query, F updateToValue, HashMap<String, Object> kwargs){
        JSONObject updateCount = new JSONObject();
        try{
            /*  // ASYNC VERSION OF :  this.recordCrawler(recordSelectors, query, updateToValue);  */
                                                                                        //String table, ArrayList<T> recordSelectors, String query, String startingValue, String updatedField, F updateToValue){
            String targetTable = "user_managment_yourCircle";
            String startingValue = "";
            updateCount = this.recordCrawler(transactionType, targetTable, recordSelectors, query, startingValue, "pending_announcements", updateToValue, kwargs);
            for (String ky : updateCount.keySet()) {
                System.out.println("\n <> asyncRecordUpdator  --------   asyncRecordUpdator   key :  " + ky + "\t val :  " + updateCount.get(ky));
            }  
            
            /*
            CompletableFuture<HashMap<String, Object>> task = CompletableFuture.supplyAsync(() -> this.recordCrawler(transactionType, targetTable, recordSelectors, query, startingValue, "pending_announcements", updateToValue, kwargs));
            if(task.isDone())
                updateCount = task.get(); 
            for (String ky : updateCount.keySet()) {
                System.out.println("\n asyncRecordUpdator  --------   asyncRecordUpdator   key :  " + ky + "\t val :  " + updateCount.get(ky).toString());
            }
            System.out.println(String.format("\t query passed :  %s \t updateToValue :  %s", query, updateToValue.toString()));
            for(Object sel : recordSelectors){
                System.out.println(String.format("\t record selector :  %s", sel.toString()));
            }*/
            // String table, ArrayList<T> recordSelectors, String query, String startingValue, String updatedField, F updateToValue
            //updateCount = this.recordCrawler("user_managment_yourCircle", recordSelectors, query, "select pending_announcements from user_managment_yourCircle where \"UID_id\" = %s limit 1;", "pending_announcements", updateToValue);
        }
        catch(Exception ex){
                ex.printStackTrace();
        }
        
        return updateCount;
    }    
    
    public <S, F> JSONObject storeAnnouncementDispenser(String ownerID, List<S> allTargets, String announcementName, F updateToValue){         
        ArrayList circlers = new ArrayList();
        Integer recordsAffected = null;
        JSONObject affectedDetail = new JSONObject();
        try{
            // pulling circle members info
            ResultSet circleMem = cursor.simplePull(String.format("SELECT inner_most_circle_str_array, outer_circle_str_array, inner_circle_str_array, tracers_str_array from user_managment_yourcircle WHERE \"UID_id\" = %s LIMIT 1;", ownerID), Boolean.TRUE,Boolean.TRUE);
            
            while (circleMem.next()) {
                for (S group : allTargets) {
                    System.out.println("\t store announcement BEING CALLED  <=>> " + group.toString());
                    switch (group.toString()) {
                        case "inner_most" -> {
                            Arrays.asList(circleMem.getString("inner_most_circle_str_array").split(",")).forEach((x) -> circlers.add(Integer.valueOf(x)));
                            System.out.println("inner most circle adds \t" + Arrays.toString(circleMem.getString("inner_most_circle_str_array").split(",")));
                        }
                        case "inner" -> {
                            Arrays.asList(circleMem.getString("inner_circle_str_array").split(",")).forEach((x) -> circlers.add(Integer.valueOf(x)));
                            System.out.println("inner circle adds \t" + Arrays.toString(circleMem.getString("inner_circle_str_array").split(",")));
                        }
                        case "outer" -> {
                            Arrays.asList(circleMem.getString("outer_circle_str_array").split(",")).forEach((x) -> circlers.add(Integer.valueOf(x)));
                            System.out.println("outer circle adds \t" + Arrays.toString(circleMem.getString("outer_circle_str_array").split(",")));
                        }
                        case "tracing" -> {
                            Arrays.asList(circleMem.getString("tracers_str_array").split(",")).forEach((x) -> circlers.add(Integer.valueOf(x)));
                        }
                    }
                }
            }
            HashMap<String, Object> miscData = new HashMap<>();
            miscData.put("announcementUniqueName", announcementName);
            affectedDetail = this.asyncRecordUpdator("announcement_update", circlers, "UPDATE user_managment_yourcircle set pending_announcements = %s WHERE \"UID_id\" = %s;", updateToValue, miscData);
        }
        catch(SQLException ex){
            ex.printStackTrace();
        }
      
        affectedDetail.put("affectedUserIds", circlers);
        // System.out.println(affectedDetail);
        return affectedDetail;
    }
}
