
package org.wkd.query.DBqueryHelperServlet;

import org.wkd.CustomModules.SqlConnectorWkd;
import javax.servlet.RequestDispatcher;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.websocket.server.ServerEndpoint;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author jacko
 */

public class DBqueryHelperLedge extends HttpServlet {
    /*
    protected void processRequest(HttpServletRequest req, HttpServletResponse resp)
                throws ServletException, IOException {
        System.err.println("@process parameter  \t" + req.getParameterMap() + "\n");
    }
    */
    
    @Override
    protected void doGet(HttpServletRequest Req, HttpServletResponse Resp){
        try{
            System.err.println("@GET parameter  \t" + Req.getParameterMap() + "\n");
            Resp.setContentType("text/html");
            Resp.sendRedirect("");
            PrintWriter out = Resp.getWriter();
            out.write("this is GET RESPONSE");
        }
        catch(Exception ex){
            ex.printStackTrace();
        }
        
    }

    @Override
    protected void doPost(HttpServletRequest Req, HttpServletResponse Resp){
        try{
            System.err.println("@POST parameter  \t" + Req.getParameterMap() + "\n");
            HashMap reqParams = (HashMap)Req.getParameterMap();
            System.err.println("parameter hashmap  \t" + reqParams);
            SqlConnectorWkd puller = new SqlConnectorWkd();
            // user_managment_yourcircle     user_managment_main_post
            try{
                ResultSet allCircleMembers = puller.simplePull("SELECT * FROM user_managment_yourcircle WHERE UID =" + reqParams.get("circlesFor"), true, false);
                HashMap<String, ResultSet> circleMemberIDPostPair = new HashMap<>();
                
                while(allCircleMembers.next()){
                    int memberId = allCircleMembers.getInt("id");
                    ResultSet thisMemeberPosts = new SqlConnectorWkd().simplePull("SELECT * user_managment_main_post WHERE MposterID =" + memberId, true, false);
                    circleMemberIDPostPair.put(String.valueOf(memberId), thisMemeberPosts);
                }
                
                System.out.println(circleMemberIDPostPair);
                
                Resp.setContentType("text/html");
                PrintWriter out = Resp.getWriter();
                out.write("DBqueryHelperLedge says : << GOT YOUR SIGNAL >>");
            }
            catch(SQLException sqlEx){
                sqlEx.printStackTrace();
                Logger.getLogger(Logger.GLOBAL_LOGGER_NAME).log(Level.WARNING, "@DBqueryHelper :: DBqueryHelperLedge(Servlet) | Couldn't pull circle members posts for the user in the request parameter.");
            }
        }
        catch(Exception ex){
            ex.printStackTrace();        
        }
    }

    /**
     * Returns a short description of the servlet.
     *
     * @return a String containing servlet description
     */
    @Override
    public String getServletInfo() {
        return "Short description";
    }// </editor-fold>

}
