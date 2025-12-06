package com.data_privacy_lineage.kaiquef30.api;


import com.data_privacy_lineage.kaiquef30.policy.dsl.PolicyLoader;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/policies") @RequiredArgsConstructor
public class PolicyController {

    private final PolicyLoader loader;

    @PostMapping("/reload")
    public String reload() {
        loader.load();
        return "OK";
    }
}
