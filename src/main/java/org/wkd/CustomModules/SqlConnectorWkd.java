package org.wkd.CustomModules;

import java.sql.DriverManager;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.CallableStatement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.Scrollable;
import org.json.JSONObject;
import org.postgresql.Driver;

public class SqlConnectorWkd {
    protected String url = "jdbc:postgresql://127.0.0.1:5432/WKDlocal?user=abenezer&password=Freedom66!&ssl=false";
    public static final Logger Logger_sqlite = Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);
    //protected Driver pgDriver = new Driver();
    protected Connection conn = null;
    
    public SqlConnectorWkd(){
        try{
            DriverManager.registerDriver(new Driver());
            this.conn = DriverManager.getConnection(this.url); 
            System.out.println("HEADACH-0");
        }
        catch(SQLException sqlEx){
            Logger_sqlite.log(Level.WARNING, "Connection to the database failed.");
            sqlEx.printStackTrace();
            System.out.println("HEADACH-0_catch");
        }
    }
    
    public ResultSet simplePull(String sqlStatement, Boolean scrollable, Boolean updatable) throws SQLException{
        ResultSet simplePullSet = null;
        
        synchronized (this) {
        
            try{
                Statement St;
                if(scrollable & !updatable){                
                    St = this.conn.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
                }
                else if(updatable & scrollable){
                    St = this.conn.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_UPDATABLE);
                }
                else{
                    St = this.conn.createStatement();
                }
            
                simplePullSet = St.executeQuery(sqlStatement);
                
            }
            catch(SQLException SQLex){
                SQLex.printStackTrace();
                Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : simplePull() method. SQL connection has encountered a problem. An attempt to pull a record from db was not successful . \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", SQLex.getErrorCode(), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
            }
        }    
            
            return simplePullSet;
    } 
    
    public int simpleInsert(String sqlStatement) throws SQLException{
        int insertedRecordCount = 0;
        
        synchronized (this) {
            try{
                Statement St = this.conn.createStatement();
                St.executeUpdate(sqlStatement);                
            }
            catch(SQLException SQLex){
                SQLex.printStackTrace();
                Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : simpleInsert() method. SQL connection has encountered a problem. An attempt to insert a record to db was not successful . \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", String.valueOf(SQLex.getErrorCode()), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
            }
        }
        
        return insertedRecordCount;
    }
    
    public int simpleUpdate(String updateQueryStatment) throws SQLException{
        int updatedRecordCount = 0;
        
        try {
            Statement updateStatment = this.conn.createStatement();            
            updatedRecordCount = updateStatment.executeUpdate(updateQueryStatment); 
        } 
        catch (SQLException SQLex) {
            SQLex.printStackTrace();
            Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : summonTableFieldNames() method. SQL connection has encountered a problem. An attempt to update a record in db was not successful . \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", String.valueOf(SQLex.getErrorCode()), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
        }
        
        return updatedRecordCount;
    }
    
    public int simpleUpdate2(String updateQueryStatment, Integer vg) throws SQLException{
        int updatedRecordCount = 0;
        
        try {
            Statement updateStatment = this.conn.createStatement();
            String viewr = String.format("SELECT * from user_managment_yourcircle WHERE \"UID_id\" = %s", vg);
            //Statement mnk = this.conn.createStatement(viewr);
            ResultSet hh = updateStatment.executeQuery(viewr);
            while(hh.next()){
                System.out.println("@SqlConnectorWkd ~   before :   " + hh.getString("pending_announcements"));
            }
            updatedRecordCount = updateStatment.executeUpdate(updateQueryStatment); 
            System.out.println("@SqlConnectorWkd ~   " + updateQueryStatment + "    count :   " + updatedRecordCount);
            ResultSet hh1 = updateStatment.executeQuery(viewr);
            while(hh1.next()){
                System.out.println("@SqlConnectorWkd ~   after :   " + hh.getString("pending_announcements"));
            }
        } 
        catch (SQLException SQLex) {
            SQLex.printStackTrace();
            Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : summonTableFieldNames() method. SQL connection has encountered a problem. A request to get all the table names in the db was not processed correctly. \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", String.valueOf(SQLex.getErrorCode()), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
        }
        
        return updatedRecordCount;
    }
    
    public int[] batchExecute(ArrayList<String> batchSQLArray) throws SQLException{
        int[] updatedRecordCount = {};
        try {
            Statement updateStatment = this.conn.createStatement();
            for(String sqlSt : batchSQLArray){
                updateStatment.addBatch(sqlSt);
            }
            updatedRecordCount = updateStatment.executeBatch();
        } 
        catch (SQLException SQLex) {
            SQLex.printStackTrace();
            Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : batchExecute() method. SQL connection has encountered a problem. A batch transaction wasn't executed correctly. \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", SQLex.getErrorCode(), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
        }
        
        return updatedRecordCount;
    }
    
    public int[] batchExecuteSelectUpdateAnnouncment(ArrayList<JSONObject> pulledRecValuesArray, JSONObject batchUpdateValue) throws SQLException{
        int[] updatedRecordCount = {};
        ArrayList<JSONObject> pulledRecValues = pulledRecValuesArray;
        
        Statement selectUpdateStatment = this.conn.createStatement();         
        try {
            for(JSONObject savedJSON : pulledRecValues){
                String soleKey = batchUpdateValue.toMap().keySet().toArray()[0].toString();
                if(savedJSON.toMap().keySet().contains(soleKey) == false){
                    savedJSON.put(soleKey, batchUpdateValue.get(soleKey));
                }
                String targetID = savedJSON.toMap().get("id").toString();
                savedJSON.toMap().remove("id");
                selectUpdateStatment.addBatch(String.format("UPDATE user_managment_yourcircle set pending_announcements = '%s' WHERE \"UID_id\" = %s;", savedJSON.toString(), targetID));
            }
                
            updatedRecordCount = selectUpdateStatment.executeBatch();
        } 
        catch (SQLException SQLex) {
            SQLex.printStackTrace();
            Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : batchExecuteSelectUpdateAnnouncment() method. SQL connection has encountered a problem. An batch request was not processed correctly. \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", String.valueOf(SQLex.getErrorCode()), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
        }
        
        return updatedRecordCount;
    }
    
    public ResultSet callFunction(String functionName){
        ResultSet functionReturn = null;
        try{
            Connection conn = DriverManager.getConnection(this.url);
            Statement pgFunction = conn.createStatement();            
            functionReturn = pgFunction.executeQuery(String.format("%s", functionName));
        }
        catch(SQLException SQLex){
            SQLex.printStackTrace();
            Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : callFunction() method. SQL connection has encountered a problem. A function call was not processed correctly. \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", String.valueOf(SQLex.getErrorCode()), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
        }
        
        return functionReturn;
    }
    
    public ResultSet executeProcedure(String procedureName, HashMap<String, Object> procedureParams, String outPutParameterName){
        ResultSet procedureReturn = null;
        
        try{
            String prepareCallStatment = !procedureParams.isEmpty() ? String.format("{? = call %s(?)}", procedureName) : String.format("{? = call %s()}", procedureName);
            Connection conn = DriverManager.getConnection(this.url);
            CallableStatement  procedureStatment = conn.prepareCall(prepareCallStatment);
            procedureStatment.registerOutParameter(outPutParameterName, Types.OTHER);
            if(!procedureParams.isEmpty()){
                for(String paramName : procedureParams.keySet()){
                    procedureStatment.setObject(paramName, procedureParams.get(paramName));
                }
            }
            
            procedureStatment.execute();
            procedureReturn = (ResultSet)procedureStatment.getObject(outPutParameterName);
        }
        catch(SQLException SQLex){
            SQLex.printStackTrace();
            Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : executeProcedure() method. SQL connection has encountered a problem. A procedure call was not processed correctly. \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", String.valueOf(SQLex.getErrorCode()), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
        }
        
        return procedureReturn;
    }
    
    public ResultSet invokeProcedure(String procedureName){
        ResultSet executedProcedure = null;
        try{
            Connection conn = DriverManager.getConnection(this.url);
            Statement procedure = conn.createStatement();            
            executedProcedure = procedure.executeQuery(String.format("CALL %s", procedureName));
        }
        catch(SQLException SQLex){
            SQLex.printStackTrace();
        }
        
        return executedProcedure;
    }    
    
    public ArrayList summonAllTableNames(){
        ArrayList<String> allTableNames = new ArrayList<>();
        
        try{
            try(Connection conn = this.conn){                
                String[] types = {"TABLE"};
                ResultSet tablePull = this.conn.getMetaData().getTables(null, null, "%", types);
                while (tablePull.next()) {
                    allTableNames.add(tablePull.getString("TABLE_NAME"));
                }
            }
        }
        catch(SQLException SQLex){
            SQLex.printStackTrace();
            Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : summonTableFieldNames() method. SQL connection has encountered a problem. A request to get all the table names in the db was not processed correctly. \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", String.valueOf(SQLex.getErrorCode()), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
        }
        return allTableNames;
    }
    
    public ArrayList summonTableFieldNames(String tableName){
        ArrayList<String> allFieldNames = new ArrayList<>();
        
        try{
            try(Connection conn = this.conn){
                Statement St = conn.createStatement();
                ResultSet singleRecord = St.executeQuery(String.format("SELECT * FROM %s LIMIT 1", tableName));
                ResultSetMetaData ResultMetaData = singleRecord.getMetaData();
                for(int i = 1; i <= ResultMetaData.getColumnCount(); i++){
                    allFieldNames.add(ResultMetaData.getColumnName(i));
                }
            }
        }
        catch(SQLException SQLex){
            SQLex.printStackTrace();
            Logger_sqlite.log(Level.WARNING, String.format("@SqlConnectorWkd  : summonTableFieldNames() method. SQL connection has encountered a problem. A request to get all feild names in a table was not processed correctly. \n \t Error Code :  %s \n \t Exception Message :  %s \n \t Stack Trace :  %s \n", String.valueOf(SQLex.getErrorCode()), SQLex.getMessage(), Arrays.toString(SQLex.getStackTrace())));
        }
        return allFieldNames;
    }
    
    public static void main(String[] args) throws SQLException{
        //Pgrtest.
    }
    
}
