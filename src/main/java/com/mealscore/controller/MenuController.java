package com.mealscore.controller;

import com.mealscore.dto.MenuDtos.MenuDay;
import com.mealscore.dto.MenuDtos.WeekMenu;
import com.mealscore.security.AppUserDetails;
import com.mealscore.service.MenuService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/menus")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /** Today's menu: dishes with their score for today, day score and rating count. */
    @GetMapping("/today")
    public MenuDay today(@AuthenticationPrincipal AppUserDetails user) {
        return menuService.getToday(userId(user));
    }

    /** Weekly (Mon–Fri) menu. weekStart can be any day of the week; default = this week. */
    @GetMapping
    public WeekMenu week(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                         LocalDate weekStart,
                         @AuthenticationPrincipal AppUserDetails user) {
        return menuService.getWeek(weekStart, userId(user));
    }

    /** Menu of a single date, e.g. /api/menus/2026-12-01 */
    @GetMapping("/{date}")
    public MenuDay byDate(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          @AuthenticationPrincipal AppUserDetails user) {
        return menuService.getByDate(date, userId(user));
    }

    static Long userId(AppUserDetails user) {
        return user == null ? null : user.getId();
    }
}
