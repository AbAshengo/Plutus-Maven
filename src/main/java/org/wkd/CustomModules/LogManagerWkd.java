/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.CustomModules;

import org.wkd.Constants.AllLogTypes;
import org.wkd.Constants.ConsoleColors;
import org.wkd.Constants.LoggableTypes;
import org.wkd.I_Utility.E_LogLevels;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.Filter;
import java.util.logging.LogRecord;

/**
 *
 * @author jacko
 */

public class LogManagerWkd implements Filter{

    public static Logger mLog = null;
    
    static{
        mLog = Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);
    }
    
    public LogManagerWkd(){};
    
    @Override
    public boolean isLoggable(LogRecord logRec){
        boolean canBeLogged = false; 
        
        try{
            canBeLogged = validateLoggableRecord(logRec);
        }
        catch(Exception ex){
            mLog = Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);
            LogRecord newLogRec = createLogRecordFromException(ex, AllLogTypes.loggerManagerExceptions, new String[]{"LogManagerWkd", "isLoggable", "LoggerManager couldn't validated if the exception should be logged or not. Exception : "}); 
            mLog.log(newLogRec);
        }
        
        return canBeLogged;
    }
    
    private static boolean validateLoggableRecord(LogRecord logRec){
       boolean canBeLogged = false;
        ArrayList<LoggableTypes> loggables =  new ArrayList(Arrays.asList(LoggableTypes.values()));        
        AllLogTypes logTypeDesignation = (AllLogTypes)logRec.getParameters()[0];
        
        for(LoggableTypes type : loggables){ 
           if(type.toString().trim().equals(logTypeDesignation.toString().trim())){
                canBeLogged = true;
                break;
           }
       }   
        
        return canBeLogged;
    }
    
    public static boolean validateLoggable(AllLogTypes logType){
        boolean canBeLogged = false;
        ArrayList<LoggableTypes> loggables =  new ArrayList(Arrays.asList(LoggableTypes.values()));
        
        for(LoggableTypes type : loggables){ 
           if(type.toString().trim().equals(logType.toString().trim())){
                canBeLogged = true;
                break;
           }
       }
                        
        return canBeLogged;
    }
    
    public static LogRecord createLogRecordFromException(Exception ex, AllLogTypes logType, String[] meta){
        String level = meta.length >= 4 && !meta[3].isBlank() && !meta[3].isEmpty() ? meta[3].toUpperCase() : E_LogLevels.INFO.toString();
        ConsoleColors msgColor = level.equalsIgnoreCase("SEVERE") ? ConsoleColors.RED : level.equalsIgnoreCase("WARNING") ? ConsoleColors.MAGENTA : level.equalsIgnoreCase("INFO") ? ConsoleColors.YELLOW : level.equalsIgnoreCase("CONFIG") ? ConsoleColors.BLUE : ConsoleColors.BLACK;
        String remark = meta.length >= 3 && meta[2] == null || !meta[2].isBlank() && !meta[2].isEmpty() ? msgColor.value + " " + meta[2] : msgColor.value + " " + "";
        String throwingMethod = meta.length >= 2 && !meta[1].isBlank() && !meta[1].isEmpty() ? meta[1] : null;
        String throwingClass = meta.length >= 1 && !meta[0].isBlank() && !meta[0].isEmpty() ? meta[0] : null;
        
        LogRecord newLogRec = new LogRecord(Level.parse(level), remark + ". " + ex.getMessage());       
        newLogRec.setParameters(new AllLogTypes[]{logType});
        
        if(throwingClass != null)
            newLogRec.setSourceClassName(throwingClass);
        if(throwingMethod != null)
            newLogRec.setSourceMethodName(throwingMethod);
        
        newLogRec.setThrown(ex.getCause());
        
        return newLogRec;
    }
    
    public static boolean logRecord(Exception ex, AllLogTypes logType, String[] meta){
        boolean successful = false;
        
        try{
            LogRecord newLogRec = createLogRecordFromException(ex, logType, meta);
            // Optional code fo r mavane console
            if(newLogRec.getLevel() == Level.SEVERE || newLogRec.getLevel() == Level.WARNING)
                System.err.println("\n \n ERROR  ERROR  ERROR  \t \t -- * -- * -- * -- * -- * -- * -- * -- * --  \t  ERROR  \n \n");
            
            if(validateLoggableRecord(newLogRec))
                mLog.log(newLogRec);
            
            successful = true;
            
            // Optional code fo r mavane console
            if(newLogRec.getLevel() == Level.SEVERE || newLogRec.getLevel() == Level.WARNING)
                System.err.println("\n \n ERROR  ERROR  ERROR  \t \t -- * -- * -- * -- * -- * -- * -- * -- * --  \t  ERROR  \n \n");
        }
        catch(Exception exp){            
            logRecord(createLogRecordFromException(exp, AllLogTypes.loggerManagerExceptions, new String[]{"LogManagerWkd", "logLogRecord", "LoggerManager couldn't create and/or log a LogRecord. Exception : "})); 
        }
        
        return successful;
    }
    
    public static boolean logRecord(LogRecord newLogRec){
        boolean successful = false;
        try{
            // Optional code fo r mavane console
            if(newLogRec.getLevel() == Level.SEVERE || newLogRec.getLevel() == Level.WARNING)
                System.err.println("\n \n ERROR  ERROR  ERROR  \t \t -- * -- * -- * -- * -- * -- * -- * -- * --  \t  ERROR  \n \n");
            
            if(validateLoggableRecord(newLogRec))
                mLog.log(newLogRec);
            successful = true;
            
            // Optional code fo r mavane console
            if(newLogRec.getLevel() == Level.SEVERE || newLogRec.getLevel() == Level.WARNING)
                System.err.println("\n \n ERROR  ERROR  ERROR  \t \t -- * -- * -- * -- * -- * -- * -- * -- * --  \t  ERROR  \n \n");
        }
        catch(Exception exp){
            logRecord(exp, AllLogTypes.loggerManagerExceptions, new String[]{"LogManagerWkd", "logLogRecord", "LoggerManager couldn't create and/or log a LogRecord. Exception : "}); 
        }
        
        return successful;
    }
    
    public static boolean createNamedLogger(String loggerName){
        boolean successful = false;
        
        if(!loggerName.isBlank() && !loggerName.isEmpty()){
            mLog = Logger.getLogger(loggerName);
            if(mLog.getName().equals(loggerName))
                successful = true;
        }
        
        return successful;
    }
}