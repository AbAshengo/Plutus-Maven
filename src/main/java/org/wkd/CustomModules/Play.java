/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.CustomModules;


import org.wkd.Constants.AllLogTypes;
import java.sql.SQLException;

import java.util.logging.LogRecord;
import org.wkd.CustomModules.LogManagerWkd;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.logging.Logger;

import org.json.JSONObject;

/**
 *
 * @author aashengo
 */
public class Play{
    
    public Object ret(String by){
        by = by == null ? "works I guess" : by;
        return by;    
    }
    public static void main(String[] arg) throws SQLException{
        String jj = null;
        String hj = "about you";
        Optional<String> ops = Optional.ofNullable(jj);
        if(!ops.isPresent()) jj = "something";
       
        System.out.println(jj);
    }
}


/*
}","store":
"core":"{
"SELECT public.update_announcement_target_users_data_test(\n" +
"	array['1', '7', '8'], \n" +
"	'plan', \n" +
"	'{\"cS-An/1_[nmyHsma]D16M2Y2024t:1710623610961\":{\n" +
"	\"owner\":\"1\",\n" +
"	\"core\":{\"sysName\":\"cS-An/1_[nmyHsma]D16M2Y2024t:1710623610961\",\"contentText\":\"Here a lot of young white men\",\"file\":null,\"time\":\"2024-03-16T21:13:30.961Z\",\"targets\":[\"inner_most\",\"outer\"],\n" +
"		\"meta\":{\"duration\":\"\",\"scheduled\":false,\"scheduleData\":null,\"owner\":\"1\",\"store\":\"36\"},\n" +
"		\"state\":\"unopened\"},\n" +
"	\"store\":\"36\",\"state\":\"unopened\",\"CStoreType\":\"make_announcement\",\"targets\":\"inner_most,outer\"}}')";
*/