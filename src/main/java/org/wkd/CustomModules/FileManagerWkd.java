/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.CustomModules;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author jacko
 */
public class FileManagerWkd {
    
    private String path = "";
    
    public FileManagerWkd(String path){
        this.path = path;
    }

    public void setPath(String path){
        if(!path.isBlank() && !this.path.equals(path)){
            this.path = path;
        }
    }
    
    public boolean write(String writeText){
        boolean written = false;
        
        try {
            File f = new File(this.path);
            Long lastModfied = f.lastModified();
            
            if(f.exists() && f.canWrite()){
                FileWriter fw = new FileWriter(f);
                BufferedWriter writer = new BufferedWriter(fw);

                try (writer) {
                    writer.newLine();
                    writer.append(writeText);
                }
                
                if(f.setLastModified(LocalDateTime.now().toEpochSecond(ZoneOffset.UTC)) && lastModfied != f.lastModified())
                    written = true;
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
        
        return written;
    }
    
    public String read(){
        String read = "";
        
        try {
            File f = new File(this.path);
            
            if(f.exists() && f.canRead()){
                FileReader fr = new FileReader(f);
                BufferedReader reader = new BufferedReader(fr);
            
                try (reader) {
                    read = reader.readLine();
                    System.out.println(reader.readLine());
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        
        return read;
    }
    
    public boolean setAsReadOnly(){
        boolean set = false;
        
        try{
            File f = new File(this.path);
            
            if(f.exists() && f.canWrite()){
                set = f.setReadOnly();
            }
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return set;
    }

    public boolean createDir(){
        boolean created = false;
        
        try{
            File f = new File(this.path);
            
            if(f.isDirectory()){
                created = f.mkdir();
            }
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return created;
    }
    
    public boolean createFileInDir(){
        boolean created = false;
        
        try{
            File f = new File(this.path);
            
            created = f.createNewFile();
            
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return created;
    }
    
    public boolean createFileInDir(String name){
        boolean created = false;
        
        try{
            this.path += String.format("//%s", name);
            File f = new File(this.path);
            
            created = f.createNewFile();
            
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return created;
    }
    
    public boolean createDirThenCreateFileInDir(String name){
        boolean created = false;
        
        try{
            File f = new File(this.path);
            
            if(f.isDirectory()){
                if(this.createDir())
                    created = this.createFileInDir(name);
            }
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return created;
    }
    
    public boolean findFileInDir(String name){
        boolean found = false;
        
        try{
            File f = new File(this.path);
            
            if(f.exists() && f.isDirectory()){
                List find = List.of(f.listFiles((File x)-> x.getName().startsWith(name)));
                
                if(!find.isEmpty())
                    found = true;
            }
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return found;
    }
    
    public HashMap fileAccessControl(boolean makeReadable, boolean makeWritable, boolean makeExecutable, boolean strict){
        HashMap<String, Boolean> set = new HashMap(Map.of("writable", false, "readable", false, "executable", false));
        
        try{
            File f = new File(this.path);
            
            if(f.exists()){  
                
                if(makeReadable && !f.canRead())
                    if(strict) f.setReadable(makeReadable, true); else f.setReadable(makeReadable);
                else if(!makeReadable && f.canRead())
                    if(strict) f.setReadable(makeReadable, true); else f.setReadable(makeReadable);
                
                if(makeWritable && !f.canWrite())
                    if(strict) f.setWritable(makeWritable, true); else f.setWritable(makeWritable);
                else if(!makeWritable && f.canWrite())
                    if(strict) f.setWritable(makeWritable, true); else f.setWritable(makeWritable);
                
                if(makeExecutable && !f.canExecute())
                    if(strict) f.setExecutable(makeExecutable, true); else f.setExecutable(makeExecutable);
                else if(!makeExecutable && f.canExecute())
                    if(strict) f.setExecutable(makeExecutable, true); else f.setExecutable(makeExecutable);
                
                set.replace("writable", f.canWrite());
                set.replace("readable", f.canRead());
                set.replace("executable", f.canExecute());                
            }
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return set;
    }
    
    public List getAllFilesInDir(boolean withDirectories){
        List members = new ArrayList();
        
        try{
            File f = new File(this.path);
            
            if(f.exists()){
                members = withDirectories ? List.of(f.list()) : List.of(f.listFiles());
            }
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return members;
    }
    
    public Map getMeta(){
        Map meta = new HashMap();
        
        try{
            File f = new File(this.path);

            if (f.exists()) {
                String extension = "";

                int dotIndex = f.getName().lastIndexOf('.');
                if (dotIndex > 0 && dotIndex < f.getName().length() - 1) {
                    extension = f.getName().substring(dotIndex + 1);
                }

                meta.put("exists", f.exists());
                meta.put("name", f.getName());
                meta.put("extension", extension);
                meta.put("parent", f.getParent());
                meta.put("size", f.length() / 1000000 + " MB");
                meta.put("totalSpace", f.getTotalSpace() / 1000000 + " MB");
                meta.put("freeSpace", f.getFreeSpace() / 1000000 + " MB");
                meta.put("usableSpace", f.getUsableSpace() / 1000000 + " MB");
                meta.put("readable", f.canRead());
                meta.put("writable", f.canWrite());
                meta.put("executable", f.canExecute());
                meta.put("childFiles", f.listFiles());
                meta.put("isHidden", f.isHidden());
                meta.put("isFile", f.isFile());
                meta.put("isDiractory", f.isDirectory());
                meta.put("lastModified", new Date(f.lastModified()));
                meta.put("relativePath", f.getPath());
                meta.put("absolutePath", f.getAbsolutePath());
            }
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
        return meta;
    }
    
    public boolean rename(String newName){
        boolean set = false;

        try {
            File f = new File(this.path);

            if (f.exists()) {
                String formerName = f.getName();
                String newPath = this.path.contains(formerName) ? this.path.replaceAll(formerName, newName) : this.path;
                set = f.renameTo(new File(newPath));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        return set;
    }
    
    public boolean delete(){
        boolean deleted = false;

        try {
            File f = new File(this.path);

            if (f.exists()) {
                deleted = f.delete();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        return deleted;
    }
    
    
    public static void main(String[] args){
        /*wkdFileManager st = new wkdFileManager("C:\\Users\\jacko\\OneDrive\\Desktop");
        // "serverKeys.txt"
        
        System.out.println(st.createFileInDir("clouded.txt"));
        //if(why){
            System.out.println(st.getMeta());
        //}
        //System.out.println(st.delete());
        System.out.println(st.rename("inv"));
        System.out.println("exists ???   " + st.getMeta());
        */
    }
}
