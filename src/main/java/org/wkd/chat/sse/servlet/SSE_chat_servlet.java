package org.wkd.chat.sse.servlet;

import org.wkd.Constants.ResponseStatus;
import org.wkd.CustomModules.SqlConnectorWkd;
import org.wkd.I_Utility.HttpResponseConfig;
import org.wkd.undertaker.Shared.Constants.AllLogTypes;
import org.wkd.undertaker.Shared.I_Utility.E_LogLevels;
import org.wkd.undertaker.Shared.I_Utility.E_ServiceList;
import org.wkd.undertaker.Shared.common.LogManagerWkd;
import org.wkd.undertaker.undertaker.Undertaker;
import javax.servlet.AsyncContext;
import java.lang.reflect.Method;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.io.IOException;
import java.io.PrintWriter;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.regex.Pattern;
import org.json.JSONObject;
 
/**
 *
 * @author jacko
 */
@WebServlet(urlPatterns = "/SSE_chat_servlet", asyncSupported = true)
public class SSE_chat_servlet extends HttpServlet implements Executor, Runnable, HttpResponseConfig{

    protected volatile CopyOnWriteArrayList<Integer> layoutSSEendpointIDtracker = new CopyOnWriteArrayList<>();
    public volatile CopyOnWriteArrayList<HashMap<String, Object>> endpointWithAnnouncement = new CopyOnWriteArrayList();
    public volatile ConcurrentNavigableMap<String, HashMap<String, Object>> endpointWithAnnouncement_map = new ConcurrentSkipListMap();
    protected volatile HashMap<String, CopyOnWriteArrayList<HashMap<String, String>>> eventListener = new HashMap<>();
    protected volatile ArrayList<Integer> endpointAIMs = new ArrayList<>();
    protected volatile ConcurrentSkipListSet<Integer> endpointAIMSet = new ConcurrentSkipListSet();
    protected volatile ArrayList<String> waiter = new ArrayList<>();
    public static final Logger see_chat_logger = Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);
    protected static final String[] responseHeaders = {"Access-Control-Allow-Origin", "Access-Control-Allow-Credentials", "Access-Control-Allow-Methods", "Access-Control-Max-Age", "Access-Control-Allow-Headers", "Connection", "Keep-Alive"};
    protected final ReentrantReadWriteLock injectionLock = new ReentrantReadWriteLock();
    protected static String selfEndPoint = "";
    private Undertaker.deskClass undertakerMonitering;

    public static void main(String[] args){
        for(Method mName: HttpServlet.class.getDeclaredMethods())
            System.out.println(mName.getName());
    }
    
    @Override
    public void execute(Runnable rbl) {
        rbl.run();
    }

    @Override
    public void run() {
    }
    
    @Override
    public HttpServletResponse ConfigHttpResponseHeader(ServletResponse servletResp, HttpServletResponse httpResponse, HttpServletRequest httpRequest){
        //  this.ConfigHttpResponseHeader(null, Resp, Req);
        HttpServletResponse passedResp = httpResponse != null ? httpResponse : (HttpServletResponse)servletResp;  
        
        passedResp.reset();
        
        if (passedResp.getHeaderNames().contains(responseHeaders[0])) {
            passedResp.setHeader(responseHeaders[0], "same-origin");
        } else {
            passedResp.setHeader(responseHeaders[0], "same-origin");
        }

        passedResp.setHeader(responseHeaders[1], "true");
        passedResp.setHeader(responseHeaders[2], "POST, GET, OPTIONS, DELETE");
        passedResp.setHeader(responseHeaders[3], "3000");
        passedResp.setHeader(responseHeaders[4], "*");
        passedResp.setHeader(responseHeaders[5], "Keep-Alive");        
        
        return passedResp;
    }

    
    @Override
    public void doOptions(HttpServletRequest Req, HttpServletResponse Resp) throws IOException {
// {"Access-Control-Allow-Origin", "Access-Control-Allow-Credentials", "Access-Control-Allow-Methods", "Access-Control-Max-Age", "Access-Control-Allow-Headers", "Connection", "Keep-Alive"};
        System.out.println("><><><><><><><><><><><><><><><><> OPTIONS  | OPTIONS  |  OPTIONS  <><><><><><><><><><><><><><><><><>< \n");
        Resp.setHeader(responseHeaders[0], "*");
        Resp.setHeader(responseHeaders[1], "true");
        Resp.setHeader(responseHeaders[2], "POST, GET, OPTIONS");
        Resp.setHeader(responseHeaders[3], "3000");
        Resp.setHeader(responseHeaders[4], "*");
        Resp.setHeader(responseHeaders[5], "Keep-Alive");
        
        Resp.getWriter().write("");
    }
    
    public void byLineChecker(String optinal){
        System.err.println(String.format("/Get'up Outterhrrr/ ID >| %s", optinal));
    }
    
    private String setMyAddress() {
        SqlConnectorWkd getMyAddress = new SqlConnectorWkd();
        try {
            if(selfEndPoint.equals("")){
                ResultSet selfEndPointResult = getMyAddress.simplePull("SELECT * FROM learning_urisdispenser WHERE name = 'Chat_SSE_Injector' LIMIT 1", Boolean.TRUE, Boolean.FALSE);
                selfEndPointResult.first();
                selfEndPoint = String.valueOf(selfEndPointResult.getString("URI"));
            }
        } catch (SQLException sqlEx) {
            see_chat_logger.log(Level.WARNING, "chat Server sent event address coudn't be pulled from learning database. @SSE_servlet_chat_handler class.");
            sqlEx.printStackTrace();
        }

        return selfEndPoint;
    }

    protected void processRequest(HttpServletRequest Req, HttpServletResponse Resp)
            throws ServletException, IOException {
        System.err.println(">>> ProcessRequest");
        System.err.println(">>> METHOD " + Req.getMethod());

    }
    
    

    protected Runnable inboundNewHttpRequestSorter(HttpServletRequest req, HttpServletResponse resp, String timityPassValue) {
        String sseCollectionCycleGlobal = "";
        try {
            injectionLock.writeLock().lockInterruptibly();

            String sseCollectionCycle = "";
            if (eventListener.isEmpty()) {
                sseCollectionCycle = "sseCC-" + String.valueOf(eventListener.size());
            } 
            else {
                String lastKeyName = eventListener.keySet().toArray()[eventListener.keySet().size() - 1].toString();
                if (eventListener.keySet().contains(lastKeyName)) {
                    if (eventListener.get(lastKeyName).size() < 120) {
                        sseCollectionCycle = lastKeyName;
                    } 
                    else {
                        sseCollectionCycle = "sseCC-" + String.valueOf(eventListener.size() + 1);
                    }
                } 
                else {
                    sseCollectionCycle = "sseCC-" + String.valueOf(eventListener.size());
                }
            }
            sseCollectionCycleGlobal = sseCollectionCycle;

            // sort endpointAIM array for easy searching 
            // Collections.sort(this.endpointAIMs);
            
            if (timityPassValue.equals("1")) {
                CopyOnWriteArrayList<HashMap<String, String>> respObjCollection = new CopyOnWriteArrayList<>();
                HashMap<String, String> idRespPair = new HashMap<>();
                String servletCsrfToken = req.getParameter("servlet_csrf_token").trim();
                idRespPair.put(req.getParameter("endpointAIM").trim(), servletCsrfToken);
                if (eventListener.isEmpty()) {
                    //System.out.println("EventListner is Empty" + "   isEmpty() returns :  " + eventListener.isEmpty());
                    //System.out.println();
                    respObjCollection.add(idRespPair);
                    eventListener.put(sseCollectionCycle, respObjCollection);
                    this.endpointAIMSet.add(Integer.valueOf(req.getParameter("endpointAIM").trim()));
                } 
                else {
                    if (eventListener.get(sseCollectionCycle).isEmpty()) {
                        //System.out.println("EventListner first key value(" + sseCollectionCycle + ") is Empty" + "   isEmpty() on eventListener returns :  " + eventListener.isEmpty() + "     isEmpty() on the first key(" + sseCollectionCycle + ") returns :  " + eventListener.get(sseCollectionCycle).isEmpty());
                        //System.out.println();
                        respObjCollection.add(idRespPair);
                        eventListener.replace(sseCollectionCycle, respObjCollection);
                        this.endpointAIMSet.add(Integer.valueOf(req.getParameter("endpointAIM").trim()));
                        
                    } 
                    else if (!eventListener.get(sseCollectionCycle).isEmpty() & eventListener.get(sseCollectionCycle).size() <= 120) {
                        // loop through all connected AIMs from "endpointAIMs" array verify if incoming AIM has alerady committed 
                        if (!this.endpointAIMSet.contains(Integer.valueOf(req.getParameter("endpointAIM").trim()))) {
                            eventListener.get(sseCollectionCycle).add(idRespPair);
                            this.endpointAIMSet.add(Integer.valueOf(req.getParameter("endpointAIM")));
                        }
                        else if(this.endpointAIMSet.contains(Integer.valueOf(req.getParameter("endpointAIM").trim()))) {
                            for(HashMap<String, String> userTokenSet : eventListener.get(sseCollectionCycle)){
                                if(userTokenSet.keySet().toArray()[0].toString().trim().equals(req.getParameter("endpointAIM").trim()) & !userTokenSet.values().toArray()[0].toString().trim().equals(req.getParameter("servlet_csrf_token").trim())){
                                    eventListener.get(sseCollectionCycle).remove(eventListener.get(sseCollectionCycle).indexOf(userTokenSet));
                                    eventListener.get(sseCollectionCycle).add(idRespPair);
                                }
                            }                        
                        }

                    } 
                    else if (!eventListener.get(sseCollectionCycle).isEmpty() & eventListener.get(sseCollectionCycle).size() > 120) {
                        String newSSECollectionCycle = "sseCC-" + String.valueOf(eventListener.size());
                        if(this.endpointAIMSet.contains(Integer.valueOf(req.getParameter("endpointAIM").trim()))) {
                            for(HashMap<String, String> userTokenSet : eventListener.get(sseCollectionCycle)){
                                if(userTokenSet.keySet().toArray()[0].toString().trim().equals(req.getParameter("endpointAIM").trim()) & !userTokenSet.values().toArray()[0].toString().trim().equals(req.getParameter("servlet_csrf_token").trim())){
                                    eventListener.get(sseCollectionCycle).remove(eventListener.get(sseCollectionCycle).indexOf(userTokenSet));
                                    eventListener.get(sseCollectionCycle).add(idRespPair);
                                }
                            }                        
                        }
                        else{
                            if (!this.endpointAIMSet.contains(Integer.valueOf(req.getParameter("endpointAIM").trim()))) {
                                eventListener.put(newSSECollectionCycle, respObjCollection);
                                eventListener.get(newSSECollectionCycle).add(idRespPair);
                                this.endpointAIMSet.add(Integer.valueOf(req.getParameter("endpointAIM")));
                            }
                        }
                        
                    }
                }
            }
            
            HashMap<String, String> respMapFormat = new HashMap<>();
            respMapFormat.put("FLG", "ACK");
            respMapFormat.put("cycle", sseCollectionCycle);
            respMapFormat.put("owner", req.getParameter("endpointAIM"));
            respMapFormat.put("time", new Date().toString());
            JSONObject ackFig = new JSONObject(respMapFormat);
            PrintWriter out = resp.getWriter();

            resp.setContentType("application/json");
            if (resp.getHeaderNames().contains(responseHeaders[0])) {
                resp.setHeader(responseHeaders[0], req.getHeader("Origin"));
            } else {
                resp.addHeader(responseHeaders[0], req.getHeader("Origin"));
            }

            resp.addHeader(responseHeaders[1], "true");
            resp.addHeader(responseHeaders[2], "POST, GET, OPTIONS, DELETE");
            resp.addHeader(responseHeaders[3], "3000");
            resp.addHeader(responseHeaders[4], "Content-Type, Accept, X-Requested-With, remember-me");
            resp.addHeader(responseHeaders[5], "Keep-Alive");

            out.append(ackFig.toString());
            out.flush();

            // sort all commited AIM array
            // Collections.sort(this.endpointAIMs);

            //resp.getWriter().write(ackFig);
            System.err.println(eventListener);

            injectionLock.writeLock().unlock();
            
        } catch (InterruptedException | IOException ex) {
            Logger.getLogger(SSE_chat_servlet.class.getName()).log(Level.SEVERE, "@SSE_servlet_chat_handler user AIM(HttpServletResponse Object) couldn't be commited during POST.", ex);
            ex.printStackTrace();
        }

        return this;
    }

    protected Runnable sendNotification(HttpServletRequest Req, HttpServletResponse Resp, String cycleAIM, String subject, HashMap<String, String> userCSRFtokenPair, String pairToSearch, ArrayList<String> msgsForTargetUser, Boolean asseted) {
        /* for socket sent message
           URL socketChatStarterURL = new URL("http://localhost:8900/chatwkd/servletSocketRelaySSE?Attendance=relaying&cycle=sseCC-0&timity=0&remoteStarterAIM=#&remoteTargetAIM=#&nature=Chat_Req")
         */
        ReentrantLock notifcationSenderLock = new ReentrantLock();
        try {            
            notifcationSenderLock.lockInterruptibly();
            
            //System.out.println("eventListner >:  " + eventListener);
            //System.out.println("cycle name >:  " + cycleAIM);
            //System.out.println("incoming pair >:  " + userCSRFtokenPair);
            //System.out.println("is \"incomingAddressPair\" in \"eventListener[cycleAIM]\" :  " + (eventListener.get(cycleAIM).contains(incomingIdAddressPair)));
            //System.out.println("incoming pair potential address >:  " + incomingIdAddressPair);
            
            if (eventListener.get(cycleAIM).contains(userCSRFtokenPair)) {
                if (msgsForTargetUser.size() <= 0) {
                    HashMap<String, String> respMapFormat = new HashMap<>();
                    respMapFormat.put("FLG", "SYNC-1");
                    respMapFormat.put("asset", "insolvent");
                    respMapFormat.put("cycle", cycleAIM);
                    respMapFormat.put("subject", "chat_req");
                    respMapFormat.put("time", String.valueOf(new Date()));
                    JSONObject notificationJSON = new JSONObject(respMapFormat);
                    PrintWriter out = Resp.getWriter();

                    Resp.setContentType("text/event-stream, charset=UTF-8".toString());
                    if (Resp.getHeaderNames().contains(responseHeaders[0])) {
                        Resp.setHeader(responseHeaders[0], Req.getHeader("Origin"));
                    } else {
                        Resp.addHeader(responseHeaders[0], Req.getHeader("Origin"));
                    }

                    Resp.addHeader(responseHeaders[1], "true");
                    Resp.addHeader(responseHeaders[2], "POST, GET, OPTIONS, DELETE");
                    Resp.addHeader(responseHeaders[3], "3000");
                    Resp.addHeader(responseHeaders[4], "Content-Type, Accept, X-Requested-With, remember-me");
                    Resp.addHeader(responseHeaders[5], "Keep-Alive");
                    out.write("event: server-time\n\n");  //take note of the 2 \n 's, also on the next line.
                    out.write("data: " + notificationJSON.toString() + "\n\n");
                }

                if (!msgsForTargetUser.isEmpty()) {
                    for(String eachPair: msgsForTargetUser){
                        HashMap<String, String> respMapFormat = new HashMap<>();
                        respMapFormat.put("FLG", "SYNC-1");
                        respMapFormat.put("asset", "solvent");
                        respMapFormat.put("cycle", cycleAIM);
                        respMapFormat.put("subject", subject);
                        respMapFormat.put("targetUserAIM", eachPair.split("/")[1].replaceAll(" ", "").trim());
                        respMapFormat.put("owner", eachPair.split("/")[0].replaceAll(" ", "").trim());
                        respMapFormat.put("ownerName", Req.getParameter("remoteStarterName"));
                        respMapFormat.put("ownerLocation", "if_isset_requester_location");
                        respMapFormat.put("ownerLoginStatus", "is_requester_logged_in");
                        respMapFormat.put("subchannel", Req.getParameter("subchannel_name"));
                        respMapFormat.put("chatName", Req.getParameter("chat_name"));
                        respMapFormat.put("chatType", Req.getParameter("chat_type"));
                        respMapFormat.put("time", String.valueOf(new Date()));
                        JSONObject notificationJSON = new JSONObject(respMapFormat);
                        PrintWriter out = Resp.getWriter();

                        
                        Resp.setContentType("text/event-stream, charset=UTF-8".toString());
                        if (Resp.getHeaderNames().contains(responseHeaders[0])) {
                            Resp.setHeader(responseHeaders[0], Req.getHeader("Origin"));
                        } else {
                            Resp.addHeader(responseHeaders[0], Req.getHeader("Origin"));
                        }

                        Resp.addHeader(responseHeaders[1], "true");
                        Resp.addHeader(responseHeaders[2], "POST, GET, OPTIONS, DELETE");
                        Resp.addHeader(responseHeaders[3], "3000");
                        Resp.addHeader(responseHeaders[4], "Content-Type, Accept, X-Requested-With, remember-me");
                        Resp.addHeader(responseHeaders[5], "Keep-Alive");

                        out.write("event: server-time\n\n");  //take note of the 2 \n 's, also on the next line.
                        out.write("data: " + notificationJSON.toString() + "\n\n");
                        out.flush();

                        //out.append(notificationJSON.toString());
                        this.waiter.remove(this.waiter.indexOf(eachPair));
                    }
                }

            }
        } 
        catch(Exception ex) {
            see_chat_logger.log(Level.SEVERE, "Looping throught HttpServletResponse object(POJO) list(@SSE_servlet_chat_handler \"eventListener\" CopyOnWriteArrayList) failed. The target HttpServletResponse object wouldn't be able to receive push notifications. This might be because the user associated with the Response object is no longer logged in or other exceptions might have precluded the object from being inserted into the CopyOnWriteArrayList.");
            ex.printStackTrace();
        }
        finally{
            if(notifcationSenderLock.isLocked()){
                notifcationSenderLock.unlock();
            }
        }

        return this;
    }

    public Boolean pullDB = false;

    public String undertakerResetCallHandler(HttpServletRequest Req, final HttpServletResponse Resp, List<String> RequestHeaders, String callingFor, String body) throws IOException{
        String done = "false";
        String callerID = callingFor.split("~")[1];
        String Identifier = RequestHeaders.contains("content") ? new String(Base64.getDecoder().decode(Req.getHeader("content").getBytes())) : "";

        if (!Identifier.isBlank() && !Identifier.isEmpty() && !callerID.isBlank() && !callerID.isEmpty()) {
            // System.out.println("\n \t bloody ...  hashcode length ::  " + callerID.split("o3o")[0].length() + " \t Int value ::   " + callerID.split("o3o")[1] + " \t " + (callerID.split("o3o")[0].length() == Integer.parseInt(callerID.split("o3o")[1])));
            if (Identifier.equals("undertakerSchedulerReset") && callerID.split("o3o")[0].length() == Integer.parseInt(callerID.split("o3o")[1])) {
                // this.layoutSSEendpointIDtracker.addAll(Arrays.asList(1, 66, 77, 45, 910, 40));
                String activeAIMs = Arrays.toString(this.endpointAIMSet.toArray()).replaceAll(Pattern.quote("["), "").replaceAll(Pattern.quote("]"), "");
                Resp.setHeader(responseHeaders[0], "*");

                Resp.setHeader(responseHeaders[1], "true");
                Resp.setHeader(responseHeaders[2], "POST, GET, OPTIONS, DELETE");
                Resp.setHeader(responseHeaders[3], "3000");
                Resp.setHeader(responseHeaders[4], "*");
                Resp.setHeader(responseHeaders[5], "Keep-Alive");
                Resp.addHeader("activeaims", activeAIMs);

                Resp.setStatus(ResponseStatus.OK.value);
                Resp.setContentType("application/json");

                PrintWriter out = Resp.getWriter();
                out.append(new JSONObject(Map.of("activeAIMs", activeAIMs)).toString());
                done = "true";
            }
        }
        
        return done;
    }
    
    public String announcementUpdatePingHandler(HttpServletRequest Req, final HttpServletResponse Resp, String body){
        String done = "false";
        JSONObject contentParsed = new JSONObject(body);
        Integer idConvert = Integer.valueOf(contentParsed.get("caller").toString());
        UserAnnouncementNotification<Integer> announceToUser = new UserAnnouncementNotification(idConvert);
        HashMap res = CompletableFuture.supplyAsync(() -> announceToUser.prepAnnouncementData(contentParsed, Req, Resp, this.endpointAIMSet, this.endpointWithAnnouncement, this.eventListener)).join();
        //task.thenAccept(res->{
        try {
            // delete the announcement that is to be send to from endpointsWithAnnouncement collection
            if(res.containsKey("removableAnnouncements")){
                ArrayList<HashMap<String, Object>> indexes = (ArrayList)res.get("removableAnnouncements");
                if(!indexes.isEmpty()){
                    CompletableFuture<List> removedAnnouncements = CompletableFuture.supplyAsync(()-> async_RemoveSentAnnouncementsFromEndpointWithAnnouncement(indexes));
                    removedAnnouncements.thenAccept(rslt->{
                        System.out.print("\n \n \t \t  |||||||||||||||     Removed Announcments   |||||||||||||||||||| \n \t \t " + Arrays.toString(rslt.toArray()) + " \n \t \t size ::   " + rslt.size());
                    });
                }                
            }
                        
            // commite the aim for tracking from get call
            this.endpointAIMSet.add(idConvert);

            if (res.containsKey("outcome")) {
                System.out.println("\n prepAnnuncmentData outcome :  " + res.get("outcome"));
            }
            JSONObject allPostesJSON = new JSONObject(res);

            //this.ConfigHttpResponseHeader(null, Resp, Req);
            Resp.setHeader(responseHeaders[0], "*");
            Resp.setHeader(responseHeaders[1], "true");
            Resp.setHeader(responseHeaders[2], "POST, GET, OPTIONS, DELETE");
            Resp.setHeader(responseHeaders[3], "3000");
            Resp.setHeader(responseHeaders[4], "*");
            Resp.setHeader(responseHeaders[5], "Keep-Alive");

            Resp.setStatus(ResponseStatus.OK.value);
            Resp.setContentType("application/json");

            //PrintWriter out = Resp.getWriter();
            //out.write("event: server-time\n\n");  //take note of the 2 \n 's, also on the next line.
            //out.write("data: " + allPostesJSON.toString() + "\n\n");
            System.out.println("\n &&&&&&&&&&&&&&&&&&&&&&&& \n \t JSON response IS :   " + allPostesJSON.toString() + " \n  \n");
            Resp.getWriter().write(allPostesJSON.toString());
            done = "true";
        } catch (IOException ex) {
            ex.printStackTrace();
        }
        //});
        
        return done;
    }
    
    public List async_RemoveSentAnnouncementsFromEndpointWithAnnouncement(ArrayList<HashMap<String, Object>> elementToRemove){
        List removedAnnouncements = new ArrayList();
        
        try{
            if(!elementToRemove.isEmpty()){
                for(HashMap<String, Object> elemnt : elementToRemove){
                    int elemntPosition = this.endpointWithAnnouncement.indexOf(elemnt);
                    if(elemntPosition >= 0)
                        this.endpointWithAnnouncement.remove(elemntPosition);
                }
            }
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        return removedAnnouncements;
    }
    
    @Override
    public void doGet(HttpServletRequest Req, final HttpServletResponse Resp) throws IOException{
        System.out.println("><><><><><><><><><><><><><><><><> NEW GET  | NEW GET  |  NEW GET  <><><><><><><><><><><><><><><><><>< \n");
                
        List<String> RequestHeaders = new ArrayList();
        Req.getHeaderNames().asIterator().forEachRemaining(RequestHeaders::add);
        
        //String dat = RequestHeaders.contains("callingFor") && !Req.getHeader("callingFor").contains("sys_call") ? new String(Base64.getDecoder().decode(Req.getHeader("content"))) : null;
        
        if(!this.layoutSSEendpointIDtracker.isEmpty()) this.layoutSSEendpointIDtracker.forEach(x -> System.out.println(String.format("Endpoint tracker ID :  %s", x)));         
        if(!this.endpointWithAnnouncement.isEmpty()) this.endpointWithAnnouncement.forEach(x-> System.out.println(String.format("Endpoint with announcement :  %s", x)));
        
        if(!this.eventListener.keySet().isEmpty()){
            for(String ky : this.eventListener.keySet()){
                System.out.println(String.format("Event listener :  %s", ky));
            }
        }
        
        if (RequestHeaders.contains("callingfor") || RequestHeaders.contains("callingFor") && !Req.getHeader("callingFor").isBlank() && !Req.getHeader("callingFor").isEmpty()) {
            
            try{
                String callingFor = RequestHeaders.contains("callingfor") ? Req.getHeader("callingfor") : RequestHeaders.contains("callingFor") ? Req.getHeader("callingFor") : "";
                String body = callingFor.contains("announcementUpdates") && RequestHeaders.contains("content") ? new String(Base64.getDecoder().decode(Req.getHeader("content"))) : ""; 
                
               if (callingFor.contains("sys_call")) {
                   this.undertakerResetCallHandler(Req, Resp, RequestHeaders, callingFor, body);
                }
                
                try{ 
                        
                    if (callingFor.contains("announcementUpdates")) {                        
                        //Thread th = new Thread(this.announcementUpdatePingHandler(Req, Resp, body));
                        //th.start();
                        
                        this.announcementUpdatePingHandler(Req, Resp, body);
                    }
                }
                catch(Exception ex){
                   see_chat_logger.log(Level.SEVERE, "layout SSE hasn't been properly configured. This is an IOexception @SSE_chat_servlet.java."); 
                   ex.printStackTrace();
                }
                
            }
            catch(Exception ex){
                see_chat_logger.log(Level.SEVERE, "layout SSE hasn't been properly configured. This is an IOexception @SSE_chat_servlet.java.");
                ex.printStackTrace();
            }
        }
        else{
            synchronized (Resp) {
                
                int determinant = 1;

                ExecutorService scouterPoll = Executors.newFixedThreadPool(determinant);
                ThreadPoolExecutor scouterPollEXE = (ThreadPoolExecutor) scouterPoll;
                
                selfEndPoint = selfEndPoint.isBlank() ? this.setMyAddress() : "http://localhost:8000/home/userhub";
                //scouterPollEXE.setMaximumPoolSize(3);
                //scouterPollEXE.prestartAllCoreThreads();
                //scouterPollEXE.setKeepAliveTime(5, TimeUnit.SECONDS);
                //scouterPollEXE.allowCoreThreadTimeOut(true);
                
                if (Req.getParameter("Attendance") != null) {
                    if (Req.getParameter("cycle") != null) {
                        String servletCsrfToken = Req.getParameter("servlet_csrf_token").trim();

                        // if the caller of this methed is WkdChatObjectClass instance(chat is requested by one user[Req.getParameter("remoteStarterAIM")] to a target user/users[Req.getParameter("remoteTargetAIM")])
                        // the target user/users servlet CSRF_TOKEN won't be known as it is only saved in this class(SSE_chat_servlet class). But the Target AIM is sent via the request Parameter
                        // by using Req.getParameter("remoteTargetAIM") we can get their CSRF_TOKEN and set it as value of the servletCsrfToken variable which will satisfy the if condition checking for it. @ if (eventListener.get(Req.getParameter("cycle")).contains(incomingIdAddressPair)) BELOW
                        if (Req.getParameter("Attendance").replaceAll(" ", "").trim().equals("relaying")) {
                            for (HashMap<String, String> userTokenSet : eventListener.get(Req.getParameter("cycle").trim())) {
                                if (userTokenSet.keySet().toArray()[0].toString().trim().equals(Req.getParameter("remoteTargetAIM").trim())) {
                                    servletCsrfToken = userTokenSet.get(Req.getParameter("remoteTargetAIM").trim());
                                }
                            }
                        }

                        HashMap<String, String> incomingIdAddressPair = new HashMap<>();
                        incomingIdAddressPair.put(Req.getParameter("remoteTargetAIM"), servletCsrfToken);

                        //System.out.println("pair to check  " + incomingIdAddressPair);
                        //System.out.println("aganist  " + eventListener.get(Req.getParameter("cycle")));
                        //System.out.println("Truth value :   " + eventListener.get(Req.getParameter("cycle")).contains(incomingIdAddressPair));
                        //System.err.println("");
                        if (eventListener.get(Req.getParameter("cycle")).contains(incomingIdAddressPair)) {
                            String kill = "";
                            for (String awaitingPairs : this.waiter) {
                                if (awaitingPairs.split("/")[1].replaceAll(" ", "").trim().equals(Req.getParameter("remoteStarterAIM").replaceAll(" ", "").trim())) {
                                    kill += "   > " + awaitingPairs + " <";
                                }
                            }
                            System.out.println("bound truth tables ::  " + kill);

                            try {
                                String searchablePair = Req.getParameter("remoteStarterAIM").trim() + "/" + Req.getParameter("remoteTargetAIM").trim();
                                Boolean doesUserHavePendingMsgs = false;
                                ArrayList<String> allPendingMsgsForThisUser = new ArrayList<>();

                                if (Req.getParameter("Attendance").equals("relaying")) {
                                    this.waiter.add(searchablePair);
                                }

                                for (String awaitingPairs : this.waiter) {
                                    if (awaitingPairs.split("/")[1].replaceAll(" ", "").trim().equals(Req.getParameter("remoteStarterAIM").replaceAll(" ", "").trim())) {
                                        allPendingMsgsForThisUser.add(awaitingPairs);
                                        if (doesUserHavePendingMsgs.equals(false)) {
                                            doesUserHavePendingMsgs = true;
                                        }
                                    }
                                }
                                                            //sendNotification(HttpServletRequest Req, HttpServletResponse Resp, String cycleAIM, String subject, HashMap<String, String> userCSRFtokenPair, String pairToSearch, ArrayList<String> msgsForTargetUser, Boolean asseted)
                                // scouterPollEXE.execute(this.sendNotification(Req, Resp, Req.getParameter("cycle").trim(), "", incomingIdAddressPair, searchablePair, allPendingMsgsForThisUser, doesUserHavePendingMsgs));
                                this.sendNotification(Req, Resp, Req.getParameter("cycle").trim(), "", incomingIdAddressPair, searchablePair, allPendingMsgsForThisUser, doesUserHavePendingMsgs);

                                // if thred pool cores arent't shutdown, shut completed threads executions down
                                //if (!scouterPollEXE.isShutdown()) {
                                //    scouterPollEXE.shutdown();
                                //}

                            } catch (Exception Ex) {
                                Ex.printStackTrace();
                            }
                        } 
                        else {
                            try {
                                HashMap<String, String> userAIMNotFoundMap = new HashMap<>();
                                userAIMNotFoundMap.put("FLG", "SYNC-OFFLINE");
                                userAIMNotFoundMap.put("owner", Req.getParameter("remoteStarterAIM"));
                                userAIMNotFoundMap.put("time", new Date().toString());
                                JSONObject userAIMNotFoundJSON = new JSONObject(userAIMNotFoundMap);
                                PrintWriter out = Resp.getWriter();
                                out.write(userAIMNotFoundJSON.toString());

                            } catch (IOException IOex) {
                                IOex.printStackTrace();
                            }
                        }
                    }

                }

            }
        }
        
    }

    public Undertaker.deskClass comissionUnderTaker(ConcurrentNavigableMap<String, ArrayList<JSONObject>> serviceMap) {
        try{
            Undertaker.serviceMap = serviceMap;
            this.undertakerMonitering = Undertaker.desk();
            this.undertakerMonitering.setInitialEndpoints(Arrays.asList(this.endpointAIMSet.toArray()), this.undertakerMonitering.hashCode());           
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return this.undertakerMonitering;
    }
    
    public String newStoreAnnouncementHandler(HttpServletRequest Req, HttpServletResponse Resp, JSONObject postBody) throws IOException{
        String done = "false";
        JSONObject postObjRaw = (JSONObject) postBody.get("body");
        System.out.println("\n \n >>>>>   new Announcment     " + postObjRaw.toString() + "\n \n");
        String announcmentUniqueName = postObjRaw.keySet().toArray()[0].toString();
        JSONObject postObj = postObjRaw.getJSONObject(announcmentUniqueName);
        /*
                System.out.println("\n \t postObj key count :  " + String.valueOf(postObj.keySet().size()));
                for(String value : postObj.keySet()){
                    System.out.println(String.format("\t JSON key : %s ", value));
                }
         */

        SqlConnectorWkd cursor = new SqlConnectorWkd();
        AsyncContext asyncer = Req.startAsync();
        ServletRequest asyncReq = asyncer.getRequest();
        ServletResponse asyncResp = asyncer.getResponse();
        ServletResponse sResp = this.ConfigHttpResponseHeader(asyncResp, null, Req);
        sResp.setContentType("application/json");

        //System.out.println(String.format("UPDATE user_managment_c_store set \"Announcements\" = '%s' WHERE id = %s", postObjRaw.toString(), postObj.get("owner")));
        if (postObj.get("store") != null & postObj.get("core") != null) {

            List allTargets = Arrays.asList(postObj.get("targets").toString().split(","));
            CompletableFuture<JSONObject> asyncBatchUpdate = CompletableFuture.supplyAsync(() -> new BatchRecordUpdate(cursor).storeAnnouncementDispenser(postObj.get("owner").toString(), allTargets, announcmentUniqueName, postObjRaw));
            asyncBatchUpdate.thenAcceptAsync((result)
                    -> {
                for (String ky : result.keySet()) {
                    System.out.println("\n doPost  --------   doPost   key :  " + ky + "   length :  " + ky.length() + "\t val :  " + result.get(ky).toString());
                }

                JSONObject res = (JSONObject) result.get("user_announcement_pairs");
                res.keySet().forEach(x -> {
                    System.out.println("******************   " + x);
                });

                if (!res.keySet().isEmpty()) {
                    CopyOnWriteArrayList updatingList = new CopyOnWriteArrayList();
                    System.out.println("\n \t endpointWithAnnouncement size after addition :   " + this.endpointWithAnnouncement.size());
                    for (String aim : res.keySet()) {
                        HashMap<String, Object> allPairsMap = new HashMap();
                        allPairsMap.put(aim, res.get(aim));
                        updatingList.add(allPairsMap);
                        
                        /*
                        if(this.endpointWithAnnouncement_map.containsKey(aim)){                            
                            this.endpointWithAnnouncement_map.get(aim).putIfAbsent(allPairsMap.keySet().toArray()[0].toString(), allPairsMap.values().toArray()[0]);
                        }
                        else
                            this.endpointWithAnnouncement_map.put(aim, new HashMap(Map.of(allPairsMap.keySet().toArray()[0].toString(), allPairsMap.values().toArray()[0])));
                         */
                        JSONObject announcementObj = (JSONObject) allPairsMap.values().toArray()[0];
                        if (this.endpointWithAnnouncement_map.containsKey(aim))
                            this.endpointWithAnnouncement_map.get(aim).putIfAbsent(String.join(",", announcementObj.keySet()), allPairsMap.values().toArray()[0]);
                        else
                            this.endpointWithAnnouncement_map.put(aim, new HashMap(Map.of(String.join(",", announcementObj.keySet()), allPairsMap.values().toArray()[0])));
                    }
                    
                    this.endpointWithAnnouncement.addAll(updatingList);
                    
                    System.out.println("\n \t endpointWithAnnouncement size after addition :   " + this.endpointWithAnnouncement.size());
                    System.out.println("\n \t endpointWithAnnouncement_map :   " + this.endpointWithAnnouncement_map.size() + " \t " + new JSONObject(this.endpointWithAnnouncement_map).toString());
                    System.out.println("\n \t endpointWithAnnouncement_map keys :   " + Arrays.toString(this.endpointWithAnnouncement_map.keySet().toArray()) + " \n \t endpointWithAnnouncement_map values :   " + Arrays.toString(this.endpointWithAnnouncement_map.values().toArray()));
                    
                    for(String i : this.endpointWithAnnouncement_map.keySet()){
                        for(String y: this.endpointWithAnnouncement_map.get(i).keySet()){
                            System.out.println("\t \t \t user ::  " + i + " \t sys_name ::   " + y + " \t announcment ::  " + new JSONObject(this.endpointWithAnnouncement_map.get(i).get(y).toString()));
                        }
                    }
                    if (res.keySet().contains("scheduled")) {// && res.getBoolean("scheduled")){
                        System.out.println("\n we had protection ...  \n");
                    }
                }                
            });
            
            this.byLineChecker("ender ender  ");
            //}
        }

        HashMap announcementAck = new HashMap<>();
        announcementAck.put("outcome", "successful");
        announcementAck.put("announcingStore", postObj.get("store"));
        announcementAck.put("owner", postObj.get("owner"));
        announcementAck.put("time", new Date().toString());
        JSONObject announcementAckJSON = new JSONObject(announcementAck);

        PrintWriter out = sResp.getWriter();
        out.write(announcementAckJSON.toString());
        out.flush();

        asyncer.complete();
        System.out.println("\n \t ASYNC FLUSHED \n");
        
        return done;
    }
    
    @Override
    public void doPost(HttpServletRequest Req, HttpServletResponse Resp) throws IOException{
        System.out.println("><><><><><><><><><><><><><><><><> NEW POST  | NEW POST  |  NEW POST  <><><><><><><><><><><><><><><><><><");
        
        System.out.println(Req.getReader().readLine() );
        
        JSONObject postBody = new JSONObject(Req.getReader().readLine());
        System.out.println("\n \t POST postBody ::    " + postBody.toString() + "\n");
    //announcementPost
        if(postBody.get("type").equals("announcementPost")){
            try{
                this.newStoreAnnouncementHandler(Req, Resp, postBody);
            }
            catch(Exception ex){ //SQLException ex){
                //System.out.println("Error code :   " + ex.getErrorCode() + "\t Error class :   " + ex.getClass().getName() + "\t Error state :   " + ex.getSQLState());
                ex.printStackTrace();
            }
            //catch(IOException ex){
             //   ex.printStackTrace();
            //}
            
        }
        else if(postBody.get("type").equals("SchedulerServiceAuthEndPointCall")){
            System.out.println(" GETTING CALL FROM {{{{  SchedulerServiceAuthEndPointCall  }}}}");
            System.out.println(postBody.toString());
            
            ConcurrentNavigableMap<String, ArrayList<JSONObject>> serviceMap = new ConcurrentSkipListMap();
            for (E_ServiceList service : E_ServiceList.values()) {
                serviceMap.putIfAbsent(service.toString(), new ArrayList());
            }
            
            postBody.remove("type");
            boolean anySchedulableTaskCommitted = false;
            if(!postBody.isEmpty() && postBody.keySet().contains("0")){
                try{
                    for(String docKey : postBody.keySet()){                    
                        JSONObject eachDocObj = postBody.getJSONObject(docKey);
                        if(eachDocObj.keySet().contains("service")){
                            switch(eachDocObj.getString("service")){
                                case "cStoreService" -> {
                                    serviceMap.get("cStoreAnnouncementService").add(eachDocObj);
                                    if(!anySchedulableTaskCommitted) anySchedulableTaskCommitted = true;
                                }
                                case "AccountService" ->{
                                    serviceMap.get("userPostService").add(eachDocObj);
                                    if(!anySchedulableTaskCommitted) anySchedulableTaskCommitted = true;
                                }
                                case "ExcursionService" ->{
                                    serviceMap.get("crewService").add(eachDocObj);
                                    if(!anySchedulableTaskCommitted) anySchedulableTaskCommitted = true;
                                }
                            }
                        }                   
                    
                    }
                    /*
                    serviceMap.forEach((x, y) -> {
                        System.out.println(x + " \t " + Arrays.toString(y.toArray()));
                    });
                    */
                    if(anySchedulableTaskCommitted){
                       
                       var dedicatedUndertakerThread = new Thread((Runnable) this.comissionUnderTaker(serviceMap)); 
                       dedicatedUndertakerThread.start();
                       
                       //TimeUnit.SECONDS.wait(7l);
                       //System.out.println(undertakerMonitering.getTaskInfo());
                    }
                }
                catch(Exception ex){
                    LogManagerWkd.logRecord(ex, AllLogTypes.SSEChatServletSchedulerServiceException, new String[]{"SSE_chat_servlet", "doPost", null, E_LogLevels.WARNING.toString()});
                }
            }
                 
            
            HashMap<String, String> userAIMNotFoundMap = new HashMap<>();
            userAIMNotFoundMap.put("FLG", "SYNC-OFFLINE");
            userAIMNotFoundMap.put("owner", "SchedulerServiceAuthEndPointCall");
            userAIMNotFoundMap.put("time", new Date().toString());
            userAIMNotFoundMap.put("content", Req.getReader().readLine());
            JSONObject userAIMNotFoundJSON = new JSONObject(userAIMNotFoundMap);
            
            Resp.setHeader(responseHeaders[0], "*");
            Resp.setHeader(responseHeaders[1], "true");
            Resp.setHeader(responseHeaders[2], "POST, GET, OPTIONS, DELETE");
            Resp.setHeader(responseHeaders[3], "3000");
            Resp.setHeader(responseHeaders[4], "*");
            Resp.setHeader(responseHeaders[5], "Keep-Alive");

            Resp.setStatus(ResponseStatus.OK.value);
            Resp.setContentType("application/json");
            Resp.setStatus(200);
            
            /*AsyncContext asyncer = Req.startAsync();
            ServletRequest asyncReq = asyncer.getRequest();
            ServletResponse asyncResp = asyncer.getResponse();
            ServletResponse sResp = this.ConfigHttpResponseHeader(asyncResp, null, Req);
            sResp.setContentType("application/json");            
            */
            
            PrintWriter out = Resp.getWriter();
            out.write(userAIMNotFoundJSON.toString());
            out.flush();

            //asyncer.complete();
        }
        else{
            synchronized (this) {
                if (!eventListener.isEmpty()) {
                    this.notify();
                }

                // System.err.println("Thy POST");            
                selfEndPoint = selfEndPoint.equals("") ? this.setMyAddress() : selfEndPoint;
                int pollDeterminante = eventListener.isEmpty() ? 1 : eventListener.size();
                ExecutorService executePoll = Executors.newFixedThreadPool(pollDeterminante);
                final ThreadPoolExecutor pollEXE = (ThreadPoolExecutor) executePoll;

                try {
                    pollEXE.setMaximumPoolSize(10);
                    pollEXE.prestartAllCoreThreads();
                    if (Req.getParameter("timity").trim().equals("1")) {
                        String timityValue = Req.getParameter("timity").trim();
                        pollEXE.execute(this.inboundNewHttpRequestSorter(Req, Resp, timityValue));

                        pollEXE.setKeepAliveTime(3, TimeUnit.SECONDS);
                        pollEXE.allowCoreThreadTimeOut(true);
                        //pollEXE.shutdown();
                        if (pollEXE.isShutdown()) {
                            //System.out.println("@BEFORE-wait Golden list :  " + eventListener);
                            this.wait();
                            //System.err.println("/    active thread after WAIT " + Thread.activeCount() + "     /");
                        }
                    }
                    //System.err.println("/END OF Thy POST/ ::  " + eventListener);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }        
    }
    
}

/*
ResultSet circleMem = cursor.simplePull(String.format("SELECT inner_most_circle_str_array, outer_circle_str_array, inner_circle_str_array, tracers_str_array from user_managment_yourcircle WHERE \"UID_id\" = %s LIMIT 1;", postObj.get("owner")), true, false);
                        ArrayList innermosters = new ArrayList();
                        
                        for(String group : allTargets){                            
                            switch(group){
                                case "inner_most":                                    
                                    while(circleMem.next()){
                                        Arrays.asList(circleMem.getString("inner_most_circle_str_array").split(",")).forEach((x) -> innermosters.add(Integer.valueOf(x)));                                        
                                    };                                    
                                break;
                                case "inner":
                                    while(circleMem.next()){
                                        Arrays.asList(circleMem.getString("inner_circle_str_array").split(",")).forEach((x) -> innermosters.add(Integer.valueOf(x)));                                        
                                    };
                                break;
                                case "outer":
                                    while(circleMem.next()){
                                        Arrays.asList(circleMem.getString("outer_circle_str_array").split(",")).forEach((x) -> innermosters.add(Integer.valueOf(x)));
                                    };
                                break;
                                case "tracing":
                                    while(circleMem.next()){
                                        Arrays.asList(circleMem.getString("tracers_str_array").split(",")).forEach((x) -> innermosters.add(Integer.valueOf(x)));
                                    };
                                break;
                            }
                        }
                        
                        int didYou = new BatchRecordUpdate().asyncRecordUpdator(innermosters, cursor, "UPDATE user_managment_yourcircle set pending_announcements = %s WHERE \"UID_id\" = %s;", postObj.get("core"));
 */
