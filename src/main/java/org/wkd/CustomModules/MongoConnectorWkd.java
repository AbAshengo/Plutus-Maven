/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.CustomModules;

import org.wkd.Constants.AllLogTypes;
import org.wkd.Constants.LoggableTypes;
import org.wkd.CustomModules.LogManagerWkd;
import org.wkd.I_Utility.E_LogLevels;
import com.mongodb.MongoClient;
import com.mongodb.MongoClientOptions;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import java.util.logging.Logger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.NoSuchElementException;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.json.JSONObject;


public class MongoConnectorWkd {

        private static MongoClient conn_init;
        private static MongoClientOptions mongoDBopts;
        public final MongoClient conn = conn_init;
        private String databaseInUse = "test";
        public boolean verifyTransactionSuccess = false;
        public static Logger mLog = Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);;
    
        static{
            try {
                mongoDBopts = MongoClientOptions.builder()
                    .connectionsPerHost(5)
                    .maxWaitTime(10)
                    .build();
            
                conn_init = new MongoClient("localhost:27017", mongoDBopts);
            } catch (Exception ex) {
                LogManagerWkd.logRecord(ex, AllLogTypes.MongoConnectorException, new String[]{"MongoConnectorWkd", "MongoConnectorWkd", null, E_LogLevels.SEVERE.toString()});
            }
        }
                
        public String getdatabaseInUse(){
            return this.databaseInUse;
        }
        
        public boolean setdatabaseInUse(String databaseToUse){
            boolean databaseSet = false;
            this.databaseInUse = databaseToUse;
            if(this.databaseInUse.equals(databaseToUse))
                databaseSet = true;
                
            return databaseSet;
        }
        
        public MongoConnectorWkd(){
        }
        
        private boolean openConnIfClosed(){
            boolean successful = false;
            
            try{
                conn.getCredential();
            }
            catch(IllegalStateException ex){
                conn_init = new MongoClient("localhost:27017", mongoDBopts);
                successful = true;
            }
            
            return successful;
        }
        
        public HashMap getMeta(){
            HashMap<String, LinkedList> resp = new HashMap();
            if(conn != null){
                MongoCursor cr = conn.listDatabaseNames().cursor();
                LinkedList databases = new LinkedList();
                LinkedList collections = new LinkedList();
                while (cr.hasNext()) {
                    databases.add(cr.tryNext());
                }
                 
                if(!databases.isEmpty())
                    databases.forEach(dbs->{ 
                        MongoDatabase database = conn.getDatabase(dbs.toString());
                        MongoCursor crs = database.listCollectionNames().iterator();
                        crs.forEachRemaining(y->{
                            try{
                                HashMap<String, Long> collectionWithDocumentCount = new HashMap();
                                collectionWithDocumentCount.put(y.toString(), database.getCollection(y.toString()).countDocuments());
                                collections.add(collectionWithDocumentCount);
                            }
                            catch(NoSuchElementException ex){
                                LogManagerWkd.logRecord(ex, AllLogTypes.storeAnnouncementScheduleDocumentNotCreated, new String[]{"MongoConnectorWkd", "getMeta"});
                            }
                        });
                        
                        if (!resp.containsKey(dbs.toString())) 
                            resp.put(dbs.toString(), collections);
                        else {
                            resp.replace(dbs.toString(), collections);
                        }
                    });
                        
                resp.put("databases", databases);
            }
            
            return resp;
        }
        
        public Document createDoc(HashMap<String, Object> documentFieldData){
            Document doc = new Document();
            documentFieldData.forEach((ky, val)->{
                doc.append(ky, val);                
            });
            
            return doc;
        }
        
        public JSONObject pullDoc(String Collection, Bson criteria){
            JSONObject resp = new JSONObject();
            
            try{
                if(conn != null){
                    this.openConnIfClosed();
                    try(conn){                        
                        MongoDatabase databaseTarget = conn.getDatabase(this.databaseInUse);
                        MongoCollection collectionTarget = databaseTarget.getCollection(Collection);
                        MongoCursor cr = collectionTarget.find(criteria).cursor();
                        if(cr == null)
                            cr = collectionTarget.find(criteria).iterator();
                        if(cr.hasNext()){
                            while(cr.hasNext()){
                                JSONObject eachResult = new JSONObject((Document)cr.next());
                                eachResult.keySet().forEach(ky->{
                                    resp.append(ky, eachResult.get(ky));
                                });
                            }
                        }
                    }
                } 
            }
            catch(Exception ex){
                conn.close();
                ex.printStackTrace();
            }
                    
            return resp;
        }
        
        public JSONObject pushDoc(String Collection, ArrayList<HashMap<String, Object>> documentsToInsert){
            JSONObject resp = new JSONObject();
            
            try{
                if(conn != null){
                    try(conn){
                        MongoDatabase databaseTarget = conn.getDatabase(this.databaseInUse);
                        MongoCollection collectionTarget = databaseTarget.getCollection(Collection);

                        if(!documentsToInsert.isEmpty())
                            if (documentsToInsert.size() <= 1) {
                                Document doc = new Document();
                                HashMap<String, Object> toInsert = documentsToInsert.get(0);
                                toInsert.keySet().forEach(ky -> {
                                    doc.append(ky, toInsert.get(ky));
                                });

                                if (!verifyTransactionSuccess) {
                                    collectionTarget.insertOne(doc);
                                } else {
                                    collectionTarget.insertOne(doc);
                                    resp = this.pullDoc(Collection, doc);
                                }
                                resp.append("outcome", "successful");
                            } 
                            else {
                                ArrayList<Document> toInsert = new ArrayList();
                                documentsToInsert.forEach(doc -> {
                                    doc.forEach((ky, val) -> {
                                        Document insertDoc = new Document();
                                        insertDoc.append(ky, val);
                                        toInsert.add(insertDoc);
                                    });
                                });

                                if (!toInsert.isEmpty()) {
                                    if (!verifyTransactionSuccess) {
                                        collectionTarget.insertMany(toInsert);
                                    } 
                                    else {
                                        collectionTarget.insertMany(toInsert);
                                        LinkedList<JSONObject> pulledBackAfterInsertList = new LinkedList();
                                        toInsert.forEach(doc->{
                                            JSONObject eachPull = this.pullDoc(Collection, doc);
                                            pulledBackAfterInsertList.add(eachPull);
                                        });  

                                        if(!pulledBackAfterInsertList.isEmpty())
                                            resp.append("results", pulledBackAfterInsertList);
                                    }
                                    resp.append("outcome", "successful");
                                }
                            }
                    }
                } 
            }
            catch(Exception ex){
                conn.close();
                ex.printStackTrace();
            }
                    
            return resp;
        }
        
        public JSONObject updateDoc(String Collection, Bson criteria, HashMap<String, Object> updatedFieldValuePair){
            JSONObject resp = new JSONObject();
            
            try{
                if(conn != null){
                    try(conn){
                        MongoDatabase databaseTarget = conn.getDatabase(this.databaseInUse);
                        MongoCollection collectionTarget = databaseTarget.getCollection(Collection);
                        ArrayList<Bson> updateFeildValueSet = new ArrayList();
                        updatedFieldValuePair.forEach((ky, val)->{
                            updateFeildValueSet.add(Updates.set(ky, val));
                        });

                        Bson updateToInsert = Updates.combine(updateFeildValueSet);
                        UpdateResult result = collectionTarget.updateOne(criteria, updateToInsert);
                        resp.append("outcome", result);
                    }
                    
                } 
            }
            catch(Exception ex){
                conn.close();
                ex.printStackTrace();
            }
                    
            return resp;
        }
        
        public JSONObject deleteDoc(String Collection, Bson criteria){
            JSONObject resp = new JSONObject();
            
            try{
                if(conn != null){
                    try(conn){
                        MongoDatabase databaseTarget = conn.getDatabase(this.databaseInUse);
                        MongoCollection collectionTarget = databaseTarget.getCollection(Collection);
                        DeleteResult result = collectionTarget.deleteOne(criteria);

                        resp.append("outcome", result);
                    }           
                } 
            }
            catch(Exception ex){
                conn.close();
                ex.printStackTrace();
            }
                    
            return resp;
        }
        
        public JSONObject deleteManyDoc(String Collection, ArrayList<Bson> documentsToDelete){
            JSONObject resp = new JSONObject();
            
            try{
                if(conn != null){
                    try(conn){
                        System.out.println("objection leading");
                        MongoDatabase databaseTarget = conn.getDatabase(this.databaseInUse);
                        MongoCollection collectionTarget = databaseTarget.getCollection(Collection);
                        LinkedList<DeleteResult> results = new LinkedList();
                        documentsToDelete.forEach(doc->{
                            DeleteResult result = collectionTarget.deleteMany(doc);
                            results.add(result);
                        });

                        resp.append("outcome", results);
                    }
                } 
            }
            catch(Exception ex){
                conn.close();
                ex.printStackTrace();
            }
                    
            return resp;
        }
        
        public static void main(String[] args){
            /*MongoConnectorWkd mongoWk = new MongoConnectorWkd();
            mongoWk.verifyTransactionSuccess = true;
                 
            HashMap<String, Object> inst = new HashMap();
            Document over = new Document();
            //inst.put("username", "gotit");
            inst.put("userAIM", "122");
            //inst.put("pendingRequests", new ArrayList(Arrays.asList("granted", "received")));
            
            System.out.println("objection leading");
            JSONObject f = mongoWk.updateDoc("users", eq("username", "gotit"), inst); // .deleteManyDoc("users", new ArrayList(Arrays.asList(eq("username", "gotit"))));
            f.keySet().forEach(a-> {
                System.out.println(String.format("\n \t court is : %s \t %s \n", a, f.get(a)));
            });
            */
        }
}
