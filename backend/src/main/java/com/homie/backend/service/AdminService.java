package com.homie.backend.service;

import com.homie.backend.entity.*;
import com.homie.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;

@Service @RequiredArgsConstructor
public class AdminService {
    private final UserRepository users;
    private final PostRepository posts;
    private final ReelRepository reels;
    private final StoryRepository stories;
    private final PostCommentRepository comments;
    private final PostLikeRepository postLikes;
    private final PostSaveRepository saves;
    private final ReelLikeRepository reelLikes;
    private final AccountDataDeletionService accountDeletion;
    private final AdminActivityLogRepository logs;
    private final ContentReportRepository reports;
    @Value("${homie.support.email:}") private String supportEmail;

    public record UserView(Long id, String username, String email, String name, String bio, String profile, Instant createdAt,
                           String accountStatus, String role, String suspensionReason, Instant suspendedAt,
                           Long suspendedByAdminId, String suspendedByAdminEmail) {}
    public record ContentView(Long id, String type, Long ownerId, String username, String email, String profile,
                              String caption, String media, Instant createdAt, Long views) {}
    public record ReportView(Long id, Long reporterId, String reporterEmail, String targetType, Long targetId,
                             Long targetOwnerId, String reason, String details, String status, String decision,
                             Instant createdAt, Instant reviewedAt) {}

