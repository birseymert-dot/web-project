package com.mealscore.controller.admin;

import com.mealscore.dto.MenuDtos.AdminMenu;
import com.mealscore.dto.MenuDtos.MenuRequest;
import com.mealscore.service.AdminMenuService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/menus")
public class AdminMenuController {

    private final AdminMenuService adminMenuService;

    public AdminMenuController(AdminMenuService adminMenuService) {
        this.adminMenuService = adminMenuService;
    }

    /** All menus (newest first), or the menus between from and to (oldest first). */
    @GetMapping
    public List<AdminMenu> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return adminMenuService.list(from, to);
    }

    @GetMapping("/{id}")
    public AdminMenu get(@PathVariable Long id) {
        return adminMenuService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminMenu create(@Valid @RequestBody MenuRequest body) {
        return adminMenuService.create(body);
    }

    @PutMapping("/{id}")
    public AdminMenu update(@PathVariable Long id, @Valid @RequestBody MenuRequest body) {
        return adminMenuService.update(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        adminMenuService.delete(id);
    }
}
