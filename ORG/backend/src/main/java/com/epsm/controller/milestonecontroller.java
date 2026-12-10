package com.epsm.controller;

import com.epsm.dto.apires;
import com.epsm.dto.milestonedto;
import com.epsm.model.milestone;
import com.epsm.repository.milestonerepo;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

// 1. milestone controller - endpoints for tracking project milestones
@RestController
@RequestMapping("/api/v1/milestones")
public class milestonecontroller {

    private final milestonerepo repo;

    public milestonecontroller(milestonerepo repo) {
        this.repo = repo;
    }

    // 2. get all milestones
    @GetMapping
    public ResponseEntity<apires<List<milestonedto.Res>>> getAll() {
        List<milestonedto.Res> list = repo.findAll()
                .stream()
                .map(milestonedto.Res::from)
                .toList();
        return ResponseEntity.ok(apires.ok("Milestones fetched", list));
    }

    // 3. get milestones by project code
    @GetMapping("/project/{code}")
    public ResponseEntity<apires<List<milestonedto.Res>>> getByProject(@PathVariable String code) {
        List<milestonedto.Res> list = repo.findByProjectCode(code)
                .stream()
                .map(milestonedto.Res::from)
                .toList();
        return ResponseEntity.ok(apires.ok("Project milestones fetched", list));
    }

    // 4. create new milestone
    @PostMapping
    public ResponseEntity<apires<milestonedto.Res>> create(@Valid @RequestBody milestonedto.Req req) {
        milestone m = new milestone(
                req.getProjectCode(),
                req.getTitle(),
                req.getDescription(),
                req.getOwner(),
                req.getTargetDate(),
                req.getStatus() != null ? req.getStatus() : "IN_PROGRESS",
                req.getProgress() != null ? req.getProgress() : 0
        );
        milestone saved = repo.save(m);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apires.ok("Milestone created successfully", milestonedto.Res.from(saved)));
    }

    // 5. update milestone progress and status
    @RequestMapping(value = "/{id}/progress", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public ResponseEntity<apires<milestonedto.Res>> updateProgress(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body
    ) {
        Optional<milestone> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(apires.err("Milestone not found with id: " + id));
        }

        milestone m = opt.get();
        if (body.get("progress") instanceof Number num) {
            int clamped = Math.max(0, Math.min(100, num.intValue()));
            m.setProgress(clamped);
            m.setStatus(clamped == 100 ? "COMPLETED" : "IN_PROGRESS");
        }
        if (body.get("status") instanceof String status && !status.isBlank()) {
            m.setStatus(status.toUpperCase());
        }

        milestone saved = repo.save(m);
        return ResponseEntity.ok(apires.ok("Milestone progress updated", milestonedto.Res.from(saved)));
    }
}
