/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.chat.sse.servlet;

import org.wkd.CustomModules.SqlConnectorWkd;
import org.wkd.I_Utility.HttpResponseConfig;
import static org.wkd.chat.sse.servlet.SSE_chat_servlet.responseHeaders;
import static org.wkd.chat.sse.servlet.SSE_chat_servlet.see_chat_logger;
import static org.wkd.chat.sse.servlet.SSE_chat_servlet.selfEndPoint;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import javax.servlet.ServletResponse;
import org.json.JSONObject;

/**
 *
 * @author jacko
 * @param <I>
 */
public class UserAnnouncementNotification<I> implements HttpResponseConfig{
    
    private I userIdentifier = null;
    protected static final String[] responseHeaders = {"Access-Control-Allow-Origin", "Access-Control-Allow-Credentials", "Access-Control-Allow-Methods", "Access-Control-Max-Age", "Access-Control-Allow-Headers", "Connection", "Keep-Alive"};
    
    public UserAnnouncementNotification(I userIdentifierPassed){
        this.userIdentifier = userIdentifierPassed;
    }
    
    @Override
    public HttpServletResponse ConfigHttpResponseHeader(ServletResponse servletResp, HttpServletResponse httpResponse, HttpServletRequest httpRequest) {
        HttpServletResponse passedResp = httpResponse != null ? httpResponse : (HttpServletResponse) servletResp;

        if (passedResp.getHeaderNames().contains(responseHeaders[0])) {
            passedResp.setHeader(responseHeaders[0], httpRequest.getHeader("origin"));
        } else {
            passedResp.setHeader(responseHeaders[0], httpRequest.getHeader("origin"));
        }

        passedResp.setHeader(responseHeaders[1], "true");
        passedResp.setHeader(responseHeaders[2], "POST, GET, OPTIONS, DELETE");
        passedResp.setHeader(responseHeaders[3], "3000");
        passedResp.setHeader(responseHeaders[4], "*");
        passedResp.setHeader(responseHeaders[5], "Keep-Alive");

        return passedResp;
    }
    
    public void byLineChecker(String optinal){
        System.err.println(String.format("/Get'up Outterhrrr/ ID >| %s", optinal));
    }
    
    public HashMap prepAnnouncementData(JSONObject decodedBody, HttpServletRequest Req, HttpServletResponse Resp, ConcurrentSkipListSet<Integer> endPointsTracker, CopyOnWriteArrayList<HashMap<String, Object>> endpointsWithAnnouncment, HashMap<String, CopyOnWriteArrayList<HashMap<String, String>>> eventListener){
        HashMap resultConfirmation = new HashMap(Map.of("outcome", ""));
        
        try{
            int idConvert = Integer.parseInt(this.userIdentifier.toString());
            System.out.println("\n \t *********  THIS IS FOR USER ID ::  " + idConvert + "  ************* /n /n");
            Boolean notifyUser = false;
            // Collections.sort(endPointsTracker);            
            
            if (!endPointsTracker.isEmpty()) {
                
                if (decodedBody.get("isConfirmed").equals("0")) {
                    int idConvertIndex = Collections.binarySearch(new CopyOnWriteArrayList(endPointsTracker), idConvert);
                    Boolean isAlreadyCommited = false;
                    if (idConvertIndex > 0) {
                        isAlreadyCommited = true;
                    }
                    resultConfirmation.put("alreadyCommitted", isAlreadyCommited ? 1 : 0);
                    
                    if (!isAlreadyCommited & !endPointsTracker.contains(idConvert)) {
                        resultConfirmation.put("confirm", "positive");
                        resultConfirmation.replace("outcome", "successful");
                    }                    
                } 
                else if (decodedBody.get("isConfirmed").equals("userEgress")) {
                    endPointsTracker.remove(idConvert);

                    resultConfirmation.put("alreadyCommitted", 1);
                    resultConfirmation.put("confirm", "user_exit_ack");
                    resultConfirmation.replace("outcome", "successful");
                } 
                else if (decodedBody.get("isConfirmed").equals("1")) {
                    resultConfirmation.put("alreadyCommitted", 1);
                    resultConfirmation.put("confirm", "positive");
                    resultConfirmation.replace("outcome", "successful");
                }
            } 
            else {
                endPointsTracker.add(idConvert);
                resultConfirmation.put("alreadyCommitted", 0);
                resultConfirmation.put("confirm", "positive");
                resultConfirmation.replace("outcome", "successful");
            }
            
            if (!endpointsWithAnnouncment.isEmpty()) {
                System.out.println("\n \n \n \n \t \t ~~~~~~~~~~~~~   HERE  HERE  HERE  HERE  HERE  HERE  HERE  HERE  HERE HERE  HERE  HERE  \n " + endpointsWithAnnouncment.size() + "\n \t \t "+ Arrays.toString(endpointsWithAnnouncment.toArray()) + "\n \n");
                // List<Integer> removableAnnouncementIndexs = new ArrayList();
                List<HashMap<String, Object>> removableAnnouncements = new ArrayList();
                for (HashMap<String, Object> targetIdMap : endpointsWithAnnouncment) {
                    
                     String currentTargetId = new ArrayList(targetIdMap.keySet()).get(0).toString().trim();
                    if (targetIdMap.containsKey(decodedBody.get("caller").toString().trim())) {
                        notifyUser = true;
                        int announcementIndex = endpointsWithAnnouncment.indexOf(targetIdMap);
                        JSONObject usersPendingAnnouncement = (JSONObject)targetIdMap.get(currentTargetId);
                        ArrayList<String> unopendAnnouncementNames = new ArrayList();
                        ArrayList<JSONObject> unopendAnnouncements = new ArrayList();
                        
                        for(String announcementName : usersPendingAnnouncement.keySet()){
                            //System.out.println("\n \t announcementName :  " + announcementName);
                            JSONObject announcementJSON = (JSONObject)usersPendingAnnouncement.get(announcementName);
                            //announcementJSON.keySet().forEach((x)-> System.out.println("\n \t announcementJSON key :  " + x + "\n \t is ann unopend :  " + (announcementJSON.get("state").toString().equalsIgnoreCase("unopend")) + " \t state value :  " + announcementJSON.get("state")));
                            if(announcementJSON.get("state").toString().equalsIgnoreCase("unopened")){
                                unopendAnnouncementNames.add(announcementName);
                                unopendAnnouncements.add(announcementJSON);
                            }
                        }
                        resultConfirmation = this.notifyUser(usersPendingAnnouncement, unopendAnnouncementNames, unopendAnnouncements, Req, Resp);
                        resultConfirmation.put("timeSent", new Date());
                        System.out.println("\n \t notify user result :::    " + new JSONObject(resultConfirmation).toString() + "\n");
                        if(resultConfirmation.get("outcome").toString().equalsIgnoreCase("successful") & !unopendAnnouncements.isEmpty()){
                            endpointsWithAnnouncment.remove(announcementIndex);
                            removableAnnouncements.add(targetIdMap);
                            // removableAnnouncementIndexs.add(announcementIndex);
                        }
                        
                        break;
                    }
                }
                resultConfirmation.put("removableAnnouncements", removableAnnouncements);
                // resultConfirmation.put("removableIndexes", removableAnnouncementIndexs);
            }

            if(!notifyUser){
                //System.out.println(String.format("#387 BEFORE http response all logged in id.....  %s. \n if any announcments for which ids......   %s", layoutSSEendpointIDtracker, endpointWithAnnouncement));
                resultConfirmation.replace("outcome", "successful");
                resultConfirmation.put("SSEtype", "store_announcement");
                resultConfirmation.put("responseType", "ping");
                resultConfirmation.put("timeSent", new Date());
            } 
            
        }
        catch(Exception ex){
           see_chat_logger.log(Level.SEVERE, "layout SSE hasn't been properly configured. This is an IOexception @SSE_chat_servlet.java."); 
        }
        
        return resultConfirmation;
    }
    
