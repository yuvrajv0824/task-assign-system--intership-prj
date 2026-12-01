package com.epsm.controller;

import com.epsm.dto.apires;
import com.epsm.dto.projectdto;
import com.epsm.model.project;
import com.epsm.repository.projectrepo;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// 1. project controller - rest endpoints for projects
@RestController
@RequestMapping("/api/v1/projects")
public class projectcontroller {

    private final projectrepo repo;

    public projectcontroller(projectrepo repo) {
        this.repo = repo;
    }

    // 2. get all projects
    @GetMapping
    public ResponseEntity<apires<List<projectdto.Res>>> getAll() {
        List<projectdto.Res> list = repo.findAll()
                .stream()
                .map(projectdto.Res::from)
                .toList();
        return ResponseEntity.ok(apires.ok("Projects fetched", list));
    }

    // 3. create new project
    @PostMapping
    public ResponseEntity<apires<projectdto.Res>> create(@Valid @RequestBody projectdto.Req req) {
        project p = new project(
                req.getCode().toUpperCase(),
                req.getName(),
                req.getDescription(),
                req.getLead(),
                req.getHealth() != null ? req.getHealth() : "ON_TRACK",
                req.getProgress() != null ? req.getProgress() : 0,
                req.getDueDate(),
                req.getStatus() != null ? req.getStatus() : "ACTIVE"
        );

        project saved = repo.save(p);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apires.ok("Project created successfully", projectdto.Res.from(saved)));
    }

    // 4. get single project by id
    @GetMapping("/{id}")
    public ResponseEntity<apires<projectdto.Res>> getById(@PathVariable Long id) {
        Optional<project> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(apires.err("Project not found with id: " + id));
        }
        return ResponseEntity.ok(apires.ok("Project fetched", projectdto.Res.from(opt.get())));
    }

    // 5. update project progress and recalculate health status
    @RequestMapping(value = "/{id}/progress", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public ResponseEntity<apires<projectdto.Res>> updateProgress(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body
    ) {
        Optional<project> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(apires.err("Project not found with id: " + id));
        }

        project p = opt.get();
        if (body.get("progress") instanceof Number num) {
            int clamped = Math.max(0, Math.min(100, num.intValue()));
            p.setProgress(clamped);
            if (clamped == 100) {
                p.setStatus("COMPLETED");
            }
        }

        if (body.get("health") instanceof String health && !health.isBlank()) {
            p.setHealth(health.toUpperCase());
        } else {
            boolean pastDue = p.getDueDate() != null && p.getDueDate().isBefore(LocalDate.now());
            int prog = p.getProgress() != null ? p.getProgress() : 0;
            if (pastDue && prog < 100) {
                p.setHealth(prog < 50 ? "DELAYED" : "AT_RISK");
            } else {
                p.setHealth(prog < 35 ? "AT_RISK" : "ON_TRACK");
            }
        }

        if (body.get("status") instanceof String status && !status.isBlank()) {
            p.setStatus(status.toUpperCase());
        }

        project saved = repo.save(p);
        return ResponseEntity.ok(apires.ok("Project progress updated", projectdto.Res.from(saved)));
    }
}
