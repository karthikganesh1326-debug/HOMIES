package com.homie.backend.controller;

import com.homie.backend.dto.AdminRequests.*;
import com.homie.backend.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/admin") @RequiredArgsConstructor
public class AdminController {
    private final AdminService admin;
    @GetMapping("/dashboard") public Map<String,Object> dashboard() { return admin.dashboard(); }
    @GetMapping("/users") public Page<AdminService.UserView> users(@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return admin.users(q,page,size,false); }
    @GetMapping("/users/{id}") public AdminService.UserView user(@PathVariable Long id) { return admin.getUser(id); }
    @PostMapping("/users/{id}/suspend") public AdminService.UserView suspend(@PathVariable Long id,@Valid @RequestBody ReasonRequest req,Authentication auth) { return admin.suspend(auth.getName(),id,req.reason()); }
    @PostMapping("/users/{id}/reactivate") public AdminService.UserView reactivate(@PathVariable Long id,Authentication auth) { return admin.reactivate(auth.getName(),id); }
    @DeleteMapping("/users/{id}") public void deleteUser(@PathVariable Long id,@RequestBody(required=false) ReasonRequest req,Authentication auth) { admin.deleteUser(auth.getName(),id,req==null?null:req.reason()); }
    @GetMapping("/suspended-users") public Page<AdminService.UserView> suspended(@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return admin.users(q,page,size,true); }
    @GetMapping("/posts") public Page<AdminService.ContentView> posts(@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return admin.content("POST",q,page,size); }
    @GetMapping("/reels") public Page<AdminService.ContentView> reels(@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return admin.content("REEL",q,page,size); }
    @GetMapping("/stories") public Page<AdminService.ContentView> stories(@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return admin.content("STORY",q,page,size); }
    @DeleteMapping("/{type}/{id}") public void removeContent(@PathVariable String type,@PathVariable Long id,@RequestBody(required=false) ReasonRequest req,Authentication auth) { admin.removeContent(auth.getName(),type,id,req==null?null:req.reason()); }
    @GetMapping("/reports") public Page<AdminService.ReportView> reports(@RequestParam(defaultValue="PENDING") String status,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return admin.reportList(status,page,size); }
    @PostMapping("/reports/{id}/review") public AdminService.ReportView review(@PathVariable Long id,@Valid @RequestBody ReportDecisionRequest req,Authentication auth) { return admin.decideReport(auth.getName(),id,req.decision(),false); }
    @PostMapping("/reports/{id}/dismiss") public AdminService.ReportView dismiss(@PathVariable Long id,@Valid @RequestBody ReportDecisionRequest req,Authentication auth) { return admin.decideReport(auth.getName(),id,req.decision(),true); }
    @GetMapping("/activity") public Page<?> activity(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size) { return admin.activity(page,size); }
}