    public HashMap notifyUser(JSONObject userPendingAnnouncments, ArrayList<String> unopenedAnnouncementSysName, ArrayList<JSONObject> userUnopendAnnouncments, HttpServletRequest Req, HttpServletResponse Resp){
        HashMap success = new HashMap(Map.of("outcome", ""));
        try{ 
            System.out.println("@userAnn ~  starting pending announcment string \n \t announcment names :  " + unopenedAnnouncementSysName.size() + " \t  announcment :   " + userUnopendAnnouncments.size());
            if(!unopenedAnnouncementSysName.isEmpty() & !userUnopendAnnouncments.isEmpty()){
                success.put("unopendAnnouncements", userUnopendAnnouncments);
                success.put("responseType", "notifyUser");
                success.put("SSEtype", "store_announcement");
                success.replace("outcome", "successful");
            }
            /*
            SqlConnectorWkd cursor = new SqlConnectorWkd();
            ResultSet announcementObj = cursor.simplePull(String.format("SELECT pending_announcements FROM user_managment_yourCircle WHERE \"UID_id\" = %s LIMIT 1;", userIdentifier), Boolean.TRUE, Boolean.FALSE);
            ArrayList unopendAnnouncements = new ArrayList();
            while(announcementObj.next()){
                String announceJsonString = announcementObj.getString("pending_announcements");
                System.out.println("@userAnn ~  starting pending announcment string   " + announceJsonString);
                JSONObject announceJSON = new JSONObject(announceJsonString);
                System.out.println("@userAnn ~  starting pending announcment JSON   " + announceJsonString);
                for(String unopendSysName : announceJSON.keySet()){
                    JSONObject eachAnnouncementValue = new JSONObject(announceJSON.get(unopendSysName));
                    System.out.println("@userAnn ~  starting pending each announcment   " + eachAnnouncementValue);
                    if(eachAnnouncementValue.get("state").equals("unopened")){
                        System.out.println("@userAnn ~  starting pending announcment UNOPEND   " + new HashMap().put(unopendSysName, eachAnnouncementValue));
                        unopendAnnouncements.add(new HashMap().put(unopendSysName, eachAnnouncementValue));
                    }
                }
            }
         
            success.put("outcome", "successful");
            success.put("result", unopendAnnouncements);
            success.put("for_user", this.userIdentifier);
            //announcementObj[0];    
          */
        }
        catch(Exception ex){
            success.put("outcome", "fail");
            success.put("for_user", this.userIdentifier);
            ex.printStackTrace();
        }
        /*finally{
            try{
                JSONObject announcementJSON = new JSONObject(success);
                PrintWriter out = resp.getWriter();
                out.append(announcementJSON.toString());
                out.flush();
            }
            catch(IOException ex){
                ex.printStackTrace();
            }
        }
        */
        return success;
    }
}
