package kz.bitlab.user_service.api;

import kz.bitlab.user_service.utils.UserUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping(value = "/api")
@RequiredArgsConstructor
public class ItemController {

    @GetMapping(value = "/home")
    @PreAuthorize("isAuthenticated()")
    public String homePage() {
        log.info("home page opening");
        return "this is home page" + UserUtils.getCurrentUserName();
    }

    @PreAuthorize("hasAnyRole('USER')")
    @GetMapping(value = "/about")
    public String aboutPage() {
        log.info("about page opening");
        return "this is about page " + UserUtils.getCurrentUserName() + " " + UserUtils.getCurrentLastName();
    }

    @GetMapping(value = "/admin")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public String adminPage() {
        log.info("admin page opening");
        return "this is admin page " + UserUtils.getCurrentEmail();
    }
}