    public Map<String,Object> dashboard() {
        return Map.of("totalUsers", users.count(), "activeUsers", users.countByAccountStatus("ACTIVE"),
                "suspendedUsers", users.countByAccountStatus("SUSPENDED"), "totalPosts", posts.count(),
                "totalReels", reels.count(), "totalStories", stories.count(), "pendingReports", reports.countByStatus("PENDING"),
                "supportEmail", supportEmail);
    }
    public Page<UserView> users(String q, int page, int size, boolean suspendedOnly) {
        Pageable pageable = page(page,size);
        Page<User> result = suspendedOnly ? (q == null || q.isBlank() ? users.findByAccountStatus("SUSPENDED", pageable) : users.findByAccountStatusAndUsernameContainingIgnoreCaseOrAccountStatusAndEmailContainingIgnoreCase("SUSPENDED", q.trim(), "SUSPENDED", q.trim(), pageable)) :
                (q == null || q.isBlank() ? users.findAll(pageable) : findUsers(q, pageable));
        return result.map(this::userView);
    }
    private Page<User> findUsers(String query, Pageable pageable) {
        String term = query.trim();
        if (term.matches("\\d+")) {
            User u = users.findById(Long.valueOf(term)).orElse(null);
            return new PageImpl<>(u == null ? java.util.List.of() : java.util.List.of(u), pageable, u == null ? 0 : 1);
        }
        return users.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(term, term, pageable);
    }
    public UserView getUser(Long id) { return userView(requireUser(id)); }
    @Transactional public UserView suspend(String email, Long id, String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 1000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A reason of at most 1000 characters is required");
        User admin = admin(email), target = requireUser(id);
        if (admin.getId().equals(id)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You cannot suspend your own administrator account");
        if ("ADMIN".equals(target.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator accounts cannot be suspended through user moderation");
        target.setAccountStatus("SUSPENDED"); target.setSuspensionReason(reason.trim()); target.setSuspendedAt(Instant.now());
        target.setSuspendedByAdminId(admin.getId()); target.setSuspendedByAdminEmail(admin.getEmail()); target.setTokenVersion(target.getTokenVersion()+1);
        log(admin,"USER_SUSPENDED","USER",id,target.getUsername(),reason); return userView(users.save(target));
    }
    @Transactional public UserView reactivate(String email, Long id) {
        User admin=admin(email), target=requireUser(id); target.setAccountStatus("ACTIVE"); target.setSuspensionReason(null); target.setSuspendedAt(null); target.setSuspendedByAdminId(null); target.setSuspendedByAdminEmail(null); target.setTokenVersion(target.getTokenVersion()+1);
        log(admin,"USER_REACTIVATED","USER",id,target.getUsername(),null); return userView(users.save(target));
    }
    @Transactional public void deleteUser(String email, Long id, String reason) {
        requireReason(reason);
        User admin=admin(email), target=requireUser(id);
        if (admin.getId().equals(id)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You cannot delete your own administrator account");
        if ("ADMIN".equals(target.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator accounts cannot be deleted through user moderation");
        String label=target.getUsername(); log(admin,"USER_DELETED","USER",id,label,reason); accountDeletion.deleteOwnAccount(target.getEmail());
    }
    public Page<ContentView> content(String type, String query, int page, int size) {
        Pageable p=page(page,size); String t=type.toUpperCase(Locale.ROOT);
        String q=query == null ? "" : query.trim();
        return switch(t) {
            case "POST" -> (q.isEmpty()?posts.findAllByOrderByCreatedAtDesc(p):posts.findByUser_UsernameContainingIgnoreCaseOrderByCreatedAtDesc(q,p)).map(x -> content(x.getId(),t,x.getUser(),x.getCaption(),x.getImage(),x.getCreatedAt(),null));
            case "REEL" -> (q.isEmpty()?reels.findAllByOrderByCreatedAtDesc(p):reels.findByUser_UsernameContainingIgnoreCaseOrderByCreatedAtDesc(q,p)).map(x -> content(x.getId(),t,x.getUser(),x.getCaption(),x.getVideo(),x.getCreatedAt(),x.getViews()));
            case "STORY" -> (q.isEmpty()?stories.findAllByCreatedAtAfterOrderByCreatedAtDesc(Instant.now().minusSeconds(86400),p):stories.findByCreatedAtAfterAndUser_UsernameContainingIgnoreCaseOrderByCreatedAtDesc(Instant.now().minusSeconds(86400),q,p)).map(x -> content(x.getId(),t,x.getUser(),"",x.getImage(),x.getCreatedAt(),null));
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported content type");
        };
    }
    @Transactional public void removeContent(String email,String type,Long id,String reason) {
        requireReason(reason);
        User admin=admin(email); String t=type.toUpperCase(Locale.ROOT); String owner;
        if (t.equals("POSTS")) t="POST"; else if (t.equals("REELS")) t="REEL"; else if (t.equals("STORIES")) t="STORY";
        switch(t) {
            case "POST" -> { Post x=posts.findById(id).orElseThrow(()->missing("Post")); owner=x.getUser().getUsername(); postLikes.deleteAllByPost_Id(id); saves.deleteAllByPost_Id(id); comments.deleteAllByPost_Id(id); posts.delete(x); }
            case "REEL" -> { Reel x=reels.findById(id).orElseThrow(()->missing("Reel")); owner=x.getUser().getUsername(); reelLikes.deleteAllByReel_Id(id); reels.delete(x); }
            case "STORY" -> { Story x=stories.findById(id).orElseThrow(()->missing("Story")); owner=x.getUser().getUsername(); stories.delete(x); }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported content type");
        }
        log(admin,t+"_REMOVED",t,id,owner,reason);
    }
    @Transactional public ReportView submitReport(String email,String type,Long id,String reason,String details) {
        User reporter=requireUserByEmail(email); String t=type.toUpperCase(Locale.ROOT);
        if (!java.util.Set.of("USER","POST","REEL","STORY").contains(t) || !java.util.Set.of("SPAM","HARASSMENT","INAPPROPRIATE_CONTENT","IMPERSONATION","FAKE_ACCOUNT","OTHER").contains(reason)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported report target or reason");
        Long owner=switch(t) { case "USER" -> requireUser(id).getId(); case "POST" -> posts.findById(id).orElseThrow(()->missing("Post")).getUser().getId(); case "REEL" -> reels.findById(id).orElseThrow(()->missing("Reel")).getUser().getId(); default -> stories.findById(id).orElseThrow(()->missing("Story")).getUser().getId(); };
        if (owner.equals(reporter.getId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You cannot report your own account or content");
        ContentReport report=new ContentReport(); report.setReporterId(reporter.getId()); report.setReporterEmail(reporter.getEmail()); report.setTargetType(t); report.setTargetId(id); report.setTargetOwnerId(owner); report.setReason(reason); report.setDetails(details == null ? null : details.substring(0,Math.min(1000,details.length())));
        try { return reportView(reports.saveAndFlush(report)); } catch (org.springframework.dao.DataIntegrityViolationException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT,"You have already reported this item"); }
    }
    public Page<ReportView> reportList(String status,int page,int size) { return reports.findByStatusOrderByCreatedAtDesc(status == null ? "PENDING" : status.toUpperCase(Locale.ROOT),page(page,size)).map(this::reportView); }
    @Transactional public ReportView decideReport(String email,Long id,String decision,boolean dismiss) {
        User admin=admin(email); ContentReport r=reports.findById(id).orElseThrow(()->missing("Report"));
        if (!"PENDING".equals(r.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Report has already been reviewed");
        r.setStatus(dismiss?"DISMISSED":"REVIEWED"); r.setDecision(decision); r.setReviewedByAdminId(admin.getId()); r.setReviewedByAdminEmail(admin.getEmail()); r.setReviewedAt(Instant.now());
        log(admin,dismiss?"REPORT_DISMISSED":"REPORT_REVIEWED","REPORT",id,r.getTargetType()+"#"+r.getTargetId(),decision); return reportView(reports.save(r));
    }
    public Page<AdminActivityLog> activity(int page,int size) { return logs.findAllByOrderByCreatedAtDesc(page(page,size)); }

    private void log(User admin,String action,String type,Long targetId,String label,String reason) { AdminActivityLog l=new AdminActivityLog(); l.setAdminId(admin.getId()); l.setAdminEmail(admin.getEmail()); l.setActionType(action); l.setTargetType(type); l.setTargetId(targetId); l.setTargetLabel(label); l.setReason(reason); logs.save(l); }
    private void requireReason(String reason) { if(reason==null||reason.isBlank()||reason.length()>1000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A reason of at most 1000 characters is required"); }
    private User admin(String email) { User u=requireUserByEmail(email); if (!"ADMIN".equals(u.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator access required"); return u; }
    private User requireUserByEmail(String email) { return users.findByEmailIgnoreCase(email).orElseThrow(()->missing("User")); }
    private User requireUser(Long id) { return users.findById(id).orElseThrow(()->missing("User")); }
    private ResponseStatusException missing(String name) { return new ResponseStatusException(HttpStatus.NOT_FOUND,name+" not found"); }
    private Pageable page(int page,int size) { if(page<0||size<1||size>100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid pagination"); return PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"id")); }
    private UserView userView(User u) { return new UserView(u.getId(),u.getUsername(),u.getEmail(),u.getName(),u.getBio(),u.getProfile(),u.getCreatedAt(),u.getAccountStatus(),u.getRole(),u.getSuspensionReason(),u.getSuspendedAt(),u.getSuspendedByAdminId(),u.getSuspendedByAdminEmail()); }
    private ContentView content(Long id,String type,User u,String caption,String media,Instant createdAt,Long views) { return new ContentView(id,type,u.getId(),u.getUsername(),u.getEmail(),u.getProfile(),caption,media,createdAt,views); }
    private ReportView reportView(ContentReport r) { return new ReportView(r.getId(),r.getReporterId(),r.getReporterEmail(),r.getTargetType(),r.getTargetId(),r.getTargetOwnerId(),r.getReason(),r.getDetails(),r.getStatus(),r.getDecision(),r.getCreatedAt(),r.getReviewedAt()); }
}
