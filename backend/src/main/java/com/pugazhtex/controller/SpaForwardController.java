package com.pugazhtex.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * SPA Fallback Controller for single-service deployment.
 * Forwards any non-/api, non-/uploads, non-file GET route to /index.html
 * so client-side routing works on direct navigation and browser refresh.
 */
@Controller
public class SpaForwardController {

    @GetMapping(value = {
            "/{p1:^(?!api$|uploads$|assets$|images$|error$)[^\\.]*}",
            "/{p1:^(?!api$|uploads$|assets$|images$|error$)[^\\.]*}/{p2:[^\\.]*}",
            "/{p1:^(?!api$|uploads$|assets$|images$|error$)[^\\.]*}/{p2:[^\\.]*}/{p3:[^\\.]*}"
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
