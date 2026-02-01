/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package org.wkd.I_Utility;

import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 *
 * @author aashengo
 */
public interface HttpResponseConfig{
    HttpServletResponse ConfigHttpResponseHeader(ServletResponse sResp, HttpServletResponse Resp, HttpServletRequest Req);
}
