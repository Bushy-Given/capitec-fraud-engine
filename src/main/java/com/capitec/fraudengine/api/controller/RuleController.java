package com.capitec.fraudengine.api.controller;

import com.capitec.fraudengine.api.dto.response.RuleInfoResponse;
import com.capitec.fraudengine.engine.FraudRule;
import com.capitec.fraudengine.engine.FraudRuleEngine;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Rules", description = "Inspect registered fraud detection rules")
@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
public class RuleController {

    private final FraudRuleEngine fraudRuleEngine;
    private final List<FraudRule> allRules;

    @Operation(summary = "List all fraud rules", description = "Returns each rule's name and whether it is currently enabled.")
    @GetMapping
    public List<RuleInfoResponse> getRules() {
        return allRules.stream()
                .map(rule -> new RuleInfoResponse(rule.getName(), rule.isEnabled()))
                .toList();
    }
}
