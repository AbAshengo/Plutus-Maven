/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.chat.sse.servlet;

import org.wkd.Constants.AllLogTypes;
import org.wkd.CustomModules.LogManagerWkd;
import org.wkd.I_Utility.E_LogLevels;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.json.JSONObject;

/**
 *
 * @author jacko
 */
public class SSE_chat_servlet_helper {
    
    public static Boolean schedulablesFilterResetControlFlow(String callingFor, String content, List RequestHeaders, CopyOnWriteArrayList<Integer> activeIDs, HttpServletRequest req, HttpServletResponse resp) {
        Boolean isComplete = false;
        try {
            System.out.println("\n kill them too  kill them too  kill them too   " + RequestHeaders.contains("content") + "   " + req.getHeader("content"));
            String callerID = callingFor.split("~")[1];
            String Identifier = RequestHeaders.contains("content") ? new String(Base64.getDecoder().decode(content.getBytes())) : "";

            if (!Identifier.isBlank() && !Identifier.isEmpty() && !callerID.isBlank() && !callerID.isEmpty()) {
                // System.out.println("\n \t bloody ...  hashcode length ::  " + callerID.split("o3o")[0].length() + " \t Int value ::   " + callerID.split("o3o")[1] + " \t " + (callerID.split("o3o")[0].length() == Integer.parseInt(callerID.split("o3o")[1])));
                if (Identifier.equals("undertakerSchedulerReset") && callerID.split("o3o")[0].length() == Integer.parseInt(callerID.split("o3o")[1])) {
                    activeIDs.addAll(Arrays.asList(1, 66, 77, 45, 910, 40));
                    String activeAIMs = Arrays.toString(activeIDs.toArray());

                    JSONObject respJSON = new JSONObject(Map.of("activeAIMs", activeAIMs));

                    PrintWriter out = resp.getWriter();
                    System.out.println("\n &&&&&&&&&&&&&&&&&&&&&&&& " + activeAIMs);
                    out.append(respJSON.toString());
                    isComplete = resp.isCommitted();
                }
            }
        } 
        catch (Exception ex) {
            LogManagerWkd.logRecord(ex, AllLogTypes.undertakerTargetFilterError, new String[]{"TargetFilter", "resetControlFlow", null, E_LogLevels.SEVERE.toString()});
        }

        return isComplete;
    }

}
