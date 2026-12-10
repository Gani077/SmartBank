package com.smartbank.config;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component
public class DemoRateLimit extends OncePerRequestFilter {
    private final boolean enabled;
    private long minute=-1;
    private int logins, registrations;
    public DemoRateLimit(@Value("${SMARTBANK_PUBLIC_DEMO:false}") boolean enabled){this.enabled=enabled;}
    private synchronized boolean allow(boolean registration){long now=System.currentTimeMillis()/60000;if(now!=minute){minute=now;logins=registrations=0;}return registration?++registrations<=15:++logins<=60;}
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
        String path=req.getRequestURI();boolean registration=path.equals("/api/v1/auth/register");
        if(enabled&&"POST".equals(req.getMethod())&&(registration||path.equals("/api/v1/auth/login"))&&!allow(registration)){res.setStatus(429);res.setContentType("application/json");res.setHeader("Retry-After","60");res.getWriter().write("{\"message\":\"Demo rate limit reached. Try again in a minute.\"}");return;}chain.doFilter(req,res);
    }
}
