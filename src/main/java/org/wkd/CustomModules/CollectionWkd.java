/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.wkd.CustomModules;

import com.google.common.collect.Comparators;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 *
 * @author jacko
 */
public class CollectionWkd {
    
    
    public static Boolean checkGalacticArrayIsSorted(ArrayList<String> any){
       Boolean sorted = false;
       CopyOnWriteArrayList tempHolder = new CopyOnWriteArrayList();
       Boolean moveToNextArrayList = true;
       
       if(any.size() <= 6000){
           sorted = Comparators.isInOrder(any, Comparator.naturalOrder());
       }
       else{
          List<String> turnicated = any;          
          
          do{
             List<String> unitArray = new ArrayList();
             if(!turnicated.isEmpty()){
                 if(turnicated.size() >= 6001){
                    unitArray = turnicated.subList(0, 6001);
                    turnicated = turnicated.subList(6001, turnicated.size());
                 }
                 else{
                    unitArray = turnicated.subList(0, turnicated.size());
                    turnicated.clear();
                 }
             }                 
             
             if(Comparators.isInOrder(unitArray, Comparator.naturalOrder()))
                 tempHolder.addAll(unitArray);                
             else{
                 moveToNextArrayList = false;
             }
          }
          while(moveToNextArrayList &&  tempHolder.size() == any.size());
          
          sorted = moveToNextArrayList;
       }
       
       return sorted;
    }
    
    public static Boolean checkGalacticArrayIsSorted(List<Integer> any){
       Boolean sorted = false;
       CopyOnWriteArrayList tempHolder = new CopyOnWriteArrayList();
       Boolean moveToNextArrayList = true;
       
       if(any.size() <= 6000){
           sorted = Comparators.isInOrder(any, Comparator.naturalOrder());
       }
       else{
          List<Integer> turnicated = any;          
          
          do{
             List<Integer> unitArray = new ArrayList();
             if(!turnicated.isEmpty()){
                 if(turnicated.size() >= 6001){
                    unitArray = turnicated.subList(0, 6001);
                    turnicated = turnicated.subList(6001, turnicated.size());
                 }
                 else{
                    unitArray = turnicated.subList(0, turnicated.size());
                    turnicated.clear();
                 }
             }                 
             
             if(Comparators.isInOrder(unitArray, Comparator.naturalOrder()))
                 tempHolder.addAll(unitArray);                
             else{
                 moveToNextArrayList = false;
             }
          }
          while(moveToNextArrayList &&  tempHolder.size() == any.size());
          
          sorted = moveToNextArrayList;
       }
       
       
       return sorted;
    }
    
}
