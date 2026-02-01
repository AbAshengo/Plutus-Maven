/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.CustomModules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;
import org.json.JSONObject;

/**
 *
 * @author aashengo
 */
public class SQLFuncConstructor {
    
    
    public String forUpdateAnnouncementTargets(ArrayList<String> targetAIMs, JSONObject updateValue){
        String strQueryStatement = "";
        if(!targetAIMs.isEmpty() && !updateValue.keySet().isEmpty()){
            String strAnnouncementName = updateValue.keySet().toArray()[0].toString().trim();
            Integer announcingStore = updateValue.getJSONObject(strAnnouncementName).keySet().contains("store") ? Integer.valueOf(updateValue.getJSONObject(strAnnouncementName).getString("store").trim()) : null;
            updateValue.getJSONObject(strAnnouncementName).append("targetsMeta", "");
            String strTargetAIMs = "'" + String.join("','", targetAIMs) + "'";
            String strAnnouncementNameText = "'" + strAnnouncementName + "'";
            String strUpdateValue = updateValue.toString().replaceAll("'", "").replaceAll("%\\%", "");
            strUpdateValue = strUpdateValue.replaceAll(Pattern.quote("\"core\":\"{"), "\"core\":{");
            strUpdateValue = strUpdateValue.replaceAll(Pattern.quote("\",\"store"), ",\"store");
            strUpdateValue = strUpdateValue.replaceAll(Pattern.quote("\"targetsMeta\":[\"\"]"), "\"targetsMeta\":\"{}\"");
            
            strUpdateValue = "'" + strUpdateValue + "'";
            
            strQueryStatement = "SELECT public.update_announcement_target_users_data(array[%s], %s, %s, %s, TRUE)";
            strQueryStatement = String.format(strQueryStatement, strTargetAIMs, strAnnouncementNameText, strUpdateValue, announcingStore);
            
        }
        
        return strQueryStatement;
    }
}
